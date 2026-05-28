package com.projectpilot.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.DocumentDTO;
import com.projectpilot.dto.SpaceDTO;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.KbSpace;
import com.projectpilot.vo.DocumentTreeNode;
import com.projectpilot.vo.DocumentVO;
import com.projectpilot.vo.SpaceVO;

import java.util.List;

/**
 * 知识库服务接口
 * 借鉴 MM-Wiki 的 SpaceModel 和 DocumentModel
 */
public interface KnowledgeService {
    
    // ========== 空间管理 ==========
    
    /**
     * 获取空间列表
     * 对应 MM-Wiki 的 GetSpaces()
     */
    List<SpaceVO> getSpaceList(Long userId);
    
    /**
     * 根据访问级别获取空间
     * 对应 MM-Wiki 的 GetSpacesByVisitLevel()
     */
    List<SpaceVO> getSpacesByAccessLevel(String accessLevel, Long userId);
    
    /**
     * 创建空间
     * 对应 MM-Wiki 的 Insert()
     */
    KbSpace createSpace(SpaceDTO dto, Long currentUserId);

    /**
     * 获取空间详情并校验访问权限
     */
    KbSpace getSpaceById(Long id, Long userId);
    
    /**
     * 更新空间
     * 对应 MM-Wiki 的 Update()
     */
    KbSpace updateSpace(Long id, SpaceDTO dto, Long currentUserId);
    
    /**
     * 删除空间
     * 对应 MM-Wiki 的 Delete()
     */
    boolean deleteSpace(Long id, Long currentUserId);
    
    /**
     * 检查空间名称是否存在
     * 对应 MM-Wiki 的 HasSpaceName()
     */
    boolean isSpaceNameExists(String name);
    
    // ========== 文档管理 ==========
    
    /**
     * 获取文档树
     * 对应 MM-Wiki 的 GetDocumentsBySpaceIdAndParentId()
     */
    List<DocumentTreeNode> getDocumentTree(Long spaceId, Long userId);
    
    /**
     * 根据ID获取文档
     * 对应 MM-Wiki 的 GetDocumentByDocumentId()
     */
    DocumentVO getDocumentById(Long id, Long userId);
    
    /**
     * 创建文档
     * 对应 MM-Wiki 的 Insert()
     */
    KbDocument createDocument(DocumentDTO dto, Long currentUserId);
    
    /**
     * 更新文档
     * 对应 MM-Wiki 的 Update()
     */
    KbDocument updateDocument(Long id, DocumentDTO dto, Long currentUserId);
    
    /**
     * 删除文档
     * 对应 MM-Wiki 的 DeleteDBAndFile()
     */
    boolean deleteDocument(Long id, Long currentUserId);
    
    /**
     * 移动文档
     * 对应 MM-Wiki 的 MoveDBAndFile()
     */
    boolean moveDocument(Long documentId, Long newParentId, Integer newSortOrder, Long currentUserId);
    
    /**
     * 增加浏览次数
     * 对应 MM-Wiki 的浏览统计
     */
    void incrementViewCount(Long documentId);
    
    // ========== 文档搜索 ==========
    
    /**
     * 全文搜索文档
     * 对应 MM-Wiki 的文档搜索功能
     */
    List<DocumentVO> searchDocuments(String keyword, Integer limit, Long userId);
    
    /**
     * 根据标题搜索
     * 对应 MM-Wiki 的 GetDocumentsByLikeName()
     */
    List<DocumentVO> searchByTitle(String keyword, Integer limit, Long userId);
    
    // ========== 文档版本 ==========
    
    /**
     * 获取文档版本历史
     */
    List<Object> getDocumentVersions(Long documentId, Long userId);
    
    /**
     * 恢复到指定版本
     */
    boolean restoreVersion(Long documentId, Integer version, Long currentUserId);
    
    // ========== 文档关联 ==========
    
    /**
     * 关联文档到项目
     */
    boolean linkDocumentToProject(Long documentId, Long projectId, String relationType, Long currentUserId);
    
    /**
     * 获取项目关联的文档
     */
    List<DocumentVO> getProjectDocuments(Long projectId, Long userId);
    
    /**
     * 推荐相关文档 (商业化差异功能)
     * 基于项目信息智能推荐相关文档
     */
    List<DocumentVO> recommendDocuments(Long projectId, Long userId);
    
    // ========== 文档收藏 ==========
    
    /**
     * 收藏文档
     */
    boolean favoriteDocument(Long documentId, Long userId);
    
    /**
     * 取消收藏
     */
    boolean unfavoriteDocument(Long documentId, Long userId);
    
    /**
     * 获取用户收藏的文档
     */
    List<DocumentVO> getUserFavorites(Long userId);

    /**
     * 获取可访问文档实体
     */
    KbDocument requireAccessibleDocument(Long documentId, Long userId);

    /**
     * 获取可访问空间实体
     */
    KbSpace requireAccessibleSpace(Long spaceId, Long userId);

    /**
     * 校验空间管理权限
     */
    void assertCanManageSpace(Long spaceId, Long userId);

    /**
     * 校验文档编辑权限
     */
    void assertCanEditDocument(Long documentId, Long userId);

    // ========== 操作日志 ==========

    List<Object> getDocumentLogs(Long documentId, Long userId);

    List<Object> getSpaceLogs(Long spaceId, Long userId);
}
