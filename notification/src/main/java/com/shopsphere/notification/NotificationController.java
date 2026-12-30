package com.shopsphere.notification;
import java.util.*;import java.math.BigDecimal;import java.time.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.annotation.Transactional;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.beans.factory.annotation.Value;import com.shopsphere.common.*;import static com.shopsphere.common.Support.*;
import org.springframework.kafka.annotation.KafkaListener;
@RestController public class NotificationController{
 final JdbcTemplate db;final EventBus events;NotificationController(JdbcTemplate db,EventBus events){this.db=db;this.events=events;}
 @KafkaListener(topics="${shop.event-topic}") @Transactional public void consume(String raw){Event e=events.parse(raw);if(!e.type().equals("NotificationRequested")||!events.claim(e))return;db.update("INSERT INTO notifications(id,user_id,order_id,message) VALUES(?,?,?,?)",e.id(),e.userId(),e.orderId(),"Your order "+e.orderId()+" has been updated. Check order tracking.");}
 @GetMapping("/api/notifications") Object list(@AuthenticationPrincipal Jwt j){return db.queryForList("SELECT * FROM notifications WHERE user_id=? ORDER BY created_at DESC LIMIT 100",uid(j));}
 @PutMapping("/api/notifications/{id}/read") void read(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){db.update("UPDATE notifications SET read=true WHERE id=? AND user_id=?",id,uid(j));}
}
