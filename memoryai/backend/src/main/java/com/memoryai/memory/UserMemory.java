package com.memoryai.memory;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="user_memories")
public class UserMemory {
 @Id private UUID id; @Column(name="user_id") private UUID userId; @Column(name="memory_key") private String memoryKey;
 @Column(name="memory_value",columnDefinition="text") private String memoryValue; @Column(name="memory_type") private String memoryType;
 @Column(name="importance_score") private float importanceScore=0.5f; @Column(name="confidence_score") private float confidenceScore=0.5f;
 @Column(name="source_conversation_id") private UUID sourceConversationId; @Column(name="is_pinned") private boolean pinned;
 @Column(name="is_active") private boolean active=true; @Column(name="is_deleted") private boolean deleted;
 @Column(name="created_at") private Instant createdAt; @Column(name="updated_at") private Instant updatedAt;
 @PrePersist void init(){if(id==null)id=UUID.randomUUID();createdAt=Instant.now();updatedAt=Instant.now();}
 public UUID getId(){return id;} public UUID getUserId(){return userId;} public void setUserId(UUID v){userId=v;}
 public String getMemoryKey(){return memoryKey;} public void setMemoryKey(String v){memoryKey=v;} public String getMemoryValue(){return memoryValue;} public void setMemoryValue(String v){memoryValue=v;}
 public String getMemoryType(){return memoryType;} public void setMemoryType(String v){memoryType=v;} public float getImportanceScore(){return importanceScore;} public void setImportanceScore(float v){importanceScore=v;}
 public float getConfidenceScore(){return confidenceScore;} public void setConfidenceScore(float v){confidenceScore=v;} public UUID getSourceConversationId(){return sourceConversationId;} public void setSourceConversationId(UUID v){sourceConversationId=v;}
 public boolean isPinned(){return pinned;} public void setPinned(boolean v){pinned=v;} public boolean isActive(){return active;} public void setActive(boolean v){active=v;}
 public boolean isDeleted(){return deleted;} public void setDeleted(boolean v){deleted=v;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
