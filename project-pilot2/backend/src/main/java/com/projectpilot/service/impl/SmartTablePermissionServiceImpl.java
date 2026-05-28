package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableMember;
import com.projectpilot.entity.SmartTableView;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.SmartTableMapper;
import com.projectpilot.mapper.SmartTableMemberMapper;
import com.projectpilot.mapper.SmartTableViewMapper;
import com.projectpilot.service.SmartTablePermissionService;
import com.projectpilot.vo.SmartTableInviteCandidateVO;
import com.projectpilot.vo.SmartTableMemberVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SmartTablePermissionServiceImpl implements SmartTablePermissionService {

    private static final String ROLE_OWNER = "owner";
    private static final String ROLE_VIEWER = "viewer";

    private final SmartTableMapper tableMapper;
    private final SmartTableMemberMapper memberMapper;
    private final SmartTableViewMapper viewMapper;

    @Override
    public List<SmartTable> getVisibleTables(Long userId) {
        Map<Long, SmartTable> visibleTables = new LinkedHashMap<>();
        for (SmartTable table : tableMapper.selectByCreator(userId)) {
            attachPermissionInfo(table, userId);
            visibleTables.put(table.getId(), table);
        }
        for (SmartTable table : memberMapper.selectInvitedTables(userId)) {
            attachPermissionInfo(table, userId);
            visibleTables.putIfAbsent(table.getId(), table);
        }
        return new ArrayList<>(visibleTables.values());
    }

    @Override
    public void attachPermissionInfo(SmartTable table, Long userId) {
        if (table == null) {
            return;
        }
        String role = getPermissionRole(table.getId(), userId);
        table.setPermissionRole(role);
        table.setCanManage(ROLE_OWNER.equals(role));
    }

    @Override
    public String getPermissionRole(Long tableId, Long userId) {
        SmartTable table = requireTable(tableId);
        if (Objects.equals(table.getCreatedBy(), userId)) {
            return ROLE_OWNER;
        }
        SmartTableMember member = memberMapper.selectByTableIdAndUserId(tableId, userId);
        if (member != null) {
            return ROLE_VIEWER;
        }
        return null;
    }

    @Override
    public boolean canManageTable(Long tableId, Long userId) {
        SmartTable table = requireTable(tableId);
        return Objects.equals(table.getCreatedBy(), userId);
    }

    @Override
    public boolean canViewTable(Long tableId, Long userId) {
        return getPermissionRole(tableId, userId) != null;
    }

    @Override
    public void assertCanViewTable(Long tableId, Long userId) {
        if (!canViewTable(tableId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    @Override
    public void assertCanManageTable(Long tableId, Long userId) {
        if (!canManageTable(tableId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    @Override
    public Long getTableIdByViewId(Long viewId) {
        SmartTableView view = viewMapper.selectById(viewId);
        if (view == null || (view.getDeleted() != null && view.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return view.getTableId();
    }

    @Override
    public void assertCanViewView(Long viewId, Long userId) {
        assertCanViewTable(getTableIdByViewId(viewId), userId);
    }

    @Override
    public void assertCanManageView(Long viewId, Long userId) {
        assertCanManageTable(getTableIdByViewId(viewId), userId);
    }

    @Override
    public List<SmartTableMemberVO> getMembers(Long tableId, Long userId) {
        assertCanManageTable(tableId, userId);
        return memberMapper.selectMemberVOsByTableId(tableId);
    }

    @Override
    @Transactional
    public SmartTableMember inviteViewer(Long tableId, Long targetUserId, Long inviterId) {
        assertCanManageTable(tableId, inviterId);
        if (Objects.equals(targetUserId, inviterId)) {
            throw new BusinessException("创建人已天然拥有全部权限，无需邀请自己");
        }

        SmartTableMember existing = memberMapper.selectByTableIdAndUserId(tableId, targetUserId);
        if (existing != null) {
            throw new BusinessException("该用户已在查看成员列表中");
        }

        SmartTableMember member = new SmartTableMember();
        member.setTableId(tableId);
        member.setUserId(targetUserId);
        member.setPermission("view");
        member.setInvitedBy(inviterId);
        memberMapper.insert(member);
        return member;
    }

    @Override
    @Transactional
    public void removeMember(Long tableId, Long targetUserId, Long operatorId) {
        assertCanManageTable(tableId, operatorId);

        SmartTableMember existing = memberMapper.selectByTableIdAndUserId(tableId, targetUserId);
        if (existing == null) {
            throw new BusinessException("成员不存在");
        }
        memberMapper.deleteById(existing.getId());
    }

    @Override
    public List<SmartTableInviteCandidateVO> searchInviteCandidates(Long tableId, String keyword, Long operatorId) {
        assertCanManageTable(tableId, operatorId);
        return memberMapper.searchInviteCandidates(tableId, normalizeKeyword(keyword), operatorId);
    }

    private SmartTable requireTable(Long tableId) {
        SmartTable table = tableMapper.selectById(tableId);
        if (table == null || (table.getDeleted() != null && table.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return table;
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }
}
