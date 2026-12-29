package com.devops.product;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
@RestController
@RequestMapping("/api/products")
public class ProductController {
 public record Product(Long id,String name,BigDecimal price) {}
 public record ProductRequest(String name,BigDecimal price) {}
 private final Map<Long,Product> data=new ConcurrentHashMap<>();
 private final AtomicLong ids=new AtomicLong();
 @GetMapping public List<Product> all(){return new ArrayList<>(data.values());}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public Product create(@RequestBody ProductRequest r){long id=ids.incrementAndGet();Product p=new Product(id,r.name(),r.price());data.put(id,p);return p;}
 @GetMapping("/{id}") public Product get(@PathVariable Long id){Product p=data.get(id);if(p==null)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);return p;}
}
