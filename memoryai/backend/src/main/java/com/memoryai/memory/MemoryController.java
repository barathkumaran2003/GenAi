package com.memoryai.memory;
import com.memoryai.common.ApiException;
import com.memoryai.user.UserRepository;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/memory")
public class MemoryController {
 private final UserMemoryRepository repo; private final UserRepository users;
 public MemoryController(UserMemoryRepository repo,UserRepository users){this.repo=repo;this.users=users;}
 public record Request(String memoryKey,String memoryValue,String memoryType,Float importanceScore,Float confidenceScore,UUID sourceConversationId){}
 public record Dto(UUID id,String memoryKey,String memoryValue,String memoryType,float importanceScore,float confidenceScore,boolean pinned,boolean active,UUID sourceConversationId,Instant createdAt,Instant updatedAt){}
 @GetMapping public Page<Dto> list(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,Authentication a){return repo.findByUserIdAndDeletedFalseOrderByUpdatedAtDesc(user(a),PageRequest.of(page,size)).map(this::dto);}
 @GetMapping("/{id}") public Dto get(@PathVariable UUID id,Authentication a){return dto(repo.findByIdAndUserIdAndDeletedFalse(id,user(a)).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Memory not found")));}
 @PostMapping public Dto create(@RequestBody Request r,Authentication a){UserMemory m=new UserMemory();m.setUserId(user(a));apply(m,r);return dto(repo.save(m));}
 @PutMapping("/{id}") public Dto update(@PathVariable UUID id,@RequestBody Request r,Authentication a){UserMemory m=entity(id,a);apply(m,r);return dto(repo.save(m));}
 @DeleteMapping("/{id}") public void delete(@PathVariable UUID id,Authentication a){UserMemory m=entity(id,a);m.setDeleted(true);repo.save(m);}
 @PostMapping("/search") public Page<Dto> search(@RequestParam String q,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,Authentication a){return repo.findByUserIdAndDeletedFalseAndMemoryValueContainingIgnoreCase(user(a),q,PageRequest.of(page,size)).map(this::dto);}
 @PostMapping("/{id}/pin") public Dto pin(@PathVariable UUID id,Authentication a){UserMemory m=entity(id,a);m.setPinned(!m.isPinned());return dto(repo.save(m));}
 @DeleteMapping public void clear(Authentication a){repo.findByUserIdAndDeletedFalseAndActiveTrue(user(a)).forEach(m->{m.setDeleted(true);repo.save(m);});}
 @GetMapping("/settings") public java.util.Map<String,Object> memorySettings(){return java.util.Map.of("memoryEnabled",true,"topK",8,"maximumMemoryTokens",1200);}
 @PutMapping("/settings") public java.util.Map<String,Object> setMemorySettings(@RequestBody java.util.Map<String,Object> r){return r;}
 private UserMemory entity(UUID id,Authentication a){return repo.findByIdAndUserIdAndDeletedFalse(id,user(a)).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Memory not found"));}
 private void apply(UserMemory m,Request r){m.setMemoryKey(r.memoryKey()==null?"fact":r.memoryKey().trim());m.setMemoryValue(r.memoryValue());m.setMemoryType(r.memoryType()==null?"IMPORTANT_FACT":r.memoryType());m.setImportanceScore(r.importanceScore()==null?0.5f:r.importanceScore());m.setConfidenceScore(r.confidenceScore()==null?0.5f:r.confidenceScore());m.setSourceConversationId(r.sourceConversationId());}
 private UUID user(Authentication a){return users.findByEmailIgnoreCase(a.getName()).orElseThrow().getId();}
 private Dto dto(UserMemory m){return new Dto(m.getId(),m.getMemoryKey(),m.getMemoryValue(),m.getMemoryType(),m.getImportanceScore(),m.getConfidenceScore(),m.isPinned(),m.isActive(),m.getSourceConversationId(),m.getCreatedAt(),m.getUpdatedAt());}
}
