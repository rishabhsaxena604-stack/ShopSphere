package com.shopsphere.gateway;
import org.springframework.boot.SpringApplication;import org.springframework.boot.autoconfigure.SpringBootApplication;import org.springframework.context.annotation.Bean;import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;import reactor.core.publisher.Mono;
@SpringBootApplication public class Application {
 public static void main(String[] args){SpringApplication.run(Application.class,args);}
 @Bean KeyResolver ipKey(){return exchange->Mono.just(exchange.getRequest().getRemoteAddress()==null?"unknown":exchange.getRequest().getRemoteAddress().getAddress().getHostAddress());}
}
