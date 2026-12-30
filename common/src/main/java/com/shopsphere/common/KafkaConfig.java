package com.shopsphere.common;
import org.springframework.context.annotation.*;import org.springframework.kafka.core.KafkaTemplate;import org.springframework.kafka.listener.*;import org.springframework.kafka.config.TopicBuilder;import org.apache.kafka.clients.admin.NewTopic;import org.springframework.util.backoff.FixedBackOff;import org.apache.kafka.common.TopicPartition;
@Configuration public class KafkaConfig {
 @Bean NewTopic events(){return TopicBuilder.name("shopsphere.events.v1").partitions(3).replicas(1).build();}
 @Bean NewTopic deadLetters(){return TopicBuilder.name("shopsphere.events.v1.DLT").partitions(3).replicas(1).build();}
 @Bean DefaultErrorHandler handler(KafkaTemplate<String,String> template){var recoverer=new DeadLetterPublishingRecoverer(template,(r,e)->new TopicPartition(r.topic()+".DLT",r.partition()));recoverer.setFailIfSendResultIsError(true);return new DefaultErrorHandler(recoverer,new FixedBackOff(1000,3));}
}
