package com.projectpilot.service.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class QwenService {

    @Value("${ai.dashscope.api-key}")
    private String apiKey;

    @Value("${ai.model}")
    private String model;

    @Value("${ai.temperature:0.7}")
    private double temperature;

    @Value("${ai.max-tokens:2000}")
    private int maxTokens;

    private static final String QWEN_API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";

    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public QwenService() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 通用聊天接口，发送 prompt 并返回文本响应
     */
    public String chat(String prompt) {
        try {
            return callQwenApi(prompt);
        } catch (Exception e) {
            log.error("Qwen chat 失败", e);
            return "AI 服务暂时不可用，请稍后重试";
        }
    }

    /**
     * 流式聊天接口 - 使用 SSE 逐 token 返回
     */
    public void chatStream(String prompt, String systemPrompt, java.util.function.Consumer<String> onToken, Runnable onComplete) {
        try {
            callQwenApiStream(prompt, systemPrompt, onToken, onComplete);
        } catch (Exception e) {
            log.error("Qwen stream chat failed", e);
            onToken.accept("AI 服务暂时不可用，请稍后重试");
            onComplete.run();
        }
    }

    private void callQwenApiStream(String prompt, String systemPrompt, java.util.function.Consumer<String> onToken, Runnable onComplete) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);

        ObjectNode input = objectMapper.createObjectNode();
        ArrayNode messages = objectMapper.createArrayNode();

        ObjectNode sysMsg = objectMapper.createObjectNode();
        sysMsg.put("role", "system");
        sysMsg.put("content", systemPrompt != null ? systemPrompt : "你是ProjectPilot智能助手，一个专业的项目管理和CRM系统助手。回答要简洁专业。");
        messages.add(sysMsg);

        ObjectNode userMsg = objectMapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        messages.add(userMsg);
        input.set("messages", messages);
        root.set("input", input);

        ObjectNode parameters = objectMapper.createObjectNode();
        parameters.put("result_format", "message");
        parameters.put("temperature", temperature);
        parameters.put("max_tokens", maxTokens);
        parameters.put("incremental_output", true);
        root.set("parameters", parameters);

        // Enable SSE streaming
        String requestBody = objectMapper.writeValueAsString(root);

        Request request = new Request.Builder()
                .url(QWEN_API_URL)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-DashScope-SSE", "enable")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("Qwen stream API failed: {} - {}", response.code(), response.message());
                onToken.accept("AI 服务暂时不可用");
                onComplete.run();
                return;
            }

            ResponseBody body = response.body();
            if (body == null) {
                onComplete.run();
                return;
            }

            try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(body.byteStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("data:")) {
                        String data = line.substring(5).trim();
                        if ("[DONE]".equals(data)) break;
                        try {
                            JsonNode event = objectMapper.readTree(data);
                            JsonNode choices = event.path("output").path("choices");
                            if (choices.isArray() && choices.size() > 0) {
                                String content = choices.get(0).path("message").path("content").asText("");
                                if (!content.isEmpty()) {
                                    onToken.accept(content);
                                }
                            }
                        } catch (Exception ignore) {
                            // skip malformed SSE lines
                        }
                    }
                }
            }
            onComplete.run();
        }
    }

    /**
     * 生成 AI 建议
     * @param projectInfo 项目信息
     * @param relevantCases 相关历史案例
     * @return AI 建议结果
     */
    public AiSuggestionResult generateSuggestion(String projectInfo, List<String> relevantCases) {
        String prompt = buildPrompt(projectInfo, relevantCases);

        try {
            String response = callQwenApi(prompt);
            return parseResponse(response);
        } catch (Exception e) {
            log.error("调用 Qwen API 失败", e);
            return getDefaultSuggestion();
        }
    }

    private String buildPrompt(String projectInfo, List<String> relevantCases) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个项目管理专家，请基于以下信息为新项目提供建议。\n\n");
        sb.append("## 新项目信息\n");
        sb.append(projectInfo);
        sb.append("\n\n## 相关历史案例\n");

        if (relevantCases != null && !relevantCases.isEmpty()) {
            for (int i = 0; i < relevantCases.size(); i++) {
                sb.append(String.format("案例 %d: %s\n", i + 1, relevantCases.get(i)));
            }
        } else {
            sb.append("暂无相关历史案例\n");
        }

        sb.append("\n## 请生成以下内容（使用 JSON 格式返回）\n");
        sb.append("1. insights: 关键洞察（基于历史案例的重要发现）\n");
        sb.append("2. risks: 风险预警（可能遇到的问题和挑战）\n");
        sb.append("3. recommendations: 执行建议（具体的行动建议）\n");
        sb.append("\n要求：三个字段都必须存在且内容非空；每个字段至少 3 条要点，用 1. 2. 3. 编号。\n");
        sb.append("注意：不要输出 Markdown 代码块，不要输出解释文字，只输出 JSON。\n");
        sb.append("\n请直接返回 JSON 格式，不要包含其他内容：\n");
        sb.append("{\"insights\": \"...\", \"risks\": \"...\", \"recommendations\": \"...\"}\n");

        return sb.toString();
    }

    private String callQwenApi(String prompt) throws IOException {
        // 使用 ObjectMapper 安全构建 JSON，避免特殊字符导致的问题
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);

        ObjectNode input = objectMapper.createObjectNode();
        ArrayNode messages = objectMapper.createArrayNode();

        // 添加系统消息，保持与 chatWithTools 一致的角色定义
        ObjectNode sysMsg = objectMapper.createObjectNode();
        sysMsg.put("role", "system");
        sysMsg.put("content", "你是ProjectPilot智能助手，一个专业的项目管理和CRM系统助手。回答要简洁专业。");
        messages.add(sysMsg);

        ObjectNode message = objectMapper.createObjectNode();
        message.put("role", "user");
        message.put("content", prompt);
        messages.add(message);
        input.set("messages", messages);
        root.set("input", input);

        ObjectNode parameters = objectMapper.createObjectNode();
        parameters.put("result_format", "message");
        parameters.put("temperature", temperature);
        parameters.put("max_tokens", maxTokens);
        root.set("parameters", parameters);

        String requestBody = objectMapper.writeValueAsString(root);

        Request request = new Request.Builder()
                .url(QWEN_API_URL)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error("Qwen API 调用失败: {} - {}", response.code(), response.message());
                throw new IOException("Qwen API 调用失败: " + response.code());
            }

            String responseBody = response.body().string();
            log.debug("Qwen API 响应: {}", responseBody);

            // 解析响应获取生成的内容
            JsonNode responseRoot = objectMapper.readTree(responseBody);
            JsonNode output = responseRoot.path("output");
            JsonNode choices = output.path("choices");

            if (choices.isArray() && choices.size() > 0) {
                return choices.get(0).path("message").path("content").asText();
            }

            // 兼容旧格式
            return output.path("text").asText();
        }
    }

    private AiSuggestionResult parseResponse(String response) {
        AiSuggestionResult result = new AiSuggestionResult();

        try {
            // 尝试提取 JSON 部分
            String jsonStr = response;
            int startIdx = response.indexOf("{");
            int endIdx = response.lastIndexOf("}");
            if (startIdx >= 0 && endIdx > startIdx) {
                jsonStr = response.substring(startIdx, endIdx + 1);
            }

            JsonNode json = objectMapper.readTree(jsonStr);
            String insights = normalizeText(json.path("insights").asText(""));
            String risks = normalizeText(json.path("risks").asText(""));
            String recommendations = normalizeText(json.path("recommendations").asText(""));
            // 为空则留空，交由上层触发异步重新生成，避免“暂无xxx”被误判为已生成完成
            result.setInsights(insights);
            result.setRisks(risks);
            result.setRecommendations(recommendations);
        } catch (Exception e) {
            log.warn("解析 AI 响应失败，将触发重新生成: {}", e.getMessage());
            result.setInsights("");
            result.setRisks("");
            result.setRecommendations("");
        }

        return result;
    }

    private AiSuggestionResult getDefaultSuggestion() {
        AiSuggestionResult result = new AiSuggestionResult();
        // 这里保留提示文案，前端可展示；但 risks/recommendations 置空，让上层判定为不完整并触发重试
        result.setInsights("AI 服务暂时不可用，请稍后重试");
        result.setRisks("");
        result.setRecommendations("");
        return result;
    }

    private String normalizeText(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty() || "null".equalsIgnoreCase(trimmed)) {
            return "";
        }
        return trimmed;
    }

    @lombok.Data
    public static class AiSuggestionResult {
        private String insights;
        private String risks;
        private String recommendations;
    }

    @lombok.Data
    public static class ToolCallResult {
        private boolean hasToolCall;
        private String functionName;
        private Map<String, Object> arguments;
        private String textResponse;

        public static ToolCallResult text(String response) {
            ToolCallResult r = new ToolCallResult();
            r.setHasToolCall(false);
            r.setTextResponse(response);
            return r;
        }

        public static ToolCallResult toolCall(String name, Map<String, Object> args) {
            ToolCallResult r = new ToolCallResult();
            r.setHasToolCall(true);
            r.setFunctionName(name);
            r.setArguments(args);
            return r;
        }
    }

    /**
     * Chat with function calling tools support
     */
    public ToolCallResult chatWithTools(String prompt, ArrayNode tools) {
        try {
            return callQwenApiWithTools(prompt, tools);
        } catch (Exception e) {
            log.error("Qwen chatWithTools failed", e);
            return ToolCallResult.text("AI 服务暂时不可用，请稍后重试");
        }
    }

    private ToolCallResult callQwenApiWithTools(String prompt, ArrayNode tools) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", model);

        ObjectNode input = objectMapper.createObjectNode();
        ArrayNode messages = objectMapper.createArrayNode();

        ObjectNode sysMsg = objectMapper.createObjectNode();
        sysMsg.put("role", "system");
        sysMsg.put("content", "你是ProjectPilot智能助手，一个专业、高效的项目管理和CRM系统AI助手。\n" +
                "\n" +
                "## 工具调用规则（最高优先级）\n" +
                "1. 用户要求创建/新建任务 → 必须调用 create_task\n" +
                "2. 用户要求更新/修改任务状态 → 必须调用 update_task\n" +
                "3. 用户要求创建/新建项目 → 必须调用 create_project\n" +
                "4. 用户要求更新/修改项目 → 必须调用 update_project\n" +
                "5. 用户要求创建/写文档 → 必须调用 create_document\n" +
                "6. 用户要求创建/新增客户 → 必须调用 create_client\n" +
                "7. 用户要求做表/建表/盈亏表/统计表/报表/对比表 → 必须调用 create_smart_table，自动设计字段(fields)和预填数据(records)\n" +
                "8. 参数尽量从用户消息和上下文中提取，不要遗漏\n" +
                "9. 如果用户意图模糊但涉及创建/更新操作，优先调用工具而非回复文本\n" +
                "\n" +
                "## 纯文本回复场景\n" +
                "当用户只是聊天、提问、查询数据时，直接回复文本，不调用工具\n" +
                "\n" +
                "## 回复要求\n" +
                "- 直接给出结果，不说\"正在查询/将为您调用\"\n" +
                "- 简洁专业，关键信息加粗\n" +
                "- 列表用编号，数据引用具体数字\n" +
                "- 发现异常数据主动提醒\n");
        messages.add(sysMsg);

        ObjectNode userMsg = objectMapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        messages.add(userMsg);
        input.set("messages", messages);
        root.set("input", input);

        ObjectNode parameters = objectMapper.createObjectNode();
        parameters.put("result_format", "message");
        parameters.put("temperature", 0.5);
        parameters.put("max_tokens", 4096);
        parameters.set("tools", tools);
        root.set("parameters", parameters);

        String requestBody = objectMapper.writeValueAsString(root);
        log.debug("Qwen API tools request: model={}, tools_count={}", model, tools.size());

        Request request = new Request.Builder()
                .url(QWEN_API_URL)
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                String errBody = response.body() != null ? response.body().string() : "";
                log.error("Qwen API with tools failed: {} - {} body: {}", response.code(), response.message(), errBody);
                throw new IOException("Qwen API 调用失败: " + response.code());
            }

            String responseBody = response.body().string();
            log.debug("Qwen API tools response: {}", responseBody);

            JsonNode responseRoot = objectMapper.readTree(responseBody);
            JsonNode output = responseRoot.path("output");
            JsonNode choices = output.path("choices");

            if (choices.isArray() && choices.size() > 0) {
                JsonNode message = choices.get(0).path("message");
                JsonNode toolCalls = message.path("tool_calls");

                if (toolCalls.isArray() && toolCalls.size() > 0) {
                    JsonNode firstCall = toolCalls.get(0);
                    JsonNode function = firstCall.path("function");
                    String fnName = function.path("name").asText();
                    JsonNode argsNode = function.path("arguments");

                    // Handle both string and object arguments formats
                    @SuppressWarnings("unchecked")
                    Map<String, Object> args;
                    if (argsNode.isObject()) {
                        args = objectMapper.convertValue(argsNode, HashMap.class);
                    } else {
                        String argsStr = argsNode.asText("{}");
                        args = objectMapper.readValue(argsStr, HashMap.class);
                    }
                    return ToolCallResult.toolCall(fnName, args);
                }

                String content = message.path("content").asText("");
                return ToolCallResult.text(content);
            }

            return ToolCallResult.text(output.path("text").asText(""));
        }
    }
}
