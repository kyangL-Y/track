package com.projectpilot.service;

import com.projectpilot.entity.KbDocumentFollow;
import com.projectpilot.vo.DocumentVO;

import java.util.List;

/**
 * 文档关注服务接口
 * 从 MM-Wiki 集成的文档关注功能
 */
public interface DocumentFollowService {

    /**
     * 关注文档
     */
    KbDocumentFollow followDocument(Long documentId, Long userId);

    /**
     * 取消关注文档
     */
    boolean unfollowDocument(Long documentId, Long userId);

    /**
     * 检查用户是否关注了文档
     */
    boolean isFollowing(Long documentId, Long userId);

    /**
     * 获取用户关注的文档列表
     */
    List<DocumentVO> getUserFollowedDocuments(Long userId);

    /**
     * 获取文档的关注者列表
     */
    List<KbDocumentFollow> getDocumentFollowers(Long documentId);
}
