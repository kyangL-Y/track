package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTableFormulaCache;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.SmartTableFormulaCacheService;
import com.projectpilot.service.SmartTablePermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables/formulas")
@RequiredArgsConstructor
public class SmartTableFormulaController {

    private final SmartTableFormulaCacheService formulaService;
    private final SmartTablePermissionService permissionService;

    /**
     * 获取缓存的公式结果
     */
    @GetMapping("/cache/{tableId}/{recordId}/{fieldId}")
    public Result<SmartTableFormulaCache> getCachedResult(
            @PathVariable Long tableId,
            @PathVariable Long recordId,
            @PathVariable Long fieldId,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        SmartTableFormulaCache cache = formulaService.getCachedResult(tableId, recordId, fieldId);
        return Result.success(cache);
    }

    /**
     * 计算公式
     */
    @PostMapping("/calculate")
    public Result<?> calculateFormula(@RequestBody Map<String, Object> request) {
        String formula = (String) request.get("formula");
        @SuppressWarnings("unchecked")
        Map<String, Object> recordData = (Map<String, Object>) request.get("recordData");

        Object result = formulaService.calculateFormula(formula, recordData);
        return Result.success(result);
    }

    /**
     * 获取记录的所有公式结果
     */
    @GetMapping("/record/{tableId}/{recordId}")
    public Result<Map<Long, Object>> getRecordFormulaResults(
            @PathVariable Long tableId,
            @PathVariable Long recordId,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        Map<Long, Object> results = formulaService.getRecordFormulaResults(tableId, recordId);
        return Result.success(results);
    }

    /**
     * 清除记录的公式缓存
     */
    @DeleteMapping("/cache/record/{tableId}/{recordId}")
    public Result<?> clearRecordCache(
            @PathVariable Long tableId,
            @PathVariable Long recordId,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        formulaService.clearRecordCache(tableId, recordId);
        return Result.success();
    }

    /**
     * 清除字段的公式缓存
     */
    @DeleteMapping("/cache/field/{tableId}/{fieldId}")
    public Result<?> clearFieldCache(
            @PathVariable Long tableId,
            @PathVariable Long fieldId,
            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        formulaService.clearFieldCache(tableId, fieldId);
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
