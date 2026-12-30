package com.shopsphere.order;
import java.util.*;import java.math.BigDecimal;import java.time.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.annotation.Transactional;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.beans.factory.annotation.Value;import com.shopsphere.common.*;import static com.shopsphere.common.Support.*;
import org.springframework.kafka.annotation.KafkaListener;import org.springframework.web.client.RestClient;import org.springframework.http.client.JdkClientHttpRequestFactory;import org.springframework.core.ParameterizedTypeReference;import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;import io.github.resilience4j.retry.annotation.Retry;
@RestController public class OrderController{
 final JdbcTemplate db;final EventBus events;final OrderWriter writer;final CatalogClient catalog;
 OrderController(JdbcTemplate db,EventBus events,OrderWriter writer,CatalogClient catalog){this.db=db;this.events=events;this.writer=writer;this.catalog=catalog;}
 record Item(@NotNull UUID productId,@Min(1) @Max(99) int quantity){}
 record Checkout(@NotEmpty @Size(max=30) List<@NotNull @Valid Item> items,@NotBlank @Size(max=500) String address,@Pattern(regexp="SANDBOX_(SUCCESS|FAIL)") @NotNull String paymentMode){}
 @PostMapping("/api/orders") Object create(@AuthenticationPrincipal Jwt j,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody Checkout c){
  if(key.isBlank()||key.length()>100)throw bad("Invalid idempotency key");UUID user=uid(j);String fingerprint=CheckoutFingerprint.of(c);var existing=db.queryForList("SELECT id,status,total,request_fingerprint FROM orders WHERE user_id=? AND idempotency_key=?",user,key);if(!existing.isEmpty())return OrderWriter.replay(existing.getFirst(),fingerprint);
  var seen=new HashSet<UUID>();var lines=new ArrayList<Event.Line>();for(var item:c.items()){if(!seen.add(item.productId()))throw bad("Duplicate product");CatalogClient.Quote p;try{p=catalog.get(item.productId());}catch(CatalogClient.CatalogUnavailable|io.github.resilience4j.circuitbreaker.CallNotPermittedException ex){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE,"Catalog temporarily unavailable");}lines.add(new Event.Line(item.productId(),p.name(),item.quantity(),p.price()));}
  return writer.create(user,key,fingerprint,c.address(),c.paymentMode(),lines);
 }
 @GetMapping("/api/orders") Object list(@AuthenticationPrincipal Jwt j,@RequestParam(defaultValue="0") int page){return db.queryForList("SELECT id,user_id,status,total,address,created_at,updated_at FROM orders WHERE user_id=? ORDER BY created_at DESC LIMIT 20 OFFSET ?",uid(j),page(page)*20);}
 @GetMapping("/api/orders/{id}") Object detail(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){var rows=db.queryForList("SELECT id,user_id,status,total,address,created_at,updated_at FROM orders WHERE id=? AND user_id=?",id,uid(j));if(rows.isEmpty())throw missing("Order not found");return Map.of("order",rows.getFirst(),"lines",db.queryForList("SELECT * FROM order_lines WHERE order_id=?",id));}
 @GetMapping("/api/admin/orders") Object admin(@RequestParam(defaultValue="") String status,@RequestParam(defaultValue="0") int page){return db.queryForList("SELECT id,user_id,status,total,address,created_at,updated_at FROM orders WHERE (?='' OR status=?) ORDER BY created_at DESC LIMIT 20 OFFSET ?",status,status,page(page)*20);}
 record Status(@Pattern(regexp="SHIPPED|DELIVERED") @NotNull String status){}
 @PutMapping("/api/admin/orders/{id}/status") void status(@PathVariable UUID id,@Valid @RequestBody Status s){String prev=s.status().equals("SHIPPED")?"CONFIRMED":"SHIPPED";if(db.update("UPDATE orders SET status=?,updated_at=now() WHERE id=? AND status=?",s.status(),id,prev)==0)throw conflict("Invalid status transition");}
 @GetMapping("/api/admin/analytics") Object analytics(){return Map.of("summary",db.queryForMap("SELECT count(*) AS orders,coalesce(sum(total) FILTER(WHERE status IN ('CONFIRMED','SHIPPED','DELIVERED')),0) AS revenue,count(*) FILTER(WHERE status='CANCELLED') AS cancelled FROM orders"),"daily",db.queryForList("SELECT CAST(created_at AS date) AS day,count(*) AS orders,coalesce(sum(total) FILTER(WHERE status IN ('CONFIRMED','SHIPPED','DELIVERED')),0) AS revenue FROM orders WHERE created_at>now()-interval '30 days' GROUP BY 1 ORDER BY 1"));}
 @KafkaListener(topics="${shop.event-topic}") @Transactional public void consume(String raw){Event e=events.parse(raw);if(!Set.of("InventoryReserved","InventoryReservationFailed","PaymentCompleted","PaymentFailed").contains(e.type())||!events.claim(e))return;
  String from,to;switch(e.type()){case "InventoryReserved"->{from="PENDING";to="PAYMENT_PENDING";}case "InventoryReservationFailed"->{from="PENDING";to="CANCELLED";}case "PaymentCompleted"->{from="PAYMENT_PENDING";to="CONFIRMED";}default->{from="PAYMENT_PENDING";to="CANCELLED";}}
  if(db.update("UPDATE orders SET status=?,updated_at=now() WHERE id=? AND status=?",to,e.orderId(),from)==1&&Set.of("CONFIRMED","CANCELLED").contains(to)){events.emit(e.next(to.equals("CONFIRMED")?"OrderConfirmed":"OrderCancelled"));events.emit(e.next("NotificationRequested"));}
 }
}
@org.springframework.stereotype.Component class CatalogClient{
 static class CatalogUnavailable extends RuntimeException{CatalogUnavailable(Throwable e){super("Catalog temporarily unavailable",e);}}
 record Quote(UUID id,String name,BigDecimal price){}
 final RestClient client;CatalogClient(@Value("${CATALOG_URL:http://catalog:8080}") String url){var factory=new JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());factory.setReadTimeout(Duration.ofSeconds(3));client=RestClient.builder().baseUrl(url).requestFactory(factory).build();}
 @CircuitBreaker(name="catalog") @Retry(name="catalog") public Quote get(UUID id){try{return client.get().uri("/api/products/{id}",id).retrieve().body(Quote.class);}catch(org.springframework.web.client.HttpClientErrorException e){throw missing("Product unavailable");}catch(org.springframework.web.client.RestClientException e){throw new CatalogUnavailable(e);}}
}
@org.springframework.stereotype.Service class OrderWriter{
 static Map<String,Object> replay(Map<String,Object> existing,String fingerprint){
  if(!Objects.equals(existing.get("request_fingerprint"),fingerprint))throw conflict("Idempotency key already used for a different checkout");
  return Map.of("id",existing.get("id"),"status",existing.get("status"),"total",existing.get("total"));
 }
 final JdbcTemplate db;final EventBus events;OrderWriter(JdbcTemplate db,EventBus events){this.db=db;this.events=events;}
 @Transactional public Object create(UUID user,String key,String fingerprint,String address,String payment,List<Event.Line> lines){UUID id=UUID.randomUUID();BigDecimal total=lines.stream().map(l->l.price().multiply(BigDecimal.valueOf(l.quantity()))).reduce(BigDecimal.ZERO,BigDecimal::add);
  if(db.update("INSERT INTO orders(id,user_id,idempotency_key,status,total,address,request_fingerprint) VALUES(?,?,?,'PENDING',?,?,?) ON CONFLICT(user_id,idempotency_key) DO NOTHING",id,user,key,total,address,fingerprint)==0)return replay(db.queryForMap("SELECT id,status,total,request_fingerprint FROM orders WHERE user_id=? AND idempotency_key=?",user,key),fingerprint);
  for(var l:lines)db.update("INSERT INTO order_lines VALUES(?,?,?,?,?)",id,l.productId(),l.name(),l.quantity(),l.price());
  events.emit(new Event(UUID.randomUUID(),"OrderCreated",id,user,lines,total,payment,org.slf4j.MDC.get("correlationId")));return Map.of("id",id,"status","PENDING","total",total);
 }
}
