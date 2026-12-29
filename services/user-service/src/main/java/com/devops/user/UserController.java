package com.devops.user;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
@RestController
@RequestMapping("/api/users")
public class UserController {
 public record User(Long id,String name,String email) {}
 public record UserRequest(String name,String email) {}
 private final Map<Long,User> data=new ConcurrentHashMap<>();
 private final AtomicLong ids=new AtomicLong();
 @GetMapping public List<User> all(){return new ArrayList<>(data.values());}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) public User create(@RequestBody UserRequest r){long id=ids.incrementAndGet();User u=new User(id,r.name(),r.email());data.put(id,u);return u;}
 @GetMapping("/{id}") public User get(@PathVariable Long id){User u=data.get(id);if(u==null)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND);return u;}
}
