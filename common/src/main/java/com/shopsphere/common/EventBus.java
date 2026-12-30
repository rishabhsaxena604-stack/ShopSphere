package com.shopsphere.common;
import com.fasterxml.jackson.databind.ObjectMapper;import java.util.UUID;import java.util.concurrent.TimeUnit;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.kafka.core.KafkaTemplate;import org.springframework.beans.factory.annotation.Value;import org.springframework.stereotype.Component;import org.springframework.scheduling.annotation.Scheduled;import org.springframework.transaction.annotation.Transactional;import org.slf4j.LoggerFactory;
@Component public class EventBus {
 private final JdbcTemplate db;private final ObjectMapper json;private final KafkaTemplate<String,String> kafka;private final String topic;
 public EventBus(JdbcTemplate db,ObjectMapper json,KafkaTemplate<String,String> kafka,@Value("${shop.event-topic}") String topic){this.db=db;this.json=json;this.kafka=kafka;this.topic=topic;}
 public Event parse(String raw){try{return json.readValue(raw,Event.class);}catch(Exception e){throw new IllegalArgumentException("Invalid event",e);}}
 public boolean claim(Event e){return db.update("INSERT INTO processed_event(id) VALUES (?) ON CONFLICT DO NOTHING",e.id())==1;}
 public void emit(Event e){try{db.update("INSERT INTO outbox(id,aggregate_id,payload) VALUES(?,?,?)",e.id(),e.orderId(),json.writeValueAsString(e));}catch(com.fasterxml.jackson.core.JsonProcessingException x){throw new IllegalStateException(x);}}
 @Scheduled(fixedDelay=500) @Transactional public void relay(){
  var rows=db.queryForList("SELECT id,aggregate_id,payload FROM outbox WHERE published_at IS NULL ORDER BY created_at LIMIT 20 FOR UPDATE SKIP LOCKED");
  for(var row:rows){try{kafka.send(topic,row.get("aggregate_id").toString(),row.get("payload").toString()).get(5,TimeUnit.SECONDS);db.update("UPDATE outbox SET published_at=now() WHERE id=?",row.get("id"));}catch(Exception ex){LoggerFactory.getLogger(getClass()).warn("Outbox publish deferred",ex);break;}}
 }
}
