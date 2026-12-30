package com.shopsphere.inventory;
import java.util.*;import java.math.BigDecimal;import java.time.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.annotation.Transactional;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.beans.factory.annotation.Value;import com.shopsphere.common.*;import static com.shopsphere.common.Support.*;
import org.springframework.kafka.annotation.KafkaListener;
@RestController public class InventoryController {
 final JdbcTemplate db;final EventBus events;InventoryController(JdbcTemplate db,EventBus events){this.db=db;this.events=events;}
 record Stock(@NotNull UUID productId,@Min(0) @Max(1000000) int available){}
 @GetMapping("/api/admin/inventory") Object stock(@RequestParam(defaultValue="false") boolean low,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return db.queryForList("SELECT * FROM stock WHERE (?=false OR available<10) ORDER BY available,product_id LIMIT ? OFFSET ?",low,size(size),page(page)*size(size));}
 @PutMapping("/api/admin/inventory") void update(@Valid @RequestBody Stock s){db.update("INSERT INTO stock VALUES(?,?) ON CONFLICT(product_id) DO UPDATE SET available=excluded.available",s.productId(),s.available());}
 @KafkaListener(topics="${shop.event-topic}") @Transactional public void consume(String raw){
  Event e=events.parse(raw);if(!Set.of("OrderCreated","OrderCancelled").contains(e.type())||!events.claim(e))return;
  if(e.type().equals("OrderCancelled")){var rows=db.queryForList("UPDATE reservations SET released=true WHERE order_id=? AND NOT released RETURNING product_id,quantity",e.orderId());for(var row:rows)db.update("UPDATE stock SET available=available+? WHERE product_id=?",row.get("quantity"),row.get("product_id"));return;}
  var lines=e.lines().stream().sorted(Comparator.comparing(Event.Line::productId)).toList();
  for(var line:lines){var rows=db.queryForList("SELECT available FROM stock WHERE product_id=? FOR UPDATE",line.productId());if(rows.isEmpty()||((Number)rows.getFirst().get("available")).intValue()<line.quantity()){events.emit(e.next("InventoryReservationFailed"));return;}}
  for(var line:lines){db.update("UPDATE stock SET available=available-? WHERE product_id=?",line.quantity(),line.productId());db.update("INSERT INTO reservations(order_id,product_id,quantity) VALUES(?,?,?)",e.orderId(),line.productId(),line.quantity());}
  events.emit(e.next("InventoryReserved"));
 }
}
