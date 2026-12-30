package com.shopsphere.gateway;
import org.springframework.cloud.gateway.filter.GlobalFilter;import org.springframework.cloud.gateway.filter.GatewayFilterChain;import org.springframework.core.Ordered;import org.springframework.stereotype.Component;import org.springframework.web.server.ServerWebExchange;import reactor.core.publisher.Mono;import java.util.UUID;
@Component public class CorrelationFilter implements GlobalFilter,Ordered {
 @Override public int getOrder(){return -100;}
 @Override public Mono<Void> filter(ServerWebExchange exchange,GatewayFilterChain chain){String id=exchange.getRequest().getHeaders().getFirst("X-Correlation-ID");if(id==null||!id.matches("[A-Za-z0-9_-]{1,80}"))id=UUID.randomUUID().toString();String correlation=id;exchange.getResponse().getHeaders().set("X-Correlation-ID",correlation);return chain.filter(exchange.mutate().request(r->r.headers(h->h.set("X-Correlation-ID",correlation))).build());}
}
