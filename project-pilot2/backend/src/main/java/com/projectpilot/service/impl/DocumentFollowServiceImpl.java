package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.KbDocumentFollow;
import com.projectpilot.mapper.KbDocumentFollowMapper;
import com.projectpilot.mapper.KbDocumentMapper;
import com.projectpilot.service.DocumentFollowService;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.vo.DocumentVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 文档关注服务实现
 * 从 MM-Wiki 集成的文档关注功能
 */
@Slf4j
@Service
public class DocumentFollowServiceImpl implements DocumentFollowService {

    @Autowired
    private KbDocumentFollowMapper followMapper;

    @Autowired
    private KbDocumentMapper documentMapper;

    @Autowired
    private KnowledgeService knowledgeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocumentFollow followDocument(Long documentId, Long userId) {
        knowledgeService.requireAccessibleDocument(documentId, userId);
        // 检查是否已关注
        LambdaQueryWrapper<KbDocumentFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFollow::getDocumentId, documentId)
               .eq(KbDocumentFollow::getUserId, userId);
        KbDocumentFollow existing = followMapper.selectOne(wrapper);

        if (existing != null) {
            return existing; // 已关注
        }

        // 创建关注记录
        KbDocumentFollow follow = new KbDocumentFollow();
        follow.setDocumentId(documentId);
        follow.setUserId(userId);
        followMapper.insert(follow);

        log.info("关注文档: documentId={}, userId={}", documentId, userId);
        return follow;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean unfollowDocument(Long documentId, Long userId) {
        knowledgeService.requireAccessibleDocument(documentId, userId);
        LambdaQueryWrapper<KbDocumentFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFollow::getDocumentId, documentId)
               .eq(KbDocumentFollow::getUserId, userId);
        int result = followMapper.delete(wrapper);

        log.info("取消关注文档: documentId={}, userId={}, result={}", documentId, userId, result);
        return result > 0;
    }

    @Override
    public boolean isFollowing(Long documentId, Long userId) {
        knowledgeService.requireAccessibleDocument(documentId, userId);
        LambdaQueryWrapper<KbDocumentFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFollow::getDocumentId, documentId)
               .eq(KbDocumentFollow::getUserId, userId);
        return followMapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<DocumentVO> getUserFollowedDocuments(Long userId) {
        // 查询用户关注的文档ID
        LambdaQueryWrapper<KbDocumentFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFollow::getUserId, userId)
               .orderByDesc(KbDocumentFollow::getCreatedAt);
        List<KbDocumentFollow> follows = followMapper.selectList(wrapper);

        if (follows.isEmpty()) {
            return List.of();
        }

        // 查询文档详情
        List<Long> documentIds = follows.stream()
            .map(KbDocumentFollow::getDocumentId)
            .collect(Collectors.toList());

        List<KbDocument> documents = documentMapper.selectBatchIds(documentIds);
        return documents.stream()
            .filter(document -> {
                try {
                    knowledgeService.requireAccessibleDocument(document.getId(), userId);
                    return true;
                } catch (RuntimeException ex) {
                    return false;
                }
            })
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }

    @Override
    public List<KbDocumentFollow> getDocumentFollowers(Long documentId) {
        LambdaQueryWrapper<KbDocumentFollow> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFollow::getDocumentId, documentId)
               .orderByDesc(KbDocumentFollow::getCreatedAt);
        return followMapper.selectList(wrapper);
    }

    private DocumentVO convertDocumentToVO(KbDocument document) {
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(document, vo);
        return vo;
    }
}
