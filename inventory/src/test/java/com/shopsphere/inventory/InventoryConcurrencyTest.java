package com.shopsphere.inventory;
import com.shopsphere.common.*;
import org.junit.jupiter.api.*;import org.testcontainers.junit.jupiter.*;import org.testcontainers.containers.PostgreSQLContainer;import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.jdbc.datasource.DriverManagerDataSource;import org.springframework.jdbc.datasource.DataSourceTransactionManager;import org.springframework.transaction.support.TransactionTemplate;import java.util.*;import java.util.concurrent.*;import java.math.BigDecimal;import java.util.concurrent.atomic.AtomicInteger;import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
@Testcontainers(disabledWithoutDocker=true)
class InventoryConcurrencyTest{
 @Container static PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:16.8-alpine");
 @Test void realReservationLogicNeverOversells() throws Exception {
  var ds=new DriverManagerDataSource(postgres.getJdbcUrl(),postgres.getUsername(),postgres.getPassword());var db=new JdbcTemplate(ds);
  db.execute("CREATE TABLE stock(product_id uuid PRIMARY KEY,available int CHECK(available>=0))");
  db.execute("CREATE TABLE reservations(order_id uuid,product_id uuid,quantity int,released boolean DEFAULT false,PRIMARY KEY(order_id,product_id))");
  UUID id=UUID.randomUUID();db.update("INSERT INTO stock VALUES(?,5)",id);var tx=new TransactionTemplate(new DataSourceTransactionManager(ds));var bus=mock(EventBus.class);
  var controller=new InventoryController(db,bus);var reserved=new AtomicInteger();var failed=new AtomicInteger();var inputs=new ConcurrentHashMap<String,Event>();
  when(bus.parse(anyString())).thenAnswer(a->inputs.get(a.getArgument(0)));when(bus.claim(any())).thenReturn(true);
  doAnswer(a->{Event e=a.getArgument(0);if(e.type().equals("InventoryReserved"))reserved.incrementAndGet();else if(e.type().equals("InventoryReservationFailed"))failed.incrementAndGet();return null;}).when(bus).emit(any());
  try(var pool=Executors.newFixedThreadPool(10)){List<Future<?>> futures=new ArrayList<>();for(int i=0;i<20;i++){String key="event-"+i;inputs.put(key,new Event(UUID.randomUUID(),"OrderCreated",UUID.randomUUID(),UUID.randomUUID(),List.of(new Event.Line(id,"Product",1,BigDecimal.ONE)),BigDecimal.ONE,"SANDBOX_SUCCESS","trace"));futures.add(pool.submit(()->tx.executeWithoutResult(s->controller.consume(key))));}for(var f:futures)f.get(30,TimeUnit.SECONDS);}
  assertEquals(5,reserved.get());assertEquals(15,failed.get());assertEquals(0,db.queryForObject("SELECT available FROM stock WHERE product_id=?",Integer.class,id));assertEquals(5,db.queryForObject("SELECT count(*) FROM reservations",Integer.class));
 }
}
