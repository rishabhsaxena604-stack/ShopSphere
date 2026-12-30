package com.shopsphere.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopsphere.common.Event;
import com.shopsphere.common.EventBus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@EnabledIfEnvironmentVariable(named="SHOP_TEST_JDBC_URL", matches=".+")
class NativeInventoryTest {
    private static final String URL = System.getenv("SHOP_TEST_JDBC_URL");
    private static final String USER = System.getenv().getOrDefault("SHOP_TEST_DB_USER", "shopsphere");
    private static final String PASSWORD = System.getenv().getOrDefault("SHOP_TEST_DB_PASSWORD", "");
    @Test void realPostgresSerializesReservationsAndReleasesOnlyOnce() throws Exception {
        var base = new JdbcTemplate(new DriverManagerDataSource(URL,USER,PASSWORD));
        var schema = "inventory_test_" + UUID.randomUUID().toString().replace("-","");
        base.execute("CREATE SCHEMA " + schema);
        try {
            var ds = new DriverManagerDataSource(URL+(URL.contains("?")?"&":"?")+"currentSchema="+schema,USER,PASSWORD);
            var db = new JdbcTemplate(ds);
            Path root=Path.of(System.getProperty("user.dir"));
            Path migrations=root.resolve("inventory/src/main/resources/db/migration");
            if(!Files.isDirectory(migrations))migrations=root.resolve("src/main/resources/db/migration");
            try(var files=Files.list(migrations)){
                for(var migration:files.sorted().toList()) db.execute(Files.readString(migration));
            }
            var json=new ObjectMapper();
            @SuppressWarnings("unchecked") KafkaTemplate<String,String> kafka=mock(KafkaTemplate.class);
            var bus=new EventBus(db,json,kafka,"shopsphere.events.v1");
            var controller=new InventoryController(db,bus);
            var tx=new TransactionTemplate(new DataSourceTransactionManager(ds));
            UUID product=UUID.randomUUID();
            db.update("INSERT INTO stock VALUES(?,5)",product);
            var submitted=new ArrayList<Event>();
            for(int i=0;i<20;i++)submitted.add(new Event(UUID.randomUUID(),"OrderCreated",UUID.randomUUID(),UUID.randomUUID(),
                    List.of(new Event.Line(product,"Test item",1,BigDecimal.TEN)),BigDecimal.TEN,"SANDBOX_SUCCESS","native-db-test"));
            try(var pool=Executors.newFixedThreadPool(10)) {
                var futures=new ArrayList<Future<?>>();
                for(var event:submitted) {
                    String raw=json.writeValueAsString(event);
                    futures.add(pool.submit(()->tx.executeWithoutResult(s->controller.consume(raw))));
                }
                for(var future:futures)future.get(30,TimeUnit.SECONDS);
            }
            assertEquals(0,db.queryForObject("SELECT available FROM stock WHERE product_id=?",Integer.class,product));
            assertEquals(5,db.queryForObject("SELECT count(*) FROM reservations WHERE product_id=?",Integer.class,product));
            assertEquals(5,db.queryForObject("SELECT count(*) FROM outbox WHERE payload::jsonb->>'type'='InventoryReserved'",Integer.class));
            assertEquals(15,db.queryForObject("SELECT count(*) FROM outbox WHERE payload::jsonb->>'type'='InventoryReservationFailed'",Integer.class));
            var reservedId=db.queryForObject("SELECT order_id FROM reservations WHERE product_id=? LIMIT 1",UUID.class,product);
            var original=submitted.stream().filter(x->x.orderId().equals(reservedId)).findFirst().orElseThrow();
            var cancellation=json.writeValueAsString(original.next("OrderCancelled"));
            tx.executeWithoutResult(s->controller.consume(cancellation));
            tx.executeWithoutResult(s->controller.consume(cancellation));
            tx.executeWithoutResult(s->controller.consume(jsonString(json,original.next("OrderCancelled"))));
            assertEquals(1,db.queryForObject("SELECT available FROM stock WHERE product_id=?",Integer.class,product));
            assertEquals(1,db.queryForObject("SELECT count(*) FROM reservations WHERE product_id=? AND released",Integer.class,product));
        } finally {
            base.execute("DROP SCHEMA "+schema+" CASCADE");
        }
    }
    private static String jsonString(ObjectMapper json, Event e) {
        try { return json.writeValueAsString(e); } catch(Exception ex) { throw new IllegalStateException(ex); }
    }
}
