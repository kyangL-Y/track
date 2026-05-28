package com.projectpilot.service;

import com.projectpilot.entity.KbSpaceMember;

import java.util.List;

/**
 * 空间成员管理服务接口
 * 从 MM-Wiki 集成的成员权限管理功能
 */
public interface SpaceMemberService {

    /**
     * 获取空间成员列表
     */
    List<KbSpaceMember> getSpaceMembers(Long spaceId, Long operatorUserId);

    /**
     * 添加空间成员
     */
    KbSpaceMember addSpaceMember(Long spaceId, Long userId, String privilege, Long operatorUserId);

    /**
     * 更新成员权限
     */
    KbSpaceMember updateMemberPrivilege(Long memberId, String privilege, Long operatorUserId);

    /**
     * 移除空间成员
     */
    boolean removeSpaceMember(Long memberId, Long operatorUserId);

    /**
     * 检查用户是否是空间成员
     */
    boolean isMember(Long spaceId, Long userId);

    /**
     * 获取用户在空间中的权限
     */
    String getUserPrivilege(Long spaceId, Long userId);
}
