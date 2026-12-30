package com.shopsphere.catalog;
import jakarta.persistence.*;import java.util.UUID;import java.math.BigDecimal;
@Entity @Table(name="products") public class Product {
 @Id public UUID id;public String name,category,description,image;public BigDecimal price;public boolean active;
 protected Product(){}
}
