package com.projectpilot.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.KbDocumentComment;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.KbDocumentCommentMapper;
import com.projectpilot.service.DocumentCommentService;
import com.projectpilot.service.KnowledgeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 文档评论服务实现
 * 支持行内评论、回复、@提及等协作功能
 */
@Slf4j
@Service
public class DocumentCommentServiceImpl implements DocumentCommentService {

    @Autowired
    private KbDocumentCommentMapper commentMapper;

    @Autowired
    private KnowledgeService knowledgeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocumentComment addComment(Long documentId, Long userId, String content,
                                         String quoteText, String position, List<Long> mentions) {
        knowledgeService.requireAccessibleDocument(documentId, userId);
        KbDocumentComment comment = new KbDocumentComment();
        comment.setDocumentId(documentId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setQuoteText(quoteText);
        comment.setPosition(position);
        comment.setStatus("open");

        if (mentions != null && !mentions.isEmpty()) {
            comment.setMentions(JSON.toJSONString(mentions));
        }

        commentMapper.insert(comment);

        log.info("添加文档评论: documentId={}, userId={}, commentId={}",
                documentId, userId, comment.getId());
        return comment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocumentComment replyComment(Long parentId, Long userId, String content, List<Long> mentions) {
        // 获取父评论
        KbDocumentComment parent = commentMapper.selectById(parentId);
        if (parent == null) {
            throw new RuntimeException("父评论不存在");
        }
        knowledgeService.requireAccessibleDocument(parent.getDocumentId(), userId);

        KbDocumentComment reply = new KbDocumentComment();
        reply.setDocumentId(parent.getDocumentId());
        reply.setParentId(parentId);
        reply.setUserId(userId);
        reply.setContent(content);
        reply.setStatus("open");

        if (mentions != null && !mentions.isEmpty()) {
            reply.setMentions(JSON.toJSONString(mentions));
        }

        commentMapper.insert(reply);

        log.info("回复评论: parentId={}, userId={}, replyId={}", parentId, userId, reply.getId());
        return reply;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteComment(Long commentId, Long userId) {
        KbDocumentComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return false;
        }
        knowledgeService.requireAccessibleDocument(comment.getDocumentId(), userId);

        // 只允许评论作者删除
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }

        int result = commentMapper.deleteById(commentId);

        log.info("删除评论: commentId={}, userId={}, result={}", commentId, userId, result);
        return result > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resolveComment(Long commentId, Long userId) {
        KbDocumentComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return false;
        }
        knowledgeService.assertCanEditDocument(comment.getDocumentId(), userId);

        comment.setStatus("resolved");
        commentMapper.updateById(comment);

        log.info("解决评论: commentId={}", commentId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean reopenComment(Long commentId, Long userId) {
        KbDocumentComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return false;
        }
        knowledgeService.assertCanEditDocument(comment.getDocumentId(), userId);

        comment.setStatus("open");
        commentMapper.updateById(comment);

        log.info("重新打开评论: commentId={}", commentId);
        return true;
    }

    @Override
    public List<KbDocumentComment> getDocumentComments(Long documentId) {
        LambdaQueryWrapper<KbDocumentComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentComment::getDocumentId, documentId)
               .orderByAsc(KbDocumentComment::getCreatedAt);
        return commentMapper.selectList(wrapper);
    }

    @Override
    public List<KbDocumentComment> getUserMentions(Long userId) {
        LambdaQueryWrapper<KbDocumentComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(KbDocumentComment::getMentions, userId.toString())
               .orderByDesc(KbDocumentComment::getCreatedAt);
        return commentMapper.selectList(wrapper).stream()
                .filter(comment -> {
                    try {
                        knowledgeService.requireAccessibleDocument(comment.getDocumentId(), userId);
                        return true;
                    } catch (RuntimeException ex) {
                        return false;
                    }
                })
                .toList();
    }
}
