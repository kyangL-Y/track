package com.projectpilot.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static void setField(Object target, String fieldName, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    private static JwtTokenProvider newProvider(String secret, long expirationMs) {
        JwtTokenProvider provider = new JwtTokenProvider();
        setField(provider, "secret", secret);
        setField(provider, "expiration", expirationMs);
        provider.init();
        return provider;
    }

    @Test
    void shouldGenerateValidateAndExtractClaims() {
        JwtTokenProvider provider = newProvider("this-is-a-test-secret", 60_000L);

        String token = provider.generateToken("alice", 123L);

        assertTrue(provider.validateToken(token));
        assertEquals("alice", provider.extractUsername(token));
        assertEquals(123L, provider.extractUserId(token));
    }

    @Test
    void shouldPadShortSecretToAvoidHs256KeyLengthErrors() {
        JwtTokenProvider provider = newProvider("short", 60_000L);

        String token = provider.generateToken("alice", 1L);
        assertTrue(provider.validateToken(token));
    }

    @Test
    void shouldRejectInvalidJwt() {
        JwtTokenProvider provider = newProvider("this-is-a-test-secret", 60_000L);
        assertFalse(provider.validateToken("not-a-jwt"));
    }

    @Test
    void shouldDetectExpiredTokenWhenValidatingAgainstUserDetails() {
        JwtTokenProvider provider = newProvider("this-is-a-test-secret", -1L);

        String token = provider.generateToken("alice", 1L);
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("alice")
                .password("x")
                .authorities("ROLE_USER")
                .build();

        assertFalse(provider.validateToken(token, userDetails));
        assertTrue(provider.isTokenExpired(token));
    }
}

