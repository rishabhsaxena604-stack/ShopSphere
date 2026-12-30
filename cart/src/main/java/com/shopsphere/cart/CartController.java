package com.shopsphere.cart;
import java.util.*;import java.math.BigDecimal;import java.time.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.annotation.Transactional;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.Jwt;import org.springframework.beans.factory.annotation.Value;import com.shopsphere.common.*;import static com.shopsphere.common.Support.*;
@RestController public class CartController{
 final JdbcTemplate db;CartController(JdbcTemplate db){this.db=db;}
 record Item(@NotNull UUID productId,@Min(1) @Max(99) int quantity){}
 @GetMapping("/api/cart") Object cart(@AuthenticationPrincipal Jwt j){return db.queryForList("SELECT product_id,quantity FROM cart_items WHERE user_id=? ORDER BY product_id",uid(j));}
 @PutMapping("/api/cart") void put(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Item i){db.update("INSERT INTO cart_items VALUES(?,?,?) ON CONFLICT(user_id,product_id) DO UPDATE SET quantity=excluded.quantity",uid(j),i.productId(),i.quantity());}
 @DeleteMapping("/api/cart/{id}") void delete(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){db.update("DELETE FROM cart_items WHERE user_id=? AND product_id=?",uid(j),id);}
 @DeleteMapping("/api/cart") void clear(@AuthenticationPrincipal Jwt j){db.update("DELETE FROM cart_items WHERE user_id=?",uid(j));}
 @GetMapping("/api/wishlist") Object wishlist(@AuthenticationPrincipal Jwt j){return db.queryForList("SELECT product_id FROM wishlist WHERE user_id=?",uid(j));}
 @PutMapping("/api/wishlist/{id}") void wish(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){db.update("INSERT INTO wishlist VALUES(?,?) ON CONFLICT DO NOTHING",uid(j),id);}
 @DeleteMapping("/api/wishlist/{id}") void unwish(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){db.update("DELETE FROM wishlist WHERE user_id=? AND product_id=?",uid(j),id);}
}
