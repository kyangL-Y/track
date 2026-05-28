package com.projectpilot.service;

import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableMember;
import com.projectpilot.vo.SmartTableInviteCandidateVO;
import com.projectpilot.vo.SmartTableMemberVO;

import java.util.List;

public interface SmartTablePermissionService {

    List<SmartTable> getVisibleTables(Long userId);

    void attachPermissionInfo(SmartTable table, Long userId);

    String getPermissionRole(Long tableId, Long userId);

    boolean canManageTable(Long tableId, Long userId);

    boolean canViewTable(Long tableId, Long userId);

    void assertCanViewTable(Long tableId, Long userId);

    void assertCanManageTable(Long tableId, Long userId);

    Long getTableIdByViewId(Long viewId);

    void assertCanViewView(Long viewId, Long userId);

    void assertCanManageView(Long viewId, Long userId);

    List<SmartTableMemberVO> getMembers(Long tableId, Long userId);

    SmartTableMember inviteViewer(Long tableId, Long targetUserId, Long inviterId);

    void removeMember(Long tableId, Long targetUserId, Long operatorId);

    List<SmartTableInviteCandidateVO> searchInviteCandidates(Long tableId, String keyword, Long operatorId);
}
