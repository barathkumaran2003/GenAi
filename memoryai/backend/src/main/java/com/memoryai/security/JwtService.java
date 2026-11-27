package com.memoryai.security;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
@Service
public class JwtService {
    private final SecretKey key;
    private final long accessMinutes;
    public JwtService(@Value("${app.jwt.secret}") String secret,@Value("${app.jwt.access-minutes}") long accessMinutes){
        this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.accessMinutes=accessMinutes;
    }
    public String createToken(UUID userId,String email,String role){
        Instant now=Instant.now();
        return Jwts.builder().subject(email).claim("uid",userId.toString()).claim("role",role)
          .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(accessMinutes*60))).signWith(key).compact();
    }
    public String email(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
    public String role(String token){ return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().get("role",String.class);}
}
