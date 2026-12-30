package com.shopsphere.common;
import java.util.*;import java.math.BigDecimal;
public record Event(UUID id,String type,UUID orderId,UUID userId,List<Line> lines,BigDecimal total,String paymentMode,String correlationId){
 public record Line(UUID productId,String name,int quantity,BigDecimal price){}
 public Event next(String type){return new Event(UUID.randomUUID(),type,orderId,userId,lines,total,paymentMode,correlationId);}
}
