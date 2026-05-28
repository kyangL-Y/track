package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.entity.User;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.BaseHubBaseMapper;
import com.projectpilot.mapper.BaseHubMemberMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.BaseHubPermissionService;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * BaseHub 权限服务实现。
 */
@Service
@RequiredArgsConstructor
public class BaseHubPermissionServiceImpl implements BaseHubPermissionService {

    private static final String ROLE_OWNER = "owner";
    private static final String ROLE_EDITOR = "editor";
    private static final String ROLE_VIEWER = "viewer";

    private final BaseHubBaseMapper baseMapper;
    private final BaseHubMemberMapper memberMapper;
    private final UserMapper userMapper;

    @Override
    public List<BaseHubBase> getVisibleBases(Long userId) {
        Map<Long, BaseHubBase> visibleBases = new LinkedHashMap<>();
        for (BaseHubBase base : baseMapper.selectList(new LambdaQueryWrapper<BaseHubBase>()
                .eq(BaseHubBase::getOwnerId, userId)
                .orderByDesc(BaseHubBase::getUpdatedAt))) {
            attachPermissionInfo(base, userId);
            visibleBases.put(base.getId(), base);
        }
        for (BaseHubBase base : memberMapper.selectJoinedBases(userId)) {
            attachPermissionInfo(base, userId);
            visibleBases.putIfAbsent(base.getId(), base);
        }
        return new ArrayList<>(visibleBases.values());
    }

    @Override
    public void attachPermissionInfo(BaseHubBase base, Long userId) {
        if (base == null) {
            return;
        }
        String role = getAccessRole(base.getId(), userId);
        base.setCurrentRole(role);
        base.setCanEdit(canEditBase(base.getId(), userId) ? 1 : 0);
        base.setCanManageMembers(canManageMembers(base.getId(), userId) ? 1 : 0);
    }

    @Override
    public String getAccessRole(Long baseId, Long userId) {
        BaseHubBase base = requireBase(baseId);
        if (Objects.equals(base.getOwnerId(), userId)) {
            return ROLE_OWNER;
        }
        BaseHubMember member = memberMapper.selectByBaseIdAndUserId(baseId, userId);
        return member != null ? normalizeMemberRole(member.getRole()) : null;
    }

    @Override
    public boolean canViewBase(Long baseId, Long userId) {
        return getAccessRole(baseId, userId) != null;
    }

    @Override
    public boolean canEditBase(Long baseId, Long userId) {
        String role = getAccessRole(baseId, userId);
        return ROLE_OWNER.equals(role) || ROLE_EDITOR.equals(role);
    }

    @Override
    public boolean canManageMembers(Long baseId, Long userId) {
        return ROLE_OWNER.equals(getAccessRole(baseId, userId));
    }

    @Override
    public void assertCanViewBase(Long baseId, Long userId) {
        if (!canViewBase(baseId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    @Override
    public void assertCanEditBase(Long baseId, Long userId) {
        if (!canEditBase(baseId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    @Override
    public void assertCanManageMembers(Long baseId, Long userId) {
        if (!canManageMembers(baseId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    @Override
    public Map<String, Object> buildPermissionSummary(Long baseId, Long userId) {
        String role = getAccessRole(baseId, userId);
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("role", role);
        summary.put("canView", role != null);
        summary.put("canEdit", canEditBase(baseId, userId));
        summary.put("canManageMembers", canManageMembers(baseId, userId));
        return summary;
    }

    @Override
    public List<BaseHubMemberVO> getMembers(Long baseId, Long userId) {
        assertCanViewBase(baseId, userId);

        BaseHubBase base = requireBase(baseId);
        User owner = userMapper.selectById(base.getOwnerId());
        List<BaseHubMemberVO> members = new ArrayList<>();
        if (owner != null && owner.getDeleted() != null && owner.getDeleted() == 0 || owner != null && owner.getDeleted() == null) {
            BaseHubMemberVO ownerVo = new BaseHubMemberVO();
            ownerVo.setId(0L);
            ownerVo.setBaseId(baseId);
            ownerVo.setUserId(owner.getId());
            ownerVo.setUsername(owner.getUsername());
            ownerVo.setNickname(owner.getNickname());
            ownerVo.setEmail(owner.getEmail());
            ownerVo.setAvatar(owner.getAvatar());
            ownerVo.setRole(ROLE_OWNER);
            ownerVo.setIsOwner(1);
            ownerVo.setInvitedBy(base.getOwnerId());
            ownerVo.setCreatedAt(base.getCreatedAt());
            members.add(ownerVo);
        }
        members.addAll(memberMapper.selectMemberVOsByBaseId(baseId));
        return members;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubMember addMember(Long baseId, Long targetUserId, String role, Long operatorId) {
        assertCanManageMembers(baseId, operatorId);
        BaseHubBase base = requireBase(baseId);

        if (Objects.equals(base.getOwnerId(), targetUserId)) {
            throw new BusinessException("owner 已天然拥有全部权限，无需重复添加");
        }

        User targetUser = userMapper.selectById(targetUserId);
        if (targetUser == null || (targetUser.getDeleted() != null && targetUser.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        BaseHubMember existing = memberMapper.selectByBaseIdAndUserId(baseId, targetUserId);
        if (existing != null) {
            throw new BusinessException("该成员已存在");
        }

        BaseHubMember member = new BaseHubMember();
        member.setBaseId(baseId);
        member.setUserId(targetUserId);
        member.setRole(normalizeEditableRole(role));
        member.setInvitedBy(operatorId);
        memberMapper.insert(member);
        return member;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubMember updateMemberRole(Long baseId, Long memberId, String role, Long operatorId) {
        assertCanManageMembers(baseId, operatorId);

        BaseHubMember member = requireMember(memberId);
        if (!Objects.equals(member.getBaseId(), baseId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "成员与 Base 不匹配");
        }
        member.setRole(normalizeEditableRole(role));
        memberMapper.updateById(member);
        return memberMapper.selectById(memberId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long baseId, Long memberId, Long operatorId) {
        assertCanManageMembers(baseId, operatorId);

        BaseHubMember member = requireMember(memberId);
        if (!Objects.equals(member.getBaseId(), baseId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "成员与 Base 不匹配");
        }
        memberMapper.deleteById(memberId);
    }

    @Override
    public List<BaseHubInviteCandidateVO> searchInviteCandidates(Long baseId, String keyword, Long operatorId) {
        assertCanManageMembers(baseId, operatorId);
        return memberMapper.searchInviteCandidates(baseId, normalizeKeyword(keyword), operatorId);
    }

    private BaseHubBase requireBase(Long baseId) {
        BaseHubBase base = baseMapper.selectById(baseId);
        if (base == null || (base.getDeleted() != null && base.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return base;
    }

    private BaseHubMember requireMember(Long memberId) {
        BaseHubMember member = memberMapper.selectById(memberId);
        if (member == null || (member.getDeleted() != null && member.getDeleted() == 1)) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return member;
    }

    private String normalizeMemberRole(String role) {
        if (!StringUtils.hasText(role)) {
            return ROLE_VIEWER;
        }
        String normalized = role.trim().toLowerCase();
        return ROLE_EDITOR.equals(normalized) ? ROLE_EDITOR : ROLE_VIEWER;
    }

    private String normalizeEditableRole(String role) {
        if (!StringUtils.hasText(role)) {
            return ROLE_VIEWER;
        }
        String normalized = role.trim().toLowerCase();
        if (!ROLE_EDITOR.equals(normalized) && !ROLE_VIEWER.equals(normalized)) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "角色只支持 editor 或 viewer");
        }
        return normalized;
    }

    private String normalizeKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? keyword.trim() : null;
    }
}
