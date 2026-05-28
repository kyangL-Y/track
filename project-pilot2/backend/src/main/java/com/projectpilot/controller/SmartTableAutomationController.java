package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.SmartTableAutomation;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.SmartTablePermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.projectpilot.service.SmartTableAutomationService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables/{tableId}/automations")
@RequiredArgsConstructor
@Tag(name = "表格自动化", description = "自动化规则管理")
public class SmartTableAutomationController {

    private final SmartTableAutomationService automationService;
    private final SmartTablePermissionService permissionService;

    @Operation(summary = "获取表格的自动化规则列表")
    @GetMapping
    public Result<List<SmartTableAutomation>> listAutomations(@PathVariable Long tableId,
                                                              @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        return Result.success(automationService.getByTableId(tableId));
    }

    @Operation(summary = "创建自动化规则")
    @PostMapping
    public Result<SmartTableAutomation> createAutomation(@PathVariable Long tableId,
                                                         @RequestBody SmartTableAutomation automation,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        automation.setTableId(tableId);
        return Result.success(automationService.create(automation));
    }

    @Operation(summary = "更新自动化规则")
    @PutMapping("/{automationId}")
    public Result<SmartTableAutomation> updateAutomation(@PathVariable Long tableId,
                                                         @PathVariable Long automationId,
                                                         @RequestBody SmartTableAutomation automation,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        ensureManageAutomation(tableId, automationId, getUserId(userDetails));
        automation.setId(automationId);
        automation.setTableId(tableId);
        return Result.success(automationService.update(automation));
    }

    @Operation(summary = "删除自动化规则")
    @DeleteMapping("/{automationId}")
    public Result<Void> deleteAutomation(@PathVariable Long tableId,
                                         @PathVariable Long automationId,
                                         @AuthenticationPrincipal UserDetails userDetails) {
        ensureManageAutomation(tableId, automationId, getUserId(userDetails));
        automationService.delete(automationId);
        return Result.success(null);
    }

    @Operation(summary = "启用/禁用自动化")
    @PutMapping("/{automationId}/toggle")
    public Result<SmartTableAutomation> toggleAutomation(@PathVariable Long tableId,
                                                         @PathVariable Long automationId,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        ensureManageAutomation(tableId, automationId, getUserId(userDetails));
        return Result.success(automationService.toggle(automationId));
    }

    @Operation(summary = "手动触发自动化")
    @PostMapping("/{automationId}/trigger")
    public Result<Map<String, Object>> triggerAutomation(@PathVariable Long tableId,
                                                         @PathVariable Long automationId,
                                                         @RequestBody(required = false) Map<String, Object> context,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        ensureManageAutomation(tableId, automationId, getUserId(userDetails));
        return Result.success(automationService.trigger(automationId, context));
    }

    private void ensureManageAutomation(Long tableId, Long automationId, Long userId) {
        permissionService.assertCanManageTable(tableId, userId);
        boolean matched = automationService.getByTableId(tableId).stream()
                .anyMatch(automation -> automationId.equals(automation.getId()));
        if (!matched) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
