package com.projectpilot.service;

import com.projectpilot.entity.ClientPortalToken;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface ClientPortalService extends IService<ClientPortalToken> {

    /**
     * 生成客户门户访问令牌
     */
    ClientPortalToken generateToken(Long clientId, Map<String, Object> permissions, Long currentUserId);

    /**
     * 验证令牌
     */
    ClientPortalToken validateToken(String token);

    /**
     * 撤销令牌
     */
    boolean revokeToken(String token, Long currentUserId);

    /**
     * 获取客户的所有令牌
     */
    List<ClientPortalToken> getClientTokens(Long clientId, Long currentUserId);

    /**
     * 记录访问日志
     */
    void logAccess(Long tokenId, Long clientId, String action, String entityType, Long entityId, String ipAddress, String userAgent);

    /**
     * 获取客户可访问的项目
     */
    List<Map<String, Object>> getAccessibleProjects(Long clientId, Long currentUserId);

    /**
     * 获取客户可访问的文档
     */
    List<Map<String, Object>> getAccessibleDocuments(Long clientId, Long currentUserId);

    /**
     * 获取客户项目进度
     */
    Map<String, Object> getProjectProgress(Long clientId, Long projectId, Long currentUserId);

    /**
     * 获取访问统计
     */
    Map<String, Object> getAccessStats(Long clientId, int days, Long currentUserId);

    /**
     * 更新令牌权限
     */
    boolean updateTokenPermissions(Long tokenId, Map<String, Object> permissions, Long currentUserId);

    /**
     * 延长令牌有效期
     */
    boolean extendTokenExpiry(Long tokenId, int days, Long currentUserId);
}
