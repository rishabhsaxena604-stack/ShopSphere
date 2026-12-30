package com.shopsphere.auth;
import java.util.*;import java.math.BigDecimal;import java.time.*;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import org.springframework.web.bind.annotation.*;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.transaction.annotation.Transactional;import org.springframework.security.core.annotation.AuthenticationPrincipal;import org.springframework.security.oauth2.jwt.*;import org.springframework.beans.factory.annotation.Value;import com.shopsphere.common.*;import static com.shopsphere.common.Support.*;
import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.boot.ApplicationRunner;import org.springframework.context.annotation.Bean;import org.springframework.stereotype.Component;import java.security.MessageDigest;import java.nio.charset.StandardCharsets;
@RestController public class AuthController{
 final JdbcTemplate db;final PasswordEncoder passwords;final JwtEncoder jwt;
 AuthController(JdbcTemplate db,PasswordEncoder passwords,JwtEncoder jwt){this.db=db;this.passwords=passwords;this.jwt=jwt;}
 record Register(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=10,max=64) String password,@NotBlank @Size(max=100) String name){}
 record Login(@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(max=64) String password){}
 record Refresh(@NotBlank String refreshToken){}
 record Address(@NotBlank @Size(max=50) String label,@NotBlank @Size(max=250) String line,@NotBlank @Size(max=100) String city,@NotBlank @Size(max=20) String postalCode){}
 record Profile(@NotBlank @Size(max=100) String name){}
 @PostMapping("/api/auth/register") @Transactional Map<String,Object> register(@Valid @RequestBody Register r){
  if(r.password().getBytes(StandardCharsets.UTF_8).length>72)throw bad("Password must not exceed 72 UTF-8 bytes");UUID id=UUID.randomUUID();db.update("INSERT INTO users(id,email,password_hash,name,role) VALUES(?,?,?,?, 'CUSTOMER')",id,r.email().toLowerCase(Locale.ROOT),passwords.encode(r.password()),r.name());return tokens(id,"CUSTOMER");
 }
 @PostMapping("/api/auth/login") Map<String,Object> login(@Valid @RequestBody Login r){
  if(r.password().getBytes(StandardCharsets.UTF_8).length>72)throw bad("Password must not exceed 72 UTF-8 bytes");var rows=db.queryForList("SELECT * FROM users WHERE email=?",r.email().toLowerCase(Locale.ROOT));
  if(rows.isEmpty()||!passwords.matches(r.password(),(String)rows.getFirst().get("password_hash")))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Invalid credentials");
  return tokens((UUID)rows.getFirst().get("id"),(String)rows.getFirst().get("role"));
 }
 @PostMapping("/api/auth/refresh") @Transactional Map<String,Object> refresh(@Valid @RequestBody Refresh r){
  var rows=db.queryForList("DELETE FROM refresh_tokens WHERE token_hash=? AND expires_at>now() RETURNING user_id",hash(r.refreshToken()));
  if(rows.isEmpty())throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED,"Expired refresh token");
  UUID id=(UUID)rows.getFirst().get("user_id");return tokens(id,db.queryForObject("SELECT role FROM users WHERE id=?",String.class,id));
 }
 @PostMapping("/api/users/logout") void logout(@AuthenticationPrincipal Jwt user,@RequestBody Refresh r){db.update("DELETE FROM refresh_tokens WHERE token_hash=? AND user_id=?",hash(r.refreshToken()),uid(user));}
 Map<String,Object> tokens(UUID id,String role){
  Instant now=Instant.now();var claims=JwtClaimsSet.builder().issuer("shopsphere").subject(id.toString()).issuedAt(now).expiresAt(now.plusSeconds(900)).claim("roles",List.of(role)).build();
  String access=jwt.encode(JwtEncoderParameters.from(JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(),claims)).getTokenValue();
  String refresh=UUID.randomUUID()+"."+UUID.randomUUID();db.update("INSERT INTO refresh_tokens VALUES(?,?,?)",hash(refresh),id,java.sql.Timestamp.from(now.plusSeconds(604800)));
  return Map.of("accessToken",access,"refreshToken",refresh,"role",role,"userId",id);
 }
 static String hash(String x){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(x.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
 @GetMapping("/api/users/me") Object me(@AuthenticationPrincipal Jwt j){return db.queryForMap("SELECT id,email,name,role FROM users WHERE id=?",uid(j));}
 @PutMapping("/api/users/me") Object profile(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Profile p){db.update("UPDATE users SET name=? WHERE id=?",p.name(),uid(j));return me(j);}
 @GetMapping("/api/users/addresses") Object addresses(@AuthenticationPrincipal Jwt j){return db.queryForList("SELECT * FROM addresses WHERE user_id=? ORDER BY label",uid(j));}
 @PostMapping("/api/users/addresses") Object add(@AuthenticationPrincipal Jwt j,@Valid @RequestBody Address a){UUID id=UUID.randomUUID();db.update("INSERT INTO addresses VALUES(?,?,?,?,?,?)",id,uid(j),a.label(),a.line(),a.city(),a.postalCode());return Map.of("id",id);}
 @DeleteMapping("/api/users/addresses/{id}") void delete(@AuthenticationPrincipal Jwt j,@PathVariable UUID id){db.update("DELETE FROM addresses WHERE id=? AND user_id=?",id,uid(j));}
 @GetMapping("/api/admin/customers") Object customers(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){return db.queryForList("SELECT id,email,name,role,created_at FROM users WHERE role='CUSTOMER' AND (email ILIKE ? OR name ILIKE ?) ORDER BY created_at DESC LIMIT ? OFFSET ?","%"+q+"%","%"+q+"%",size(size),page(page)*size(size));}
 @Bean ApplicationRunner seed(@Value("${DEMO_ADMIN_PASSWORD:}") String password){return args->{if(!password.isBlank())db.update("INSERT INTO users(id,email,password_hash,name,role) VALUES(?,?,?,?, 'ADMIN') ON CONFLICT(email) DO NOTHING",UUID.randomUUID(),"admin@shopsphere.local",passwords.encode(password),"ShopSphere Admin");};}
}
