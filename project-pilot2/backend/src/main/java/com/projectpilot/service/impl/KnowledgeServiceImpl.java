package com.projectpilot.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.DocumentDTO;
import com.projectpilot.dto.SpaceDTO;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.KbDocumentFavorite;
import com.projectpilot.entity.KbDocumentLog;
import com.projectpilot.entity.KbDocumentProject;
import com.projectpilot.entity.KbDocumentVersion;
import com.projectpilot.entity.KbSpace;
import com.projectpilot.entity.KbSpaceMember;
import com.projectpilot.entity.Project;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.KbDocumentFavoriteMapper;
import com.projectpilot.mapper.KbDocumentFollowMapper;
import com.projectpilot.mapper.KbDocumentLogMapper;
import com.projectpilot.mapper.KbDocumentMapper;
import com.projectpilot.mapper.KbDocumentProjectMapper;
import com.projectpilot.mapper.KbDocumentVersionMapper;
import com.projectpilot.mapper.KbSpaceMapper;
import com.projectpilot.mapper.KbSpaceMemberMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.service.ai.QwenService;
import com.projectpilot.vo.DocumentTreeNode;
import com.projectpilot.vo.DocumentVO;
import com.projectpilot.vo.SpaceVO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.springframework.dao.DataAccessException;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 知识库服务实现类
 * 借鉴 MM-Wiki 的 SpaceModel 和 DocumentModel 实现
 */
@Slf4j
@Service
public class KnowledgeServiceImpl implements KnowledgeService {
    
    @Autowired
    private KbSpaceMapper spaceMapper;

    @Autowired
    private KbDocumentMapper documentMapper;

    @Autowired
    private KbDocumentVersionMapper versionMapper;

    @Autowired
    private KbDocumentProjectMapper documentProjectMapper;

    @Autowired
    private KbDocumentFavoriteMapper favoriteMapper;

    @Autowired
    private KbDocumentLogMapper logMapper;

    @Autowired
    private KbDocumentFollowMapper followMapper;

    @Autowired
    private KbSpaceMemberMapper spaceMemberMapper;

    @Autowired
    private QwenService qwenService;

    @Autowired
    private ProjectMapper projectMapper;

    @Autowired
    private AdminAccessService adminAccessService;
    
    // Markdown 解析器
    private final Parser markdownParser = Parser.builder().build();
    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder().build();
    
    // ========== 空间管理 ==========
    
    @Override
    public List<SpaceVO> getSpaceList(Long userId) {
        List<KbSpace> spaces = spaceMapper.selectWithDocumentCount();
        return spaces.stream()
            .filter(space -> canViewSpace(space, userId))
            .map(this::convertSpaceToVO)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<SpaceVO> getSpacesByAccessLevel(String accessLevel, Long userId) {
        List<KbSpace> spaces = spaceMapper.selectByAccessLevel(accessLevel);
        return spaces.stream()
            .filter(space -> canViewSpace(space, userId))
            .map(this::convertSpaceToVO)
            .collect(Collectors.toList());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbSpace createSpace(SpaceDTO dto, Long currentUserId) {
        requireUser(currentUserId);
        // 检查名称是否存在
        if (isSpaceNameExists(dto.getName())) {
            throw new RuntimeException("空间名称已存在");
        }
        
        KbSpace space = new KbSpace();
        BeanUtils.copyProperties(dto, space);
        
        // 处理 JSON 字段
        if (dto.getTags() != null && !dto.getTags().isEmpty()) {
            space.setTags(JSON.toJSONString(dto.getTags()));
        }
        
        // 设置默认值
        if (StringUtils.isBlank(space.getAccessLevel())) {
            space.setAccessLevel("team");
        }
        if (space.getAllowShare() == null) {
            space.setAllowShare(true);
        }
        if (space.getAllowDownload() == null) {
            space.setAllowDownload(true);
        }
        space.setCreatorId(currentUserId);
        
        spaceMapper.insert(space);
        
        // 创建默认根文档
        createDefaultRootDocument(space);
        
        log.info("创建空间成功: id={}, name={}", space.getId(), space.getName());
        return space;
    }

    @Override
    public KbSpace getSpaceById(Long id, Long userId) {
        return requireAccessibleSpace(id, userId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbSpace updateSpace(Long id, SpaceDTO dto, Long currentUserId) {
        KbSpace space = requireAccessibleSpace(id, currentUserId);
        assertCanManageSpace(space, currentUserId);
        
        // 检查名称是否重复
        int count = spaceMapper.countByNameExcludeSelf(dto.getName(), id);
        if (count > 0) {
            throw new RuntimeException("空间名称已存在");
        }
        
        BeanUtils.copyProperties(dto, space);
        space.setId(id);
        space.setCreatorId(space.getCreatorId() != null ? space.getCreatorId() : currentUserId);
        
        // 处理 JSON 字段
        if (dto.getTags() != null) {
            space.setTags(JSON.toJSONString(dto.getTags()));
        }
        
        spaceMapper.updateById(space);
        
        log.info("更新空间成功: id={}, name={}", space.getId(), space.getName());
        return space;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSpace(Long id, Long currentUserId) {
        KbSpace space = requireAccessibleSpace(id, currentUserId);
        assertCanManageSpace(space, currentUserId);
        // 软删除空间
        int result = spaceMapper.deleteById(id);
        
        // 删除空间下的所有文档
        LambdaQueryWrapper<KbDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocument::getSpaceId, id);
        documentMapper.delete(wrapper);
        
        log.info("删除空间: id={}, result={}", id, result);
        return result > 0;
    }
    
    @Override
    public boolean isSpaceNameExists(String name) {
        int count = spaceMapper.countByName(name);
        return count > 0;
    }
    
    // ========== 文档管理 ==========
    
    @Override
    public List<DocumentTreeNode> getDocumentTree(Long spaceId, Long userId) {
        requireAccessibleSpace(spaceId, userId);
        // 获取所有文档
        List<KbDocument> documents = documentMapper.selectAllBySpace(spaceId);
        
        // 构建树形结构
        return buildDocumentTree(documents, 0L);
    }
    
    @Override
    public DocumentVO getDocumentById(Long id, Long userId) {
        KbDocument document = requireAccessibleDocument(id, userId);
        
        // 增加浏览次数
        incrementViewCount(id);
        
        return convertDocumentToVO(document);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocument createDocument(DocumentDTO dto, Long currentUserId) {
        requireUser(currentUserId);
        KbSpace space = requireAccessibleSpace(dto.getSpaceId(), currentUserId);
        assertCanEditSpace(space, currentUserId);
        if (dto.getParentId() != null && dto.getParentId() != 0L) {
            KbDocument parent = requireAccessibleDocument(dto.getParentId(), currentUserId);
            if (!Objects.equals(parent.getSpaceId(), dto.getSpaceId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST);
            }
        }
        // 获取最大排序号
        Integer maxSortOrder = documentMapper.selectMaxSortOrder(
            dto.getSpaceId(), 
            dto.getParentId()
        );
        
        KbDocument document = new KbDocument();
        BeanUtils.copyProperties(dto, document);
        document.setSortOrder(maxSortOrder + 1);
        document.setVersion(1);
        document.setViewCount(0);
        document.setCreatorId(currentUserId);
        document.setLastEditorId(currentUserId);
        
        // 生成 HTML 缓存
        if (StringUtils.isNotBlank(dto.getContent())) {
            String html = markdownToHtml(dto.getContent());
            document.setContentHtml(html);
        }
        
        // 构建文档路径
        String path = buildDocumentPath(dto.getParentId());
        document.setPath(path);
        
        documentMapper.insert(document);

        // 创建版本记录
        createDocumentVersion(document, dto.getChangeLog());

        // 记录操作日志
        logDocumentAction(document.getId(), document.getSpaceId(), document.getCreatorId(),
                         "create", "创建文档: " + document.getTitle());

        log.info("创建文档成功: id={}, title={}", document.getId(), document.getTitle());
        return document;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocument updateDocument(Long id, DocumentDTO dto, Long currentUserId) {
        KbDocument document = requireAccessibleDocument(id, currentUserId);
        assertCanEditDocument(id, currentUserId);
        
        // 保存旧版本
        Integer oldVersion = document.getVersion();
        Long creatorId = document.getCreatorId();
        Long spaceId = document.getSpaceId();
        Long originalParentId = document.getParentId();
        
        BeanUtils.copyProperties(dto, document);
        document.setId(id);
        document.setVersion(oldVersion + 1);
        document.setCreatorId(creatorId);
        document.setSpaceId(spaceId);
        document.setLastEditorId(currentUserId);
        if (dto.getParentId() == null) {
            document.setParentId(originalParentId);
        }
        
        // 生成 HTML 缓存
        if (StringUtils.isNotBlank(dto.getContent())) {
            String html = markdownToHtml(dto.getContent());
            document.setContentHtml(html);
        }
        
        documentMapper.updateById(document);

        // 创建版本记录
        createDocumentVersion(document, dto.getChangeLog());

        // 记录操作日志
        logDocumentAction(document.getId(), document.getSpaceId(), document.getCreatorId(),
                         "update", "更新文档: " + document.getTitle() + " (v" + document.getVersion() + ")");

        log.info("更新文档成功: id={}, title={}, version={}",
            document.getId(), document.getTitle(), document.getVersion());
        return document;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteDocument(Long id, Long currentUserId) {
        assertCanEditDocument(id, currentUserId);
        // 获取文档信息用于日志记录
        KbDocument document = requireAccessibleDocument(id, currentUserId);

        // 软删除文档
        int result = documentMapper.deleteById(id);

        // 删除子文档
        LambdaQueryWrapper<KbDocument> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocument::getParentId, id);
        documentMapper.delete(wrapper);

        // 记录操作日志
        if (result > 0) {
            logDocumentAction(id, document.getSpaceId(), document.getCreatorId(),
                             "delete", "删除文档: " + document.getTitle());
        }

        log.info("删除文档: id={}, result={}", id, result);
        return result > 0;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean moveDocument(Long documentId, Long newParentId, Integer newSortOrder, Long currentUserId) {
        assertCanEditDocument(documentId, currentUserId);
        KbDocument document = requireAccessibleDocument(documentId, currentUserId);
        if (newParentId != null && newParentId != 0L) {
            KbDocument newParent = requireAccessibleDocument(newParentId, currentUserId);
            if (!Objects.equals(newParent.getSpaceId(), document.getSpaceId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST);
            }
        }
        
        // 更新父文档ID和排序
        document.setParentId(newParentId);
        if (newSortOrder != null) {
            document.setSortOrder(newSortOrder);
        }
        document.setLastEditorId(currentUserId);
        
        // 重新构建路径
        String newPath = buildDocumentPath(newParentId);
        document.setPath(newPath);
        
        documentMapper.updateById(document);
        
        log.info("移动文档: id={}, newParentId={}", documentId, newParentId);
        return true;
    }
    
    @Override
    public void incrementViewCount(Long documentId) {
        documentMapper.incrementViewCount(documentId);
    }
    
    // ========== 文档搜索 ==========
    
    @Override
    public List<DocumentVO> searchDocuments(String keyword, Integer limit, Long userId) {
        if (limit == null) {
            limit = 20;
        }
        
        List<KbDocument> documents = documentMapper.fullTextSearch(keyword, Math.max(limit * 3, limit));
        return documents.stream()
            .filter(document -> canViewDocument(document, userId))
            .limit(limit)
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }
    
    @Override
    public List<DocumentVO> searchByTitle(String keyword, Integer limit, Long userId) {
        if (limit == null) {
            limit = 20;
        }
        
        List<KbDocument> documents = documentMapper.searchByTitle(keyword, Math.max(limit * 3, limit));
        return documents.stream()
            .filter(document -> canViewDocument(document, userId))
            .limit(limit)
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }
    
    // ========== 文档版本 ==========
    
    @Override
    public List<Object> getDocumentVersions(Long documentId, Long userId) {
        requireAccessibleDocument(documentId, userId);
        LambdaQueryWrapper<KbDocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentVersion::getDocumentId, documentId)
               .orderByDesc(KbDocumentVersion::getVersion);
        return new ArrayList<>(versionMapper.selectList(wrapper));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restoreVersion(Long documentId, Integer version, Long currentUserId) {
        assertCanEditDocument(documentId, currentUserId);
        // 查找指定版本
        LambdaQueryWrapper<KbDocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentVersion::getDocumentId, documentId)
               .eq(KbDocumentVersion::getVersion, version);
        KbDocumentVersion versionRecord = versionMapper.selectOne(wrapper);

        if (versionRecord == null) {
            throw new RuntimeException("版本不存在");
        }

        // 获取当前文档
        KbDocument document = requireAccessibleDocument(documentId, currentUserId);

        // 恢复内容
        document.setTitle(versionRecord.getTitle());
        document.setContent(versionRecord.getContent());
        document.setVersion(document.getVersion() + 1);
        document.setLastEditorId(currentUserId);

        // 生成 HTML 缓存
        if (StringUtils.isNotBlank(versionRecord.getContent())) {
            String html = markdownToHtml(versionRecord.getContent());
            document.setContentHtml(html);
        }

        documentMapper.updateById(document);

        // 创建新版本记录
        createDocumentVersion(document, "恢复到版本 " + version);

        // 记录操作日志
        logDocumentAction(documentId, document.getSpaceId(), document.getCreatorId(),
                         "restore", "恢复到版本 " + version);

        log.info("恢复文档版本: documentId={}, version={}", documentId, version);
        return true;
    }
    
    // ========== 文档关联 ==========
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean linkDocumentToProject(Long documentId, Long projectId, String relationType, Long currentUserId) {
        assertCanEditDocument(documentId, currentUserId);
        assertProjectAccessible(projectId, currentUserId);
        // 检查文档是否存在
        KbDocument document = requireAccessibleDocument(documentId, currentUserId);

        // 检查是否已关联
        LambdaQueryWrapper<KbDocumentProject> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentProject::getDocumentId, documentId)
               .eq(KbDocumentProject::getProjectId, projectId);
        KbDocumentProject existing = documentProjectMapper.selectOne(wrapper);

        if (existing != null) {
            // 更新关联类型
            existing.setRelationType(relationType);
            documentProjectMapper.updateById(existing);
        } else {
            // 创建新关联
            KbDocumentProject link = new KbDocumentProject();
            link.setDocumentId(documentId);
            link.setProjectId(projectId);
            link.setRelationType(relationType);
            link.setCreatedBy(currentUserId);
            documentProjectMapper.insert(link);
        }

        log.info("关联文档到项目: documentId={}, projectId={}, relationType={}",
                documentId, projectId, relationType);
        return true;
    }

    @Override
    public List<DocumentVO> getProjectDocuments(Long projectId, Long userId) {
        assertProjectAccessible(projectId, userId);
        // 查询项目关联的文档ID
        LambdaQueryWrapper<KbDocumentProject> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentProject::getProjectId, projectId);
        List<KbDocumentProject> links = documentProjectMapper.selectList(wrapper);

        if (links.isEmpty()) {
            return List.of();
        }

        // 查询文档详情
        List<Long> documentIds = links.stream()
            .map(KbDocumentProject::getDocumentId)
            .collect(Collectors.toList());

        List<KbDocument> documents = documentMapper.selectBatchIds(documentIds);
        return documents.stream()
            .filter(document -> canViewDocument(document, userId))
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }

    @Override
    public List<DocumentVO> recommendDocuments(Long projectId, Long userId) {
        assertProjectAccessible(projectId, userId);
        // 1. 查询项目信息
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            log.warn("推荐文档: 项目不存在 projectId={}", projectId);
            return List.of();
        }

        // 2. 构建搜索关键词
        StringBuilder keywords = new StringBuilder();
        if (StringUtils.isNotBlank(project.getName())) {
            keywords.append(project.getName()).append(" ");
        }
        if (StringUtils.isNotBlank(project.getType())) {
            keywords.append(project.getType()).append(" ");
        }
        if (StringUtils.isNotBlank(project.getDescription())) {
            // 取描述前100字作为关键词
            String desc = project.getDescription();
            keywords.append(desc.length() > 100 ? desc.substring(0, 100) : desc);
        }

        String searchKeyword = keywords.toString().trim();
        if (searchKeyword.isEmpty()) {
            return List.of();
        }

        // 3. 全文搜索候选文档
        List<KbDocument> candidates = documentMapper.fullTextSearch(searchKeyword, 20);

        // 4. 降级：如果全文搜索无结果，用标题模糊搜索
        if (candidates.isEmpty() && StringUtils.isNotBlank(project.getName())) {
            candidates = documentMapper.searchByTitle(project.getName(), 20);
        }

        if (candidates.isEmpty()) {
            return List.of();
        }
        candidates = candidates.stream()
            .filter(document -> canViewDocument(document, userId))
            .collect(Collectors.toList());
        if (candidates.isEmpty()) {
            return List.of();
        }

        // 5. 尝试用 AI 排序（可选，失败则保持原排序）
        try {
            if (candidates.size() > 1) {
                StringBuilder prompt = new StringBuilder();
                prompt.append("你是一个知识库推荐专家。项目信息：\n");
                prompt.append("名称: ").append(project.getName()).append("\n");
                prompt.append("类型: ").append(project.getType()).append("\n");
                prompt.append("描述: ").append(project.getDescription()).append("\n\n");
                prompt.append("以下是候选文档列表，请按相关性从高到低排序，返回文档ID的JSON数组：\n");
                for (KbDocument doc : candidates) {
                    prompt.append("ID:").append(doc.getId())
                          .append(" 标题:").append(doc.getTitle()).append("\n");
                }
                prompt.append("\n只返回ID数组，如 [3,1,5,2]");

                String response = qwenService.chat(prompt.toString());
                if (StringUtils.isNotBlank(response)) {
                    String jsonPart = response;
                    int s = response.indexOf("[");
                    int e = response.lastIndexOf("]");
                    if (s >= 0 && e > s) {
                        jsonPart = response.substring(s, e + 1);
                    }
                    List<Long> sortedIds = JSON.parseArray(jsonPart, Long.class);
                    if (sortedIds != null && !sortedIds.isEmpty()) {
                        Map<Long, KbDocument> docMap = candidates.stream()
                            .collect(Collectors.toMap(KbDocument::getId, d -> d, (a, b) -> a));
                        List<KbDocument> sorted = new ArrayList<>();
                        for (Long id : sortedIds) {
                            KbDocument doc = docMap.remove(id);
                            if (doc != null) sorted.add(doc);
                        }
                        sorted.addAll(docMap.values());
                        candidates = sorted;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("AI排序推荐文档失败，使用默认排序: {}", e.getMessage());
        }

        // 6. 返回 top 5
        return candidates.stream()
            .limit(5)
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }
    
    // ========== 文档收藏 ==========
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean favoriteDocument(Long documentId, Long userId) {
        requireAccessibleDocument(documentId, userId);
        // 检查是否已收藏
        LambdaQueryWrapper<KbDocumentFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFavorite::getDocumentId, documentId)
               .eq(KbDocumentFavorite::getUserId, userId);
        KbDocumentFavorite existing = favoriteMapper.selectOne(wrapper);

        if (existing != null) {
            return true; // 已收藏
        }

        // 创建收藏记录
        KbDocumentFavorite favorite = new KbDocumentFavorite();
        favorite.setDocumentId(documentId);
        favorite.setUserId(userId);
        favoriteMapper.insert(favorite);

        log.info("收藏文档: documentId={}, userId={}", documentId, userId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean unfavoriteDocument(Long documentId, Long userId) {
        requireAccessibleDocument(documentId, userId);
        LambdaQueryWrapper<KbDocumentFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFavorite::getDocumentId, documentId)
               .eq(KbDocumentFavorite::getUserId, userId);
        int result = favoriteMapper.delete(wrapper);

        log.info("取消收藏文档: documentId={}, userId={}, result={}", documentId, userId, result);
        return result > 0;
    }

    @Override
    public List<DocumentVO> getUserFavorites(Long userId) {
        // 查询用户收藏的文档ID
        LambdaQueryWrapper<KbDocumentFavorite> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentFavorite::getUserId, userId)
               .orderByDesc(KbDocumentFavorite::getCreatedAt);
        List<KbDocumentFavorite> favorites = favoriteMapper.selectList(wrapper);

        if (favorites.isEmpty()) {
            return List.of();
        }

        // 查询文档详情
        List<Long> documentIds = favorites.stream()
            .map(KbDocumentFavorite::getDocumentId)
            .collect(Collectors.toList());

        List<KbDocument> documents = documentMapper.selectBatchIds(documentIds);
        return documents.stream()
            .filter(document -> canViewDocument(document, userId))
            .map(this::convertDocumentToVO)
            .collect(Collectors.toList());
    }

    @Override
    public KbDocument requireAccessibleDocument(Long documentId, Long userId) {
        KbDocument document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new RuntimeException("文档不存在");
        }
        if (!canViewDocument(document, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return document;
    }

    @Override
    public KbSpace requireAccessibleSpace(Long spaceId, Long userId) {
        KbSpace space = spaceMapper.selectById(spaceId);
        if (space == null) {
            throw new RuntimeException("空间不存在");
        }
        if (!canViewSpace(space, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return space;
    }

    @Override
    public void assertCanManageSpace(Long spaceId, Long userId) {
        assertCanManageSpace(requireAccessibleSpace(spaceId, userId), userId);
    }

    @Override
    public void assertCanEditDocument(Long documentId, Long userId) {
        KbDocument document = requireAccessibleDocument(documentId, userId);
        KbSpace space = requireAccessibleSpace(document.getSpaceId(), userId);
        if (adminAccessService.hasGlobalAccess(userId)) {
            return;
        }
        if (Objects.equals(document.getCreatorId(), userId)) {
            return;
        }
        if (canEditSpace(space, userId)) {
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN);
    }
    
    // ========== 私有辅助方法 ==========
    
    private SpaceVO convertSpaceToVO(KbSpace space) {
        SpaceVO vo = new SpaceVO();
        BeanUtils.copyProperties(space, vo);
        
        // 解析 JSON 字段
        if (StringUtils.isNotBlank(space.getTags())) {
            vo.setTags(JSON.parseArray(space.getTags(), String.class));
        }
        
        return vo;
    }
    
    private DocumentVO convertDocumentToVO(KbDocument document) {
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(document, vo);
        return vo;
    }
    
    private List<DocumentTreeNode> buildDocumentTree(List<KbDocument> documents, Long parentId) {
        List<DocumentTreeNode> nodes = new ArrayList<>();
        
        for (KbDocument doc : documents) {
            if (doc.getParentId().equals(parentId)) {
                DocumentTreeNode node = new DocumentTreeNode();
                node.setId(doc.getId());
                node.setTitle(doc.getTitle());
                node.setParentId(doc.getParentId());
                node.setType(doc.getType());
                node.setSortOrder(doc.getSortOrder());
                node.setViewCount(doc.getViewCount());
                
                // 递归构建子节点
                List<DocumentTreeNode> children = buildDocumentTree(documents, doc.getId());
                node.setChildren(children);
                
                nodes.add(node);
            }
        }
        
        // 按排序号排序
        nodes.sort((a, b) -> a.getSortOrder().compareTo(b.getSortOrder()));
        
        return nodes;
    }
    
    private String markdownToHtml(String markdown) {
        if (StringUtils.isBlank(markdown)) {
            return "";
        }
        
        Node document = markdownParser.parse(markdown);
        return htmlRenderer.render(document);
    }
    
    private String buildDocumentPath(Long parentId) {
        if (parentId == null || parentId == 0) {
            return "";
        }
        
        List<Long> pathIds = new ArrayList<>();
        Long currentId = parentId;
        
        // 向上查找所有父文档
        while (currentId != null && currentId != 0) {
            pathIds.add(0, currentId);
            KbDocument parent = documentMapper.selectById(currentId);
            if (parent == null) {
                break;
            }
            currentId = parent.getParentId();
        }
        
        return pathIds.stream()
            .map(String::valueOf)
            .collect(Collectors.joining(","));
    }
    
    private void createDefaultRootDocument(KbSpace space) {
        KbDocument rootDoc = new KbDocument();
        rootDoc.setSpaceId(space.getId());
        rootDoc.setParentId(0L);
        rootDoc.setTitle(space.getName());
        rootDoc.setContent("# " + space.getName() + "\n\n欢迎使用知识库！");
        rootDoc.setType(2); // 目录类型
        rootDoc.setSortOrder(0);
        rootDoc.setVersion(1);
        rootDoc.setViewCount(0);
        rootDoc.setCreatorId(space.getCreatorId());
        
        documentMapper.insert(rootDoc);
    }
    
    private void createDocumentVersion(KbDocument document, String changeLog) {
        KbDocumentVersion version = new KbDocumentVersion();
        version.setDocumentId(document.getId());
        version.setVersion(document.getVersion());
        version.setTitle(document.getTitle());
        version.setContent(document.getContent());
        version.setChangeLog(changeLog);
        version.setCreatorId(document.getCreatorId());

        versionMapper.insert(version);

        log.info("创建文档版本: documentId={}, version={}, changeLog={}",
            document.getId(), document.getVersion(), changeLog);
    }

    @Override
    public List<Object> getDocumentLogs(Long documentId, Long userId) {
        requireAccessibleDocument(documentId, userId);
        try {
            LambdaQueryWrapper<KbDocumentLog> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KbDocumentLog::getDocumentId, documentId);
            wrapper.orderByDesc(KbDocumentLog::getCreatedAt);
            return new ArrayList<>(logMapper.selectList(wrapper));
        } catch (DataAccessException exception) {
            log.warn("文档日志表不可用，返回空日志列表: documentId={}, reason={}", documentId,
                getRootCauseMessage(exception));
            return List.of();
        }
    }

    @Override
    public List<Object> getSpaceLogs(Long spaceId, Long userId) {
        requireAccessibleSpace(spaceId, userId);
        try {
            LambdaQueryWrapper<KbDocumentLog> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KbDocumentLog::getSpaceId, spaceId);
            wrapper.orderByDesc(KbDocumentLog::getCreatedAt);
            return new ArrayList<>(logMapper.selectList(wrapper));
        } catch (DataAccessException exception) {
            log.warn("空间日志表不可用，返回空日志列表: spaceId={}, reason={}", spaceId,
                getRootCauseMessage(exception));
            return List.of();
        }
    }

    private void logDocumentAction(Long documentId, Long spaceId, Long userId, String action, String comment) {
        KbDocumentLog documentLog = new KbDocumentLog();
        documentLog.setDocumentId(documentId);
        documentLog.setSpaceId(spaceId);
        documentLog.setUserId(userId);
        documentLog.setAction(action);
        documentLog.setComment(comment);

        try {
            logMapper.insert(documentLog);
        } catch (DataAccessException exception) {
            log.warn("文档日志写入跳过: documentId={}, action={}, reason={}", documentId, action,
                getRootCauseMessage(exception));
        }
    }

    private boolean canViewDocument(KbDocument document, Long userId) {
        if (document == null) {
            return false;
        }
        KbSpace space = spaceMapper.selectById(document.getSpaceId());
        return canViewSpace(space, userId);
    }

    private boolean canViewSpace(KbSpace space, Long userId) {
        if (space == null) {
            return false;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            return true;
        }
        if ("public".equalsIgnoreCase(space.getAccessLevel())) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (Objects.equals(space.getCreatorId(), userId)) {
            return true;
        }
        if ("team".equalsIgnoreCase(space.getAccessLevel())) {
            return isSpaceMember(space.getId(), userId);
        }
        return false;
    }

    private boolean canEditSpace(KbSpace space, Long userId) {
        if (space == null) {
            return false;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (Objects.equals(space.getCreatorId(), userId)) {
            return true;
        }
        String privilege = getSpacePrivilege(space.getId(), userId);
        return "editor".equalsIgnoreCase(privilege) || "admin".equalsIgnoreCase(privilege);
    }

    private void assertCanManageSpace(KbSpace space, Long userId) {
        if (space == null) {
            throw new RuntimeException("空间不存在");
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            return;
        }
        if (userId == null) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (Objects.equals(space.getCreatorId(), userId)) {
            return;
        }
        if ("admin".equalsIgnoreCase(getSpacePrivilege(space.getId(), userId))) {
            return;
        }
        throw new BusinessException(ResultCode.FORBIDDEN);
    }

    private void assertCanEditSpace(KbSpace space, Long userId) {
        if (!canEditSpace(space, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private boolean isSpaceMember(Long spaceId, Long userId) {
        if (userId == null) {
            return false;
        }
        try {
            LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
                .eq(KbSpaceMember::getUserId, userId);
            return spaceMemberMapper.selectCount(wrapper) > 0;
        } catch (DataAccessException exception) {
            log.warn("知识库成员表不可用，按非成员处理: spaceId={}, userId={}, reason={}", spaceId, userId,
                getRootCauseMessage(exception));
            return false;
        }
    }

    private String getSpacePrivilege(Long spaceId, Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            LambdaQueryWrapper<KbSpaceMember> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(KbSpaceMember::getSpaceId, spaceId)
                .eq(KbSpaceMember::getUserId, userId);
            KbSpaceMember member = spaceMemberMapper.selectOne(wrapper);
            return member != null ? member.getPrivilege() : null;
        } catch (DataAccessException exception) {
            log.warn("知识库成员权限查询跳过: spaceId={}, userId={}, reason={}", spaceId, userId,
                getRootCauseMessage(exception));
            return null;
        }
    }

    private void assertProjectAccessible(Long projectId, Long userId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new RuntimeException("项目不存在");
        }
        if (!adminAccessService.hasGlobalAccess(userId) && !Objects.equals(project.getCreatorUserId(), userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private void requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
    }

    private String getRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
