package com.projectpilot.config;

import com.projectpilot.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class SecurityConfigTest {

    @Test
    void corsConfigurationSource_shouldFallbackToLocalOriginPatternsWhenBlank() {
        SecurityConfig securityConfig = new SecurityConfig(
                mock(JwtAuthenticationFilter.class),
                mock(UserDetailsService.class)
        );
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins", "");

        CorsConfigurationSource source = securityConfig.corsConfigurationSource();
        CorsConfiguration configuration = source.getCorsConfiguration(new MockHttpServletRequest());

        assertNotNull(configuration);
        assertEquals(4, configuration.getAllowedOriginPatterns().size());
        assertTrue(configuration.getAllowedOriginPatterns().contains("http://localhost:*"));
        assertTrue(configuration.getAllowedOriginPatterns().contains("http://127.0.0.1:*"));
        assertTrue(configuration.getAllowedMethods().contains("OPTIONS"));
    }

    @Test
    void corsConfigurationSource_shouldSplitExactOriginsAndPatterns() {
        SecurityConfig securityConfig = new SecurityConfig(
                mock(JwtAuthenticationFilter.class),
                mock(UserDetailsService.class)
        );
        ReflectionTestUtils.setField(securityConfig, "allowedOrigins", "http://ai.huazhihotels.com:18000, https://*.example.com");

        CorsConfigurationSource source = securityConfig.corsConfigurationSource();
        CorsConfiguration configuration = source.getCorsConfiguration(new MockHttpServletRequest());

        assertNotNull(configuration);
        assertEquals(1, configuration.getAllowedOrigins().size());
        assertTrue(configuration.getAllowedOrigins().contains("http://ai.huazhihotels.com:18000"));
        assertEquals(1, configuration.getAllowedOriginPatterns().size());
        assertTrue(configuration.getAllowedOriginPatterns().contains("https://*.example.com"));
        assertTrue(configuration.getExposedHeaders().contains("Authorization"));
    }
}
