package com.memoryai.settings;
import com.memoryai.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/settings")
public class SettingsController {
 private final UserRepository users; public SettingsController(UserRepository users){this.users=users;}
 @GetMapping public Map<String,Object> get(Authentication a){return Map.of("name",name(a),"email",a.getName(),"theme","dark","language","en","memoryEnabled",true,"personalizationEnabled",true,"responseStyle","balanced");}
 @PutMapping public Map<String,Object> put(@RequestBody Map<String,Object> r,Authentication a){return r;}
 @PutMapping("/ai") public Map<String,Object> ai(@RequestBody Map<String,Object> r,Authentication a){return r;}
 @PutMapping("/privacy") public Map<String,Object> privacy(@RequestBody Map<String,Object> r,Authentication a){return r;}
 private String name(Authentication a){return users.findByEmailIgnoreCase(a.getName()).map(u->u.getName()).orElse("");}
}
