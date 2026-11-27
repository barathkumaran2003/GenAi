package com.memoryai.conversation;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "messages")
public class Message {
    @Id
    private UUID id;
    @Column(name = "conversation_id")
    private UUID conversationId;
    @Column(name = "user_id")
    private UUID userId;
    private String role;
    @Column(columnDefinition = "text")
    private String content;
    @Column(name = "token_count")
    private Integer tokenCount;
    @Column(name = "model_name")
    private String modelName;
    @Column(name = "response_time_ms")
    private Long responseTimeMs;
    @Column(name = "created_at")
    private Instant createdAt;

    @PrePersist
    void init() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getConversationId() {
        return conversationId;
    }

    public void setConversationId(UUID v) {
        conversationId = v;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID v) {
        userId = v;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String v) {
        role = v;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String v) {
        content = v;
    }

    public Integer getTokenCount() {
        return tokenCount;
    }

    public void setTokenCount(Integer v) {
        tokenCount = v;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String v) {
        modelName = v;
    }

    public Long getResponseTimeMs() {
        return responseTimeMs;
    }

    public void setResponseTimeMs(Long v) {
        responseTimeMs = v;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
