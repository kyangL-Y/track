package com.projectpilot.service;

import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;

import java.util.List;
import java.util.Map;

/**
 * BaseHub 权限服务。
 */
public interface BaseHubPermissionService {

    List<BaseHubBase> getVisibleBases(Long userId);

    void attachPermissionInfo(BaseHubBase base, Long userId);

    String getAccessRole(Long baseId, Long userId);

    boolean canViewBase(Long baseId, Long userId);

    boolean canEditBase(Long baseId, Long userId);

    boolean canManageMembers(Long baseId, Long userId);

    void assertCanViewBase(Long baseId, Long userId);

    void assertCanEditBase(Long baseId, Long userId);

    void assertCanManageMembers(Long baseId, Long userId);

    Map<String, Object> buildPermissionSummary(Long baseId, Long userId);

    List<BaseHubMemberVO> getMembers(Long baseId, Long userId);

    BaseHubMember addMember(Long baseId, Long targetUserId, String role, Long operatorId);

    BaseHubMember updateMemberRole(Long baseId, Long memberId, String role, Long operatorId);

    void removeMember(Long baseId, Long memberId, Long operatorId);

    List<BaseHubInviteCandidateVO> searchInviteCandidates(Long baseId, String keyword, Long operatorId);
}
