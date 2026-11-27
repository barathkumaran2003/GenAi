package com.memoryai.analytics;
import com.memoryai.conversation.*;
import com.memoryai.memory.UserMemoryRepository;
import com.memoryai.user.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/analytics")
public class AnalyticsController {
 private final ConversationRepository conversations; private final MessageRepository messages; private final UserMemoryRepository memories; private final UserRepository users;
 public AnalyticsController(ConversationRepository conversations,MessageRepository messages,UserMemoryRepository memories,UserRepository users){this.conversations=conversations;this.messages=messages;this.memories=memories;this.users=users;}
 @GetMapping("/usage") public Map<String,Object> usage(Authentication a){UUID uid=user(a);return Map.of("conversations",conversations.findByUserIdAndDeletedFalseOrderByUpdatedAtDesc(uid,org.springframework.data.domain.PageRequest.of(0,1000)).getTotalElements(),"memories",memories.findByUserIdAndDeletedFalseAndActiveTrue(uid).size(),"messages",0);}
 @GetMapping("/tokens") public Map<String,Object> tokens(){return Map.of("inputTokens",0,"outputTokens",0);}
 @GetMapping("/performance") public Map<String,Object> performance(){return Map.of("averageLatencyMs",0,"successRate",100);}
 private UUID user(Authentication a){return users.findByEmailIgnoreCase(a.getName()).orElseThrow().getId();}
}
