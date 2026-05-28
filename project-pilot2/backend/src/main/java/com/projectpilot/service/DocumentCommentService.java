package com.projectpilot.service;

import com.projectpilot.entity.KbDocumentComment;

import java.util.List;

/**
 * 文档评论服务接口
 * 支持行内评论、回复、@提及等协作功能
 */
public interface DocumentCommentService {

    /**
     * 添加评论
     */
    KbDocumentComment addComment(Long documentId, Long userId, String content,
                                  String quoteText, String position, List<Long> mentions);

    /**
     * 回复评论
     */
    KbDocumentComment replyComment(Long parentId, Long userId, String content, List<Long> mentions);

    /**
     * 删除评论
     */
    boolean deleteComment(Long commentId, Long userId);

    /**
     * 解决评论（标记为已解决）
     */
    boolean resolveComment(Long commentId, Long userId);

    /**
     * 重新打开评论
     */
    boolean reopenComment(Long commentId, Long userId);

    /**
     * 获取文档的所有评论（包括回复）
     */
    List<KbDocumentComment> getDocumentComments(Long documentId);

    /**
     * 获取用户@提及的评论
     */
    List<KbDocumentComment> getUserMentions(Long userId);
}
