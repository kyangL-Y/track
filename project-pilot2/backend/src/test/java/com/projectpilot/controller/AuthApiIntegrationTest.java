package com.projectpilot.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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
    void login_unknownUser_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "user_not_exists_for_auth_test",
                                  "password": "Aa123456!"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("用户不存在"));
    }

    @Test
    void register_returnsSuccessForUniqueUser() throws Exception {
        String username = "itest_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String email = username + "@example.com";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "%s",
                                  "password": "Aa123456!",
                                  "email": "%s",
                                  "nickname": "%s"
                                }
                                """.formatted(username, email, username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
