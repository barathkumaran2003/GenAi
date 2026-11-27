package com.memoryai.auth;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="refresh_tokens")
public class RefreshToken {
 @Id private UUID id;
 @Column(name="user_id") private UUID userId;
 @Column(name="token_hash") private String tokenHash;
 @Column(name="expires_at") private Instant expiresAt;
 @Column(name="revoked_at") private Instant revokedAt;
 @Column(name="created_at") private Instant createdAt;
 public UUID getId(){return id;} public void setId(UUID v){id=v;} public UUID getUserId(){return userId;} public void setUserId(UUID v){userId=v;}
 public String getTokenHash(){return tokenHash;} public void setTokenHash(String v){tokenHash=v;}
 public Instant getExpiresAt(){return expiresAt;} public void setExpiresAt(Instant v){expiresAt=v;}
 public Instant getRevokedAt(){return revokedAt;} public void setRevokedAt(Instant v){revokedAt=v;}
 public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant v){createdAt=v;}
}
