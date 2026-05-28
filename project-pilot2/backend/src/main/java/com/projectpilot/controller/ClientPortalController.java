package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.ClientPortalToken;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.ClientPortalService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/client-portal")
@RequiredArgsConstructor
public class ClientPortalController {

    private final ClientPortalService portalService;

    /**
     * 生成访问令牌
     */
    @PostMapping("/tokens/generate")
    public Result<ClientPortalToken> generateToken(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long clientId = Long.valueOf(request.get("clientId").toString());
        @SuppressWarnings("unchecked")
        Map<String, Object> permissions = (Map<String, Object>) request.get("permissions");

        ClientPortalToken token = portalService.generateToken(clientId, permissions, getCurrentUserId(userDetails));
        return Result.success(token);
    }

    /**
     * 验证令牌
     */
    @PostMapping("/tokens/validate")
    public Result<ClientPortalToken> validateToken(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        ClientPortalToken portalToken = portalService.validateToken(token);

        if (portalToken == null) {
            return Result.error("令牌无效或已过期");
        }

        return Result.success(portalToken);
    }

    /**
     * 撤销令牌
     */
    @PostMapping("/tokens/revoke")
    public Result<?> revokeToken(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        String token = request.get("token");
        boolean success = portalService.revokeToken(token, getCurrentUserId(userDetails));
        return success ? Result.success() : Result.error("撤销失败");
    }

    /**
     * 获取客户的所有令牌
     */
    @GetMapping("/tokens/{clientId}")
    public Result<List<ClientPortalToken>> getClientTokens(
            @PathVariable Long clientId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<ClientPortalToken> tokens = portalService.getClientTokens(clientId, getCurrentUserId(userDetails));
        return Result.success(tokens);
    }

    /**
     * 获取客户可访问的项目
     */
    @GetMapping("/projects/{clientId}")
    public Result<List<Map<String, Object>>> getAccessibleProjects(
            @PathVariable Long clientId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<Map<String, Object>> projects = portalService.getAccessibleProjects(clientId, getCurrentUserId(userDetails));
        return Result.success(projects);
    }

    /**
     * 获取客户可访问的文档
     */
    @GetMapping("/documents/{clientId}")
    public Result<List<Map<String, Object>>> getAccessibleDocuments(
            @PathVariable Long clientId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        List<Map<String, Object>> documents = portalService.getAccessibleDocuments(clientId, getCurrentUserId(userDetails));
        return Result.success(documents);
    }

    /**
     * 获取项目进度
     */
    @GetMapping("/projects/{clientId}/{projectId}/progress")
    public Result<Map<String, Object>> getProjectProgress(
            @PathVariable Long clientId,
            @PathVariable Long projectId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Map<String, Object> progress = portalService.getProjectProgress(clientId, projectId, getCurrentUserId(userDetails));
        return Result.success(progress);
    }

    /**
     * 获取访问统计
     */
    @GetMapping("/stats/{clientId}")
    public Result<Map<String, Object>> getAccessStats(
            @PathVariable Long clientId,
            @RequestParam(defaultValue = "30") int days,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Map<String, Object> stats = portalService.getAccessStats(clientId, days, getCurrentUserId(userDetails));
        return Result.success(stats);
    }

    /**
     * 更新令牌权限
     */
    @PutMapping("/tokens/{tokenId}/permissions")
    public Result<?> updateTokenPermissions(
            @PathVariable Long tokenId,
            @RequestBody Map<String, Object> permissions,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean success = portalService.updateTokenPermissions(tokenId, permissions, getCurrentUserId(userDetails));
        return success ? Result.success() : Result.error("更新失败");
    }

    /**
     * 延长令牌有效期
     */
    @PutMapping("/tokens/{tokenId}/extend")
    public Result<?> extendTokenExpiry(
            @PathVariable Long tokenId,
            @RequestParam int days,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        boolean success = portalService.extendTokenExpiry(tokenId, days, getCurrentUserId(userDetails));
        return success ? Result.success() : Result.error("延长失败");
    }

    /**
     * 客户门户访问接口
     */
    @GetMapping("/access")
    public Result<Map<String, Object>> portalAccess(
            @RequestParam String token,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) Long entityId,
            HttpServletRequest request) {

        // 验证令牌
        ClientPortalToken portalToken = portalService.validateToken(token);
        if (portalToken == null) {
            return Result.error("访问被拒绝：令牌无效");
        }

        // 记录访问日志
        String ipAddress = request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");
        portalService.logAccess(
            portalToken.getId(),
            portalToken.getClientId(),
            "view",
            entityType,
            entityId,
            ipAddress,
            userAgent
        );

        // 返回可访问的数据
        Map<String, Object> data = new HashMap<>();
        data.put("clientId", portalToken.getClientId());
        data.put("permissions", portalToken.getPermissions());

        if ("projects".equals(entityType)) {
            data.put("data", portalService.getAccessibleProjects(portalToken.getClientId(), null));
        } else if ("documents".equals(entityType)) {
            data.put("data", portalService.getAccessibleDocuments(portalToken.getClientId(), null));
        } else if (entityType != null && entityId != null && "project_progress".equals(entityType)) {
            data.put("data", portalService.getProjectProgress(portalToken.getClientId(), entityId, null));
        } else {
            // 返回默认数据
            data.put("projects", portalService.getAccessibleProjects(portalToken.getClientId(), null));
            data.put("documents", portalService.getAccessibleDocuments(portalToken.getClientId(), null));
        }

        return Result.success(data);
    }

    private Long getCurrentUserId(CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalStateException("无法获取用户ID");
        }
        return userDetails.getUserId();
    }
}
