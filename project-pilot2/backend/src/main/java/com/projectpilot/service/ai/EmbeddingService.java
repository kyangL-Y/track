package com.projectpilot.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Embedding 服务 - 使用阿里云 DashScope API 生成文本向量
 * 模型：text-embedding-v2 (兼容 BGE 场景)
 */
@Slf4j
@Service
public class EmbeddingService {

    @Value("${ai.dashscope.api-key}")
    private String apiKey;

    private static final String EMBEDDING_API_URL = "https://dashscope.aliyuncs.com/api/v1/services/embeddings/text-embedding/text-embedding";

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public EmbeddingService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 获取文本的向量表示
     */
    public List<Float> getEmbedding(String text) {
        try {
            return callEmbeddingApi(text);
        } catch (Exception e) {
            log.error("获取 Embedding 失败", e);
            throw new RuntimeException("获取 Embedding 失败: " + e.getMessage(), e);
        }
    }

    private List<Float> callEmbeddingApi(String text) throws IOException {
        Map<String, Object> requestMap = new HashMap<>();
        requestMap.put("model", "text-embedding-v2");
        Map<String, Object> input = new HashMap<>();
        input.put("texts", List.of(text));
        requestMap.put("input", input);
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("text_type", "query");
        requestMap.put("parameters", parameters);
        String requestBody = objectMapper.writeValueAsString(requestMap);

        Request request = new Request.Builder()
                .url(EMBEDDING_API_URL)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("Embedding API 调用失败: {} - {}", response.code(), response.message());
                throw new IOException("Embedding API 调用失败: " + response.code());
            }

            String responseBody = response.body().string();
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode embeddings = root.path("output").path("embeddings");

            if (embeddings.isArray() && embeddings.size() > 0) {
                JsonNode embedding = embeddings.get(0).path("embedding");
                List<Float> result = new ArrayList<>();
                for (JsonNode value : embedding) {
                    result.add((float) value.asDouble());
                }
                return result;
            }

            throw new IOException("Embedding API 响应格式错误");
        }
    }
}
