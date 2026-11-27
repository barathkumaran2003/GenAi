package com.memoryai.security;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    @Test
    void createsAndValidatesJwt() {
        JwtService jwt = new JwtService("a-secure-test-secret-that-is-at-least-32-characters", 15);
        String token = jwt.createToken(UUID.randomUUID(), "test@example.com", "USER");
        assertEquals("test@example.com", jwt.email(token));
        assertEquals("USER", jwt.role(token));
    }
}
