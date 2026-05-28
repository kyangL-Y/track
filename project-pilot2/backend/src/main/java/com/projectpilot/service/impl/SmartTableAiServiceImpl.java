package com.projectpilot.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import com.projectpilot.service.SmartTableAiService;
import com.projectpilot.service.ai.QwenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartTableAiServiceImpl implements SmartTableAiService {

    private final QwenService qwenService;
    private final SmartTableFieldMapper fieldMapper;
    private final SmartTableRecordMapper recordMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Map<String, Object> autofillField(Long tableId, Long fieldId,
                                              String prompt, List<String> sourceFields, String aiMode) {
        SmartTableField targetField = fieldMapper.selectById(fieldId);
        if (targetField == null) {
            throw new RuntimeException("字段不存在");
        }

        List<SmartTableField> allFields = fieldMapper.selectByTableId(tableId);
        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);

        Map<String, String> fieldNameMap = allFields.stream()
                .collect(Collectors.toMap(SmartTableField::getFieldKey, SmartTableField::getName));

        int successCount = 0;
        int failCount = 0;
        List<Map<String, Object>> results = new ArrayList<>();

        for (SmartTableRecord record : records) {
            try {
                String generatedValue = generateForRecord(record, prompt, sourceFields, fieldNameMap, aiMode);
                if (generatedValue != null && !generatedValue.isEmpty()) {
                    Map<String, Object> data = record.getData();
                    if (data == null) data = new HashMap<>();
                    data.put(targetField.getFieldKey(), generatedValue);
                    record.setData(data);
                    recordMapper.updateById(record);
                    successCount++;

                    Map<String, Object> resultItem = new HashMap<>();
                    resultItem.put("recordId", record.getId());
                    resultItem.put("value", generatedValue);
                    results.add(resultItem);
                }
            } catch (Exception e) {
                log.warn("AI autofill failed for record {}: {}", record.getId(), e.getMessage());
                failCount++;
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("success", successCount);
        response.put("failed", failCount);
        response.put("total", records.size());
        response.put("results", results);
        return response;
    }

    @Override
    public String autofillSingleRecord(Long tableId, Long fieldId, Long recordId,
                                        String prompt, List<String> sourceFields, String aiMode) {
        SmartTableField targetField = fieldMapper.selectById(fieldId);
        SmartTableRecord record = recordMapper.selectById(recordId);
        if (targetField == null || record == null) {
            throw new RuntimeException("字段或记录不存在");
        }

        List<SmartTableField> allFields = fieldMapper.selectByTableId(tableId);
        Map<String, String> fieldNameMap = allFields.stream()
                .collect(Collectors.toMap(SmartTableField::getFieldKey, SmartTableField::getName));

        String generatedValue = generateForRecord(record, prompt, sourceFields, fieldNameMap, aiMode);

        if (generatedValue != null) {
            Map<String, Object> data = record.getData();
            if (data == null) data = new HashMap<>();
            data.put(targetField.getFieldKey(), generatedValue);
            record.setData(data);
            recordMapper.updateById(record);
        }

        return generatedValue;
    }

    private String generateForRecord(SmartTableRecord record, String prompt,
                                      List<String> sourceFields, Map<String, String> fieldNameMap, String aiMode) {
        Map<String, Object> data = record.getData();
        if (data == null) data = new HashMap<>();

        StringBuilder context = new StringBuilder();
        if (sourceFields != null && !sourceFields.isEmpty()) {
            for (String fieldKey : sourceFields) {
                String fieldName = fieldNameMap.getOrDefault(fieldKey, fieldKey);
                Object val = data.get(fieldKey);
                if (val != null) {
                    context.append(fieldName).append(": ").append(val).append("\n");
                }
            }
        } else {
            for (Map.Entry<String, Object> entry : data.entrySet()) {
                String fieldName = fieldNameMap.getOrDefault(entry.getKey(), entry.getKey());
                if (entry.getValue() != null) {
                    context.append(fieldName).append(": ").append(entry.getValue()).append("\n");
                }
            }
        }

        String systemPrompt = buildAiModePrompt(aiMode, prompt, context.toString());
        return qwenService.chat(systemPrompt);
    }

    private String buildAiModePrompt(String aiMode, String userPrompt, String context) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个数据处理助手。根据以下数据和指令，生成结果。\n\n");
        sb.append("【数据】\n").append(context).append("\n");

        switch (aiMode != null ? aiMode : "autofill") {
            case "classify":
                sb.append("【任务】对以上数据进行分类。").append(userPrompt != null ? userPrompt : "").append("\n");
                sb.append("【要求】只返回分类结果，不要解释。");
                break;
            case "summarize":
                sb.append("【任务】对以上数据进行摘要总结。").append(userPrompt != null ? userPrompt : "").append("\n");
                sb.append("【要求】返回简洁的摘要，不超过100字。");
                break;
            case "extract":
                sb.append("【任务】从以上数据中提取信息。").append(userPrompt != null ? userPrompt : "").append("\n");
                sb.append("【要求】只返回提取的信息，不要解释。");
                break;
            case "translate":
                sb.append("【任务】翻译以上数据。").append(userPrompt != null ? userPrompt : "").append("\n");
                sb.append("【要求】只返回翻译结果。");
                break;
            default:
                sb.append("【任务】").append(userPrompt != null ? userPrompt : "根据以上数据生成合适的内容").append("\n");
                sb.append("【要求】直接返回生成的内容，不要解释、不要加前缀。");
                break;
        }
        return sb.toString();
    }

    @Override
    public Map<String, String> generateFormula(String description, List<Map<String, String>> fieldInfo) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是公式生成专家。根据用户的自然语言描述，生成表格公式。\n\n");
        prompt.append("【可用字段】\n");
        for (Map<String, String> fi : fieldInfo) {
            prompt.append("- {").append(fi.get("key")).append("} (").append(fi.get("name"))
                    .append(", 类型: ").append(fi.get("type")).append(")\n");
        }
        prompt.append("\n【用户需求】").append(description).append("\n");
        prompt.append("\n【支持的函数】SUM, AVG, MIN, MAX, COUNT, IF, CONCAT, ABS, ROUND, NOW, TODAY\n");
        prompt.append("【字段引用格式】{field_key}\n");
        prompt.append("\n请以 JSON 格式返回：{\"formula\": \"公式表达式\", \"explanation\": \"公式解释\"}\n");
        prompt.append("不要输出任何其他内容，只输出 JSON。");

        String response = qwenService.chat(prompt.toString());

        Map<String, String> result = new HashMap<>();
        try {
            String jsonStr = response;
            int start = response.indexOf("{");
            int end = response.lastIndexOf("}");
            if (start >= 0 && end > start) {
                jsonStr = response.substring(start, end + 1);
            }
            JsonNode json = objectMapper.readTree(jsonStr);
            result.put("formula", json.path("formula").asText(""));
            result.put("explanation", json.path("explanation").asText(""));
        } catch (Exception e) {
            log.warn("Failed to parse formula response: {}", response);
            result.put("formula", response.trim());
            result.put("explanation", "AI 生成的公式");
        }
        return result;
    }

    @Override
    public Map<String, Object> analyzeTable(Long tableId, String query) {
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);

        StringBuilder dataContext = new StringBuilder();
        dataContext.append("表格共有 ").append(records.size()).append(" 条记录，")
                .append(fields.size()).append(" 个字段。\n\n");
        dataContext.append("【字段列表】\n");
        for (SmartTableField f : fields) {
            dataContext.append("- ").append(f.getName()).append(" (").append(f.getFieldType()).append(")\n");
        }

        dataContext.append("\n【数据样本（最多20条）】\n");
        int sampleSize = Math.min(records.size(), 20);
        for (int i = 0; i < sampleSize; i++) {
            SmartTableRecord rec = records.get(i);
            Map<String, Object> data = rec.getData();
            if (data != null) {
                dataContext.append("记录").append(i + 1).append(": ");
                for (SmartTableField f : fields) {
                    Object val = data.get(f.getFieldKey());
                    if (val != null) {
                        dataContext.append(f.getName()).append("=").append(val).append(", ");
                    }
                }
                dataContext.append("\n");
            }
        }

        Map<String, Object> stats = computeBasicStats(fields, records);

        StringBuilder prompt = new StringBuilder();
        prompt.append("你是数据分析专家。分析以下表格数据并提供洞察。\n\n");
        prompt.append(dataContext);
        prompt.append("\n【基础统计】\n").append(objectMapper.valueToTree(stats).toString()).append("\n");

        if (query != null && !query.trim().isEmpty()) {
            prompt.append("\n【用户问题】").append(query).append("\n");
        }

        prompt.append("\n请返回 JSON 格式的分析结果：\n");
        prompt.append("{\n");
        prompt.append("  \"summary\": \"数据概览（2-3句话）\",\n");
        prompt.append("  \"insights\": [\"洞察1\", \"洞察2\", \"洞察3\"],\n");
        prompt.append("  \"anomalies\": [\"异常1\"],\n");
        prompt.append("  \"suggestions\": [\"建议1\", \"建议2\"],\n");
        prompt.append("  \"answer\": \"如果有用户问题，直接回答\"\n");
        prompt.append("}\n");
        prompt.append("不要输出任何其他内容，只输出 JSON。");

        String response = qwenService.chat(prompt.toString());

        Map<String, Object> result = new HashMap<>();
        result.put("stats", stats);
        try {
            String jsonStr = response;
            int start = response.indexOf("{");
            int end = response.lastIndexOf("}");
            if (start >= 0 && end > start) {
                jsonStr = response.substring(start, end + 1);
            }
            JsonNode json = objectMapper.readTree(jsonStr);
            result.put("summary", json.path("summary").asText(""));
            result.put("insights", jsonNodeToList(json.path("insights")));
            result.put("anomalies", jsonNodeToList(json.path("anomalies")));
            result.put("suggestions", jsonNodeToList(json.path("suggestions")));
            result.put("answer", json.path("answer").asText(""));
        } catch (Exception e) {
            log.warn("Failed to parse analysis response: {}", response);
            result.put("summary", response);
            result.put("insights", List.of());
            result.put("anomalies", List.of());
            result.put("suggestions", List.of());
        }
        return result;
    }

    private List<String> jsonNodeToList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            node.forEach(n -> list.add(n.asText()));
        }
        return list;
    }

    private Map<String, Object> computeBasicStats(List<SmartTableField> fields, List<SmartTableRecord> records) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalRecords", records.size());

        for (SmartTableField field : fields) {
            String type = field.getFieldType();
            if ("number".equals(type) || "currency".equals(type) || "percent".equals(type) || "progress".equals(type)) {
                List<Double> values = new ArrayList<>();
                for (SmartTableRecord rec : records) {
                    Object val = rec.getData() != null ? rec.getData().get(field.getFieldKey()) : null;
                    if (val != null) {
                        try {
                            values.add(Double.parseDouble(val.toString()));
                        } catch (NumberFormatException ignored) {}
                    }
                }
                if (!values.isEmpty()) {
                    Map<String, Object> fieldStats = new LinkedHashMap<>();
                    fieldStats.put("count", values.size());
                    fieldStats.put("sum", values.stream().mapToDouble(Double::doubleValue).sum());
                    fieldStats.put("avg", values.stream().mapToDouble(Double::doubleValue).average().orElse(0));
                    fieldStats.put("min", values.stream().mapToDouble(Double::doubleValue).min().orElse(0));
                    fieldStats.put("max", values.stream().mapToDouble(Double::doubleValue).max().orElse(0));
                    stats.put(field.getName(), fieldStats);
                }
            } else if ("select".equals(type)) {
                Map<String, Integer> distribution = new LinkedHashMap<>();
                for (SmartTableRecord rec : records) {
                    Object val = rec.getData() != null ? rec.getData().get(field.getFieldKey()) : null;
                    if (val != null) {
                        distribution.merge(val.toString(), 1, Integer::sum);
                    }
                }
                if (!distribution.isEmpty()) {
                    stats.put(field.getName() + "_distribution", distribution);
                }
            }
        }
        return stats;
    }

    @Override
    public List<String> suggestFieldValues(Long tableId, String fieldKey, String partialInput, int limit) {
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        SmartTableField targetField = fields.stream()
                .filter(f -> f.getFieldKey().equals(fieldKey))
                .findFirst().orElse(null);
        if (targetField == null) return List.of();

        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);

        Set<String> existingValues = new LinkedHashSet<>();
        for (SmartTableRecord rec : records) {
            Object val = rec.getData() != null ? rec.getData().get(fieldKey) : null;
            if (val != null && !val.toString().isEmpty()) {
                existingValues.add(val.toString());
            }
        }

        StringBuilder prompt = new StringBuilder();
        prompt.append("根据以下字段信息和已有值，建议").append(limit).append("个可能的新值。\n\n");
        prompt.append("字段名: ").append(targetField.getName()).append("\n");
        prompt.append("字段类型: ").append(targetField.getFieldType()).append("\n");
        prompt.append("已有值: ").append(String.join(", ", existingValues)).append("\n");
        if (partialInput != null && !partialInput.isEmpty()) {
            prompt.append("用户输入: ").append(partialInput).append("\n");
        }
        prompt.append("\n请返回一个 JSON 数组，包含建议值。只返回 JSON，不要其他内容。\n");
        prompt.append("例如: [\"值1\", \"值2\", \"值3\"]");

        String response = qwenService.chat(prompt.toString());
        List<String> suggestions = new ArrayList<>();
        try {
            String jsonStr = response.trim();
            int start = jsonStr.indexOf("[");
            int end = jsonStr.lastIndexOf("]");
            if (start >= 0 && end > start) {
                jsonStr = jsonStr.substring(start, end + 1);
            }
            JsonNode arr = objectMapper.readTree(jsonStr);
            if (arr.isArray()) {
                arr.forEach(n -> suggestions.add(n.asText()));
            }
        } catch (Exception e) {
            log.warn("Failed to parse suggestions: {}", response);
        }
        return suggestions;
    }

    @Override
    public List<Map<String, String>> detectFieldTypes(List<Map<String, Object>> sampleData) {
        if (sampleData == null || sampleData.isEmpty()) return List.of();

        StringBuilder prompt = new StringBuilder();
        prompt.append("分析以下数据样本，识别每列的最佳字段类型。\n\n");
        prompt.append("【数据样本】\n");

        int sampleSize = Math.min(sampleData.size(), 5);
        for (int i = 0; i < sampleSize; i++) {
            prompt.append("行").append(i + 1).append(": ").append(sampleData.get(i)).append("\n");
        }

        prompt.append("\n【可用类型】text, textarea, number, currency, percent, select, multi_select, ");
        prompt.append("checkbox, date, datetime, url, email, phone, rating, progress, person\n");
        prompt.append("\n返回 JSON 数组：[{\"key\": \"列名\", \"name\": \"中文名\", \"type\": \"字段类型\"}]\n");
        prompt.append("只返回 JSON，不要其他内容。");

        String response = qwenService.chat(prompt.toString());
        List<Map<String, String>> result = new ArrayList<>();
        try {
            String jsonStr = response.trim();
            int start = jsonStr.indexOf("[");
            int end = jsonStr.lastIndexOf("]");
            if (start >= 0 && end > start) {
                jsonStr = jsonStr.substring(start, end + 1);
            }
            JsonNode arr = objectMapper.readTree(jsonStr);
            if (arr.isArray()) {
                for (JsonNode node : arr) {
                    Map<String, String> item = new HashMap<>();
                    item.put("key", node.path("key").asText());
                    item.put("name", node.path("name").asText());
                    item.put("type", node.path("type").asText("text"));
                    result.add(item);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse field type detection: {}", response);
        }
        return result;
    }
}
