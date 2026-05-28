package com.projectpilot.service;

import java.util.List;
import java.util.Map;

public interface SmartTableAiService {

    /**
     * AI 自动填充：为指定字段的所有记录批量生成 AI 内容
     */
    Map<String, Object> autofillField(Long tableId, Long fieldId, String prompt, List<String> sourceFields, String aiMode);

    /**
     * AI 自动填充单条记录
     */
    String autofillSingleRecord(Long tableId, Long fieldId, Long recordId, String prompt, List<String> sourceFields, String aiMode);

    /**
     * 自然语言生成公式
     */
    Map<String, String> generateFormula(String description, List<Map<String, String>> fieldInfo);

    /**
     * AI 数据分析洞察
     */
    Map<String, Object> analyzeTable(Long tableId, String query);

    /**
     * AI 字段值建议
     */
    List<String> suggestFieldValues(Long tableId, String fieldKey, String partialInput, int limit);

    /**
     * AI 自动识别导入数据的字段类型
     */
    List<Map<String, String>> detectFieldTypes(List<Map<String, Object>> sampleData);
}
