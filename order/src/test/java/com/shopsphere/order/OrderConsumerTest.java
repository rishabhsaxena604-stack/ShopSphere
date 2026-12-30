package com.shopsphere.order;
import com.shopsphere.common.*;import org.junit.jupiter.api.Test;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;import java.math.BigDecimal;import static org.mockito.Mockito.*;
class OrderConsumerTest{
 @Test void paymentFailureTransitionsAndEmitsCompensation(){
  var db=mock(JdbcTemplate.class);var bus=mock(EventBus.class);var c=new OrderController(db,bus,mock(OrderWriter.class),mock(CatalogClient.class));
  var e=new Event(UUID.randomUUID(),"PaymentFailed",UUID.randomUUID(),UUID.randomUUID(),List.of(),BigDecimal.ONE,"SANDBOX_FAIL","trace");
  when(bus.parse("payload")).thenReturn(e);when(bus.claim(e)).thenReturn(true);when(db.update("UPDATE orders SET status=?,updated_at=now() WHERE id=? AND status=?","CANCELLED",e.orderId(),"PAYMENT_PENDING")).thenReturn(1);
  c.consume("payload");verify(bus).emit(argThat(x->x.type().equals("OrderCancelled")));verify(bus).emit(argThat(x->x.type().equals("NotificationRequested")));
 }
}
