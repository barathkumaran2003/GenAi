package com.memoryai.admin;
import com.memoryai.user.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
@RestController @RequestMapping("/api/v1/admin")
public class AdminController {
 private final UserRepository users; public AdminController(UserRepository users){this.users=users;}
 @GetMapping("/users") @PreAuthorize("hasRole('ADMIN')") public List<Map<String,Object>> users(){return users.findAll().stream().map(u->Map.<String,Object>of("id",u.getId(),"name",u.getName(),"email",u.getEmail(),"role",u.getRole(),"status",u.getStatus())).toList();}
 @GetMapping("/usage") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> usage(){return Map.of("registeredUsers",users.count());}
 @GetMapping("/system-health") @PreAuthorize("hasRole('ADMIN')") public Map<String,Object> health(){return Map.of("status","UP");}
}
