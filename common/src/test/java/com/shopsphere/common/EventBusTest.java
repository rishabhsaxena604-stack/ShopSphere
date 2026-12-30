package com.shopsphere.common;
import org.junit.jupiter.api.Test;import com.fasterxml.jackson.databind.ObjectMapper;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.kafka.core.KafkaTemplate;import java.util.*;import java.math.BigDecimal;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class EventBusTest {
 @Test void eventChainPreservesOrderAndCorrelation() {
  Event e=new Event(UUID.randomUUID(),"OrderCreated",UUID.randomUUID(),UUID.randomUUID(),List.of(new Event.Line(UUID.randomUUID(),"Product",2,new BigDecimal("22.50"))),new BigDecimal("45.00"),"SANDBOX_SUCCESS","trace");
  Event n=e.next("InventoryReserved");assertNotEquals(e.id(),n.id());assertEquals(e.orderId(),n.orderId());assertEquals(e.lines(),n.lines());assertEquals("trace",n.correlationId());
 }
 @Test void duplicateEventClaimRejected() {
  var jdbc=mock(JdbcTemplate.class);var bus=new EventBus(jdbc,new ObjectMapper(),mock(KafkaTemplate.class),"events");
  Event e=new Event(UUID.randomUUID(),"OrderCreated",UUID.randomUUID(),UUID.randomUUID(),List.of(),BigDecimal.ZERO,"SANDBOX_SUCCESS","trace");
  when(jdbc.update("INSERT INTO processed_event(id) VALUES (?) ON CONFLICT DO NOTHING",e.id())).thenReturn(1,0);
  assertTrue(bus.claim(e));assertFalse(bus.claim(e));
 }
}
