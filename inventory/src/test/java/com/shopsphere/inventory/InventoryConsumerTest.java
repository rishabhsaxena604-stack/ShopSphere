package com.shopsphere.inventory;
import com.shopsphere.common.*;import org.junit.jupiter.api.Test;import org.springframework.jdbc.core.JdbcTemplate;import java.util.*;import java.math.BigDecimal;import static org.mockito.Mockito.*;
class InventoryConsumerTest {
 @Test void insufficientInventoryCausesFailureWithoutMutatingStock(){
  var db=mock(JdbcTemplate.class);var bus=mock(EventBus.class);var controller=new InventoryController(db,bus);UUID p=UUID.randomUUID();
  Event e=new Event(UUID.randomUUID(),"OrderCreated",UUID.randomUUID(),UUID.randomUUID(),List.of(new Event.Line(p,"Product",2,BigDecimal.ONE)),BigDecimal.valueOf(2),"SANDBOX_SUCCESS","trace");
  when(bus.parse("payload")).thenReturn(e);when(bus.claim(e)).thenReturn(true);when(db.queryForList("SELECT available FROM stock WHERE product_id=? FOR UPDATE",p)).thenReturn(List.of(Map.of("available",1)));
  controller.consume("payload");verify(bus).emit(argThat(x->x.type().equals("InventoryReservationFailed")));verify(db).queryForList("SELECT available FROM stock WHERE product_id=? FOR UPDATE",p);verifyNoMoreInteractions(db);
 }
}
