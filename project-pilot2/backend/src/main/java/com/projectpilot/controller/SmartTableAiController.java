package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.SmartTableAiService;
import com.projectpilot.service.SmartTablePermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables/ai")
@RequiredArgsConstructor
@Tag(name = "智能表格AI", description = "AI 自动填充、公式生成、数据洞察")
public class SmartTableAiController {

    private final SmartTableAiService aiService;
    private final SmartTablePermissionService permissionService;

    @Operation(summary = "AI 批量自动填充字段")
    @PostMapping("/{tableId}/autofill")
    public Result<Map<String, Object>> autofillField(
            @PathVariable Long tableId,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        Long fieldId = Long.valueOf(body.get("fieldId").toString());
        String prompt = (String) body.get("prompt");
        @SuppressWarnings("unchecked")
        List<String> sourceFields = (List<String>) body.get("sourceFields");
        String aiMode = (String) body.getOrDefault("aiMode", "autofill");
        return Result.success(aiService.autofillField(tableId, fieldId, prompt, sourceFields, aiMode));
    }

    @Operation(summary = "AI 单条记录自动填充")
    @PostMapping("/{tableId}/autofill-single")
    public Result<Map<String, Object>> autofillSingle(
            @PathVariable Long tableId,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        Long fieldId = Long.valueOf(body.get("fieldId").toString());
        Long recordId = Long.valueOf(body.get("recordId").toString());
        String prompt = (String) body.get("prompt");
        @SuppressWarnings("unchecked")
        List<String> sourceFields = (List<String>) body.get("sourceFields");
        String aiMode = (String) body.getOrDefault("aiMode", "autofill");
        String value = aiService.autofillSingleRecord(tableId, fieldId, recordId, prompt, sourceFields, aiMode);
        return Result.success(Map.of("value", value != null ? value : "", "recordId", recordId));
    }

    @Operation(summary = "AI 生成公式")
    @PostMapping("/generate-formula")
    public Result<Map<String, String>> generateFormula(@RequestBody Map<String, Object> body) {
        String description = (String) body.get("description");
        @SuppressWarnings("unchecked")
        List<Map<String, String>> fieldInfo = (List<Map<String, String>>) body.get("fields");
        return Result.success(aiService.generateFormula(description, fieldInfo));
    }

    @Operation(summary = "AI 数据洞察分析")
    @PostMapping("/{tableId}/analyze")
    public Result<Map<String, Object>> analyzeTable(
            @PathVariable Long tableId,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        String query = body != null ? body.get("query") : null;
        return Result.success(aiService.analyzeTable(tableId, query));
    }

    @Operation(summary = "AI 字段值建议")
    @PostMapping("/{tableId}/suggest")
    public Result<List<String>> suggestFieldValues(
            @PathVariable Long tableId,
            @RequestBody Map<String, Object> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        String fieldKey = (String) body.get("fieldKey");
        String partialInput = (String) body.get("input");
        int limit = body.containsKey("limit") ? Integer.parseInt(body.get("limit").toString()) : 5;
        return Result.success(aiService.suggestFieldValues(tableId, fieldKey, partialInput, limit));
    }

    @Operation(summary = "AI 检测字段类型")
    @PostMapping("/detect-field-types")
    public Result<List<Map<String, String>>> detectFieldTypes(@RequestBody Map<String, Object> body) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> sampleData = (List<Map<String, Object>>) body.get("data");
        return Result.success(aiService.detectFieldTypes(sampleData));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
