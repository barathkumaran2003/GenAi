package com.memoryai.feedback;
import com.memoryai.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/feedback")
public class FeedbackController {
 private final UserRepository users; private final List<Map<String,Object>> feedback=new ArrayList<>();
 public FeedbackController(UserRepository users){this.users=users;}
 @PostMapping public Map<String,Object> add(@RequestBody Map<String,Object> r,Authentication a){r.put("id",UUID.randomUUID());r.put("createdAt",java.time.Instant.now());feedback.add(r);return r;}
 @GetMapping public List<Map<String,Object>> list(Authentication a){return feedback.stream().filter(r->r.containsKey("id")).toList();}
}
