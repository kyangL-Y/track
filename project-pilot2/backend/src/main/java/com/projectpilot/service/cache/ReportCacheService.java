package com.projectpilot.service.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Slf4j
@Service
public class ReportCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private static final Duration REPORT_TTL = Duration.ofMinutes(5);
    private static final String KEY_PREFIX = "report:";

    public ReportCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private String buildKey(String type, Map<String, Object> params) {
        // Use type + serialized params to avoid hash collisions
        String paramsPart;
        try {
            paramsPart = params != null && !params.isEmpty()
                    ? objectMapper.writeValueAsString(params) : "empty";
        } catch (Exception e) {
            paramsPart = String.valueOf(params != null ? params.hashCode() : 0);
        }
        return KEY_PREFIX + type + ":" + paramsPart.hashCode();
    }

    public Map<String, Object> getCachedReport(String type, Map<String, Object> params) {
        try {
            String key = buildKey(type, params);
            String json = redisTemplate.opsForValue().get(key);
            if (json != null) {
                log.debug("Report cache hit: {}", key);
                return objectMapper.readValue(json, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("Report cache read failed: {}", e.getMessage());
        }
        return null;
    }

    public void cacheReport(String type, Map<String, Object> params, Map<String, Object> result) {
        try {
            String key = buildKey(type, params);
            String json = objectMapper.writeValueAsString(result);
            redisTemplate.opsForValue().set(key, json, REPORT_TTL);
            log.debug("Report cached: {}", key);
        } catch (Exception e) {
            log.warn("Report cache write failed: {}", e.getMessage());
        }
    }
}
