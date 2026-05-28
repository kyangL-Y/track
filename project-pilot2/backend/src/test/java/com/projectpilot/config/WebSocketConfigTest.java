package com.projectpilot.config;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.socket.config.annotation.SockJsServiceRegistration;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.StompWebSocketEndpointRegistration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketConfigTest {

    @Test
    void registerStompEndpoints_shouldFallbackToLocalOriginPatternsWhenBlank() {
        WebSocketConfig config = new WebSocketConfig(mock(WebSocketAuthChannelInterceptor.class));
        ReflectionTestUtils.setField(config, "allowedOrigins", "");

        StompEndpointRegistry registry = mock(StompEndpointRegistry.class);
        StompWebSocketEndpointRegistration registration = mock(StompWebSocketEndpointRegistration.class);
        SockJsServiceRegistration sockJsRegistration = mock(SockJsServiceRegistration.class);
        when(registry.addEndpoint("/ws")).thenReturn(registration);
        when(registration.setAllowedOriginPatterns(any(String[].class))).thenReturn(registration);
        when(registration.withSockJS()).thenReturn(sockJsRegistration);

        config.registerStompEndpoints(registry);

        verify(registration).setAllowedOriginPatterns(
                "http://localhost:*",
                "http://127.0.0.1:*",
                "https://localhost:*",
                "https://127.0.0.1:*"
        );
        verify(registration).withSockJS();
    }

    @Test
    void registerStompEndpoints_shouldSplitExactOriginsAndPatterns() {
        WebSocketConfig config = new WebSocketConfig(mock(WebSocketAuthChannelInterceptor.class));
        ReflectionTestUtils.setField(config, "allowedOrigins", "http://ai.huazhihotels.com, https://*.example.com");

        StompEndpointRegistry registry = mock(StompEndpointRegistry.class);
        StompWebSocketEndpointRegistration registration = mock(StompWebSocketEndpointRegistration.class);
        SockJsServiceRegistration sockJsRegistration = mock(SockJsServiceRegistration.class);
        when(registry.addEndpoint("/ws")).thenReturn(registration);
        when(registration.setAllowedOrigins(any(String[].class))).thenReturn(registration);
        when(registration.setAllowedOriginPatterns(any(String[].class))).thenReturn(registration);
        when(registration.withSockJS()).thenReturn(sockJsRegistration);

        config.registerStompEndpoints(registry);

        verify(registration).setAllowedOrigins("http://ai.huazhihotels.com");
        verify(registration).setAllowedOriginPatterns("https://*.example.com");
        verify(registration).withSockJS();
    }
}
