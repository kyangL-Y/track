package com.projectpilot.controller;

import com.projectpilot.common.Result;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthApiHttpIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        String dbHost = env("DB_HOST", "localhost");
        String dbPort = env("DB_PORT", "3306");
        String dbUser = env("DB_MASTER_USERNAME", env("DB_USERNAME", "root"));
        String dbPassword = env("DB_MASTER_PASSWORD", env("DB_PASSWORD", ""));
        String jwtSecret = env("JWT_SECRET", "abcdefghijklmnopqrstuvwxyz123456");

        registry.add("spring.datasource.url", () ->
                "jdbc:mysql://" + dbHost + ":" + dbPort + "/project_pilot?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true");
        registry.add("spring.datasource.username", () -> dbUser);
        registry.add("spring.datasource.password", () -> dbPassword);
        registry.add("spring.data.redis.host", () -> env("REDIS_HOST", "localhost"));
        registry.add("spring.data.redis.port", () -> env("REDIS_PORT", "6379"));
        registry.add("spring.data.redis.password", () -> env("REDIS_PASSWORD", ""));
        registry.add("jwt.secret", () -> jwtSecret);
    }

    @Test
    void login_unknownUser_returnsBadRequest_overHttp() {
        ResponseEntity<Result<Void>> response = exchange("/api/auth/login", Map.of(
                "username", "user_not_exists_for_http_auth_test",
                "password", "Aa123456!"
        ));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("用户不存在", response.getBody().getMessage());
    }

    @Test
    void register_returnsSuccessForUniqueUser_overHttp() {
        String username = "http_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        ResponseEntity<Result<Void>> response = exchange("/api/auth/register", new LinkedHashMap<>() {{
            put("username", username);
            put("password", "Aa123456!");
            put("email", username + "@example.com");
            put("nickname", username);
        }});

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(200, response.getBody().getCode());
    }

    private ResponseEntity<Result<Void>> exchange(String path, Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        return restTemplate.exchange(
                "http://127.0.0.1:" + port + path,
                HttpMethod.POST,
                entity,
                new ParameterizedTypeReference<>() {}
        );
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
