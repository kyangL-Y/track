package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.KbSpaceMember;
import com.projectpilot.mapper.KbSpaceMemberMapper;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.service.SpaceMemberService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 空间成员管理服务实现
 * 从 MM-Wiki 集成的成员权限管理功能
 */
@Slf4j
@Service
public class SpaceMemberServiceImpl implements SpaceMemberService {

    @Autowired
    private KbSpaceMemberMapper memberMapper;

    @Autowired
    private KnowledgeService knowledgeService;

    @Override
    public List<KbSpaceMember> getSpaceMembers(Long spaceId, Long operatorUserId) {
        knowledgeService.assertCanManageSpace(spaceId, operatorUserId);
        LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
               .orderByDesc(KbSpaceMember::getCreatedAt);
        return memberMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbSpaceMember addSpaceMember(Long spaceId, Long userId, String privilege, Long operatorUserId) {
        knowledgeService.assertCanManageSpace(spaceId, operatorUserId);
        // 检查是否已存在
        LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
               .eq(KbSpaceMember::getUserId, userId);
        KbSpaceMember existing = memberMapper.selectOne(wrapper);

        if (existing != null) {
            throw new RuntimeException("用户已是空间成员");
        }

        // 创建新成员
        KbSpaceMember member = new KbSpaceMember();
        member.setSpaceId(spaceId);
        member.setUserId(userId);
        member.setPrivilege(privilege != null ? privilege : "viewer");

        memberMapper.insert(member);

        log.info("添加空间成员: spaceId={}, userId={}, privilege={}",
                spaceId, userId, member.getPrivilege());
        return member;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbSpaceMember updateMemberPrivilege(Long memberId, String privilege, Long operatorUserId) {
        KbSpaceMember member = memberMapper.selectById(memberId);
        if (member == null) {
            throw new RuntimeException("成员不存在");
        }
        knowledgeService.assertCanManageSpace(member.getSpaceId(), operatorUserId);

        member.setPrivilege(privilege);
        memberMapper.updateById(member);

        log.info("更新成员权限: memberId={}, privilege={}", memberId, privilege);
        return member;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean removeSpaceMember(Long memberId, Long operatorUserId) {
        KbSpaceMember member = memberMapper.selectById(memberId);
        if (member == null) {
            return false;
        }
        knowledgeService.assertCanManageSpace(member.getSpaceId(), operatorUserId);
        int result = memberMapper.deleteById(memberId);

        log.info("移除空间成员: memberId={}, result={}", memberId, result);
        return result > 0;
    }

    @Override
    public boolean isMember(Long spaceId, Long userId) {
        LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
               .eq(KbSpaceMember::getUserId, userId);
        return memberMapper.selectCount(wrapper) > 0;
    }

    @Override
    public String getUserPrivilege(Long spaceId, Long userId) {
        LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
               .eq(KbSpaceMember::getUserId, userId);
        KbSpaceMember member = memberMapper.selectOne(wrapper);

        return member != null ? member.getPrivilege() : null;
    }
}
