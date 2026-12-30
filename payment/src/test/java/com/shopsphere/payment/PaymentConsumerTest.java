package com.shopsphere.payment;
import com.shopsphere.common.*;import org.junit.jupiter.api.Test;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;import java.math.BigDecimal;import static org.mockito.Mockito.*;
class PaymentConsumerTest {
 @Test void duplicatePaymentEventDoesNotCharge(){
  var db=mock(JdbcTemplate.class);var bus=mock(EventBus.class);var c=new PaymentController(db,bus);
  Event e=new Event(UUID.randomUUID(),"InventoryReserved",UUID.randomUUID(),UUID.randomUUID(),List.of(),BigDecimal.ONE,"SANDBOX_SUCCESS","trace");
  when(bus.parse("payload")).thenReturn(e);when(bus.claim(e)).thenReturn(false);c.consume("payload");verifyNoInteractions(db);verify(bus,never()).emit(any());
 }
}
