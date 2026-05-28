package com.projectpilot.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private static final List<String> DEFAULT_ALLOWED_ORIGIN_PATTERNS = List.of(
            "http://localhost:*",
            "http://127.0.0.1:*",
            "https://localhost:*",
            "https://127.0.0.1:*"
    );

    private final WebSocketAuthChannelInterceptor webSocketAuthChannelInterceptor;

    @Value("${cors.allowed-origins:}")
    private String allowedOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/topic");
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthChannelInterceptor);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        List<String> configuredOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .collect(Collectors.toList());

        var registration = registry.addEndpoint("/ws");
        if (configuredOrigins.isEmpty()) {
            registration.setAllowedOriginPatterns(DEFAULT_ALLOWED_ORIGIN_PATTERNS.toArray(String[]::new));
        } else {
            List<String> exactOrigins = new ArrayList<>();
            List<String> originPatterns = new ArrayList<>();
            for (String origin : configuredOrigins) {
                if (origin.contains("*")) {
                    originPatterns.add(origin);
                } else {
                    exactOrigins.add(origin);
                }
            }
            if (!exactOrigins.isEmpty()) {
                registration.setAllowedOrigins(exactOrigins.toArray(String[]::new));
            }
            if (!originPatterns.isEmpty()) {
                registration.setAllowedOriginPatterns(originPatterns.toArray(String[]::new));
            }
        }
        registration.withSockJS();
    }
}
