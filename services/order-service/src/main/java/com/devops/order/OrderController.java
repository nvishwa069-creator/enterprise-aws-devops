package com.devops.order;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
@RestController
@RequestMapping("/api/orders")
public class OrderController {
 public record CustomerOrder(Long id,Long userId,Long productId,Integer quantity) {}
 public record OrderRequest(Long userId,Long productId,Integer quantity) {}
 private final Map<Long,CustomerOrder> data=new ConcurrentHashMap<>();
 private final AtomicLong ids=new AtomicLong();
 @GetMapping public List<CustomerOrder> all(){return new ArrayList<>(data.values());}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public CustomerOrder create(@RequestBody OrderRequest r){long id=ids.incrementAndGet();CustomerOrder o=new CustomerOrder(id,r.userId(),r.productId(),r.quantity());data.put(id,o);return o;}
 @GetMapping("/{id}") public CustomerOrder get(@PathVariable Long id){CustomerOrder o=data.get(id);if(o==null)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);return o;}
}
