package com.projectpilot.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import jakarta.servlet.FilterChain;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private UserDetailsService userDetailsService;

    private JwtTokenProvider jwtTokenProvider;
    private JwtAuthenticationFilter filter;

    private static void setField(Object target, String fieldName, Object value) {
        try {
            Field f = target.getClass().getDeclaredField(fieldName);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        setField(jwtTokenProvider, "secret", "this-is-a-test-secret");
        setField(jwtTokenProvider, "expiration", 60_000L);
        jwtTokenProvider.init();

        filter = new JwtAuthenticationFilter(jwtTokenProvider, userDetailsService);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldSetSecurityContextWhenBearerTokenIsValid() throws Exception {
        String token = jwtTokenProvider.generateToken("alice", 1L);
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("alice")
                .password("x")
                .authorities("ROLE_USER")
                .build();

        when(userDetailsService.loadUserByUsername("alice")).thenReturn(userDetails);

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse res = new MockHttpServletResponse();

        FilterChain chain = (request, response) -> {
            assertNotNull(SecurityContextHolder.getContext().getAuthentication());
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            assertTrue(principal instanceof UserDetails);
            assertEquals("alice", ((UserDetails) principal).getUsername());
        };

        filter.doFilter(req, res, chain);
    }

    @Test
    void shouldNotSetSecurityContextWhenAuthorizationHeaderMissing() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        FilterChain chain = (request, response) -> assertNull(SecurityContextHolder.getContext().getAuthentication());

        filter.doFilter(req, res, chain);
    }
}

