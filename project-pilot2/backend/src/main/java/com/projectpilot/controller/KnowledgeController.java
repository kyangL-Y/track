package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.dto.DocumentDTO;
import com.projectpilot.dto.SpaceDTO;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.KbDocumentComment;
import com.projectpilot.entity.KbDocumentFollow;
import com.projectpilot.entity.KbDocumentTemplate;
import com.projectpilot.entity.KbSpace;
import com.projectpilot.entity.KbSpaceMember;
import com.projectpilot.mapper.KbDocumentMapper;
import com.projectpilot.service.DocumentCommentService;
import com.projectpilot.service.DocumentFollowService;
import com.projectpilot.service.DocumentTemplateService;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.service.SpaceMemberService;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.projectpilot.vo.DocumentTreeNode;
import com.projectpilot.vo.DocumentVO;
import com.projectpilot.vo.SpaceVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 知识库管理 Controller
 * 借鉴 MM-Wiki 的 SpaceController 和 DocumentController
 * 
 * API 路径设计:
 * 
 * 空间管理:
 * GET    /api/knowledge/spaces              - 获取空间列表
 * POST   /api/knowledge/spaces              - 创建空间
 * PUT    /api/knowledge/spaces/{id}         - 更新空间
 * DELETE /api/knowledge/spaces/{id}         - 删除空间
 *
 * 空间成员管理 (从 MM-Wiki 集成):
 * GET    /api/knowledge/spaces/{spaceId}/members       - 获取空间成员列表
 * POST   /api/knowledge/spaces/{spaceId}/members       - 添加空间成员
 * PUT    /api/knowledge/spaces/members/{memberId}      - 更新成员权限
 * DELETE /api/knowledge/spaces/members/{memberId}      - 移除空间成员
 *
 * 文档关注 (从 MM-Wiki 集成):
 * POST   /api/knowledge/documents/{id}/follow          - 关注文档
 * DELETE /api/knowledge/documents/{id}/follow          - 取消关注文档
 * GET    /api/knowledge/follows                        - 获取用户关注的文档列表
 * GET    /api/knowledge/documents/{id}/followers       - 获取文档的关注者列表
 *
 * 文档操作日志 (从 MM-Wiki 集成):
 * GET    /api/knowledge/documents/{id}/logs            - 获取文档操作日志
 * GET    /api/knowledge/spaces/{spaceId}/logs          - 获取空间操作日志
 *
 * 文档评论 (协作编辑核心功能):
 * POST   /api/knowledge/documents/{id}/comments        - 添加评论
 * POST   /api/knowledge/comments/{id}/reply            - 回复评论
 * DELETE /api/knowledge/comments/{id}                  - 删除评论
 * PUT    /api/knowledge/comments/{id}/resolve          - 解决评论
 * PUT    /api/knowledge/comments/{id}/reopen           - 重新打开评论
 * GET    /api/knowledge/documents/{id}/comments        - 获取文档评论
 * GET    /api/knowledge/mentions                       - 获取@我的评论
 * 
 * 文档管理:
 * GET    /api/knowledge/spaces/{spaceId}/documents     - 获取文档树
 * GET    /api/knowledge/documents/{id}                 - 获取文档详情
 * POST   /api/knowledge/documents                      - 创建文档
 * PUT    /api/knowledge/documents/{id}                 - 更新文档
 * DELETE /api/knowledge/documents/{id}                 - 删除文档
 * POST   /api/knowledge/documents/{id}/move            - 移动文档
 * 
 * 文档搜索:
 * GET    /api/knowledge/search                         - 搜索文档
 * 
 * 文档关联:
 * POST   /api/knowledge/documents/{id}/link-project    - 关联项目
 * GET    /api/projects/{projectId}/documents           - 获取项目文档
 * GET    /api/projects/{projectId}/recommend-documents - 推荐文档 (商业化差异)
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
@Tag(name = "知识库", description = "知识空间与文档管理")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    private final KbDocumentMapper kbDocumentMapper;

    private final SpaceMemberService spaceMemberService;

    private final DocumentFollowService documentFollowService;

    private final DocumentCommentService documentCommentService;

    private final DocumentTemplateService documentTemplateService;
    
    // ========== 空间管理 ==========
    
    /**
     * 获取空间列表
     * 对应 MM-Wiki 的 SpaceController::index()
     */
    @GetMapping("/spaces")
    public Result<List<SpaceVO>> listSpaces(
        @RequestParam(required = false) String accessLevel,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<SpaceVO> spaces;
        if (accessLevel != null) {
            spaces = knowledgeService.getSpacesByAccessLevel(accessLevel, currentUserId);
        } else {
            spaces = knowledgeService.getSpaceList(currentUserId);
        }
        return Result.success(spaces);
    }
    
    /**
     * 创建空间
     * 对应 MM-Wiki 的 SpaceController::add()
     */
    @PostMapping("/spaces")
    public Result<SpaceVO> createSpace(
        @RequestBody @Validated SpaceDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbSpace space = knowledgeService.createSpace(dto, currentUserId);
        SpaceVO vo = convertSpaceToVO(space);
        return Result.success(vo);
    }

    /**
     * 获取空间详情
     */
    @GetMapping("/spaces/{id}")
    public Result<SpaceVO> getSpace(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbSpace space = knowledgeService.getSpaceById(id, currentUserId);
        return Result.success(convertSpaceToVO(space));
    }

    /**
     * 更新空间
     * 对应 MM-Wiki 的 SpaceController::modify()
     */
    @PutMapping("/spaces/{id}")
    public Result<SpaceVO> updateSpace(
        @PathVariable Long id,
        @RequestBody @Validated SpaceDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbSpace space = knowledgeService.updateSpace(id, dto, currentUserId);
        SpaceVO vo = convertSpaceToVO(space);
        return Result.success(vo);
    }
    
    /**
     * 删除空间
     * 对应 MM-Wiki 的 SpaceController::delete()
     */
    @DeleteMapping("/spaces/{id}")
    public Result<Void> deleteSpace(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = knowledgeService.deleteSpace(id, currentUserId);
        return success ? Result.success() : Result.error("删除失败");
    }
    
    // ========== 文档管理 ==========
    
    /**
     * 获取文档树
     * 对应 MM-Wiki 的 DocumentController::default()
     */
    @GetMapping("/spaces/{spaceId}/documents")
    public Result<List<DocumentTreeNode>> getDocumentTree(
        @PathVariable Long spaceId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<DocumentTreeNode> tree = knowledgeService.getDocumentTree(spaceId, currentUserId);
        return Result.success(tree);
    }

    /**
     * 在空间下创建文档
     */
    @PostMapping("/spaces/{spaceId}/documents")
    public Result<DocumentVO> createDocumentInSpace(
        @PathVariable Long spaceId,
        @RequestBody DocumentDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        dto.setSpaceId(spaceId);
        if (dto.getParentId() == null) {
            dto.setParentId(0L);
        }
        KbDocument document = knowledgeService.createDocument(dto, currentUserId);
        DocumentVO vo = convertDocumentToVO(document);
        return Result.success(vo);
    }

    /**
     * 获取文档列表（分页）
     */
    @GetMapping("/documents")
    public Result<?> getDocuments(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Long spaceId,
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        Page<KbDocument> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<KbDocument> wrapper = new LambdaQueryWrapper<>();
        if (spaceId != null) {
            knowledgeService.requireAccessibleSpace(spaceId, currentUserId);
            wrapper.eq(KbDocument::getSpaceId, spaceId);
        } else {
            List<Long> accessibleSpaceIds = knowledgeService.getSpaceList(currentUserId).stream()
                    .map(SpaceVO::getId)
                    .toList();
            if (accessibleSpaceIds.isEmpty()) {
                wrapper.isNull(KbDocument::getId);
            } else {
                wrapper.in(KbDocument::getSpaceId, accessibleSpaceIds);
            }
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(KbDocument::getTitle, keyword);
        }
        wrapper.orderByDesc(KbDocument::getUpdatedAt);
        Page<KbDocument> result = kbDocumentMapper.selectPage(pageParam, wrapper);
        return Result.success(result);
    }

    /**
     * 获取文档详情
     * 对应 MM-Wiki 的 DocumentController::view()
     */
    @GetMapping("/documents/{id}")
    public Result<DocumentVO> getDocument(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        DocumentVO document = knowledgeService.getDocumentById(id, currentUserId);
        return Result.success(document);
    }
    
    /**
     * 创建文档
     * 对应 MM-Wiki 的 DocumentController::add()
     */
    @PostMapping("/documents")
    public Result<DocumentVO> createDocument(
        @RequestBody @Validated DocumentDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbDocument document = knowledgeService.createDocument(dto, currentUserId);
        DocumentVO vo = convertDocumentToVO(document);
        return Result.success(vo);
    }
    
    /**
     * 更新文档
     * 对应 MM-Wiki 的 DocumentController::modify()
     */
    @PutMapping("/documents/{id}")
    public Result<DocumentVO> updateDocument(
        @PathVariable Long id,
        @RequestBody @Validated DocumentDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbDocument document = knowledgeService.updateDocument(id, dto, currentUserId);
        DocumentVO vo = convertDocumentToVO(document);
        return Result.success(vo);
    }
    
    /**
     * 删除文档
     * 对应 MM-Wiki 的 DocumentController::delete()
     */
    @DeleteMapping("/documents/{id}")
    public Result<Void> deleteDocument(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = knowledgeService.deleteDocument(id, currentUserId);
        return success ? Result.success() : Result.error("删除失败");
    }
    
    /**
     * 移动文档
     * 对应 MM-Wiki 的 DocumentController::move()
     */
    @PostMapping("/documents/{id}/move")
    public Result<Void> moveDocument(
        @PathVariable Long id,
        @RequestParam Long newParentId,
        @RequestParam(required = false) Integer newSortOrder,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = knowledgeService.moveDocument(id, newParentId, newSortOrder, currentUserId);
        return success ? Result.success() : Result.error("移动失败");
    }
    
    // ========== 文档搜索 ==========
    
    /**
     * 搜索文档
     * 对应 MM-Wiki 的 SearchController::default()
     */
    @GetMapping("/search")
    public Result<List<DocumentVO>> searchDocuments(
        @RequestParam String keyword,
        @RequestParam(defaultValue = "20") Integer limit,
        @RequestParam(defaultValue = "fulltext") String type,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<DocumentVO> documents;
        if ("title".equals(type)) {
            documents = knowledgeService.searchByTitle(keyword, limit, currentUserId);
        } else {
            documents = knowledgeService.searchDocuments(keyword, limit, currentUserId);
        }
        return Result.success(documents);
    }
    
    // ========== 文档版本 ==========
    
    /**
     * 获取文档版本历史
     * 对应 MM-Wiki 的 DocumentController::history()
     */
    @GetMapping("/documents/{id}/versions")
    public Result<List<Object>> getDocumentVersions(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<Object> versions = knowledgeService.getDocumentVersions(id, currentUserId);
        return Result.success(versions);
    }
    
    /**
     * 恢复到指定版本
     * 对应 MM-Wiki 的 DocumentController::restore()
     */
    @PostMapping("/documents/{id}/restore/{version}")
    public Result<Void> restoreVersion(
        @PathVariable Long id,
        @PathVariable Integer version,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = knowledgeService.restoreVersion(id, version, currentUserId);
        return success ? Result.success() : Result.error("恢复失败");
    }
    
    // ========== 文档关联 ==========
    
    /**
     * 关联文档到项目
     */
    @PostMapping("/documents/{id}/link-project")
    public Result<Void> linkDocumentToProject(
        @PathVariable Long id,
        @RequestParam Long projectId,
        @RequestParam(defaultValue = "reference") String relationType,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = knowledgeService.linkDocumentToProject(id, projectId, relationType, currentUserId);
        return success ? Result.success() : Result.error("关联失败");
    }
    
    /**
     * 获取项目关联的文档
     */
    @GetMapping("/projects/{projectId}/documents")
    public Result<List<DocumentVO>> getProjectDocuments(
        @PathVariable Long projectId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<DocumentVO> documents = knowledgeService.getProjectDocuments(projectId, currentUserId);
        return Result.success(documents);
    }
    
    /**
     * 推荐相关文档 (商业化差异功能)
     * AI 基于项目信息智能推荐相关文档
     */
    @GetMapping("/projects/{projectId}/recommend-documents")
    public Result<List<DocumentVO>> recommendDocuments(
        @PathVariable Long projectId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<DocumentVO> documents = knowledgeService.recommendDocuments(projectId, currentUserId);
        return Result.success(documents);
    }
    
    // ========== 文档收藏 ==========
    
    /**
     * 收藏文档
     * 对应 MM-Wiki 的 CollectionController::add()
     */
    @PostMapping("/documents/{id}/favorite")
    public Result<Void> favoriteDocument(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        boolean success = knowledgeService.favoriteDocument(id, currentUserId);
        return success ? Result.success() : Result.error("收藏失败");
    }
    
    /**
     * 取消收藏
     * 对应 MM-Wiki 的 CollectionController::cancel()
     */
    @DeleteMapping("/documents/{id}/favorite")
    public Result<Void> unfavoriteDocument(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        boolean success = knowledgeService.unfavoriteDocument(id, currentUserId);
        return success ? Result.success() : Result.error("取消收藏失败");
    }
    
    /**
     * 获取用户收藏的文档
     * 对应 MM-Wiki 的 CollectionController::index()
     */
    @GetMapping("/favorites")
    public Result<List<DocumentVO>> getUserFavorites(
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户数据");
        }
        List<DocumentVO> documents = knowledgeService.getUserFavorites(currentUserId);
        return Result.success(documents);
    }

    // ========== 空间成员管理 (从 MM-Wiki 集成) ==========

    /**
     * 获取空间成员列表
     * 对应 MM-Wiki 的 SpaceController::member()
     */
    @GetMapping("/spaces/{spaceId}/members")
    public Result<List<KbSpaceMember>> getSpaceMembers(
        @PathVariable Long spaceId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<KbSpaceMember> members = spaceMemberService.getSpaceMembers(spaceId, currentUserId);
        return Result.success(members);
    }

    /**
     * 添加空间成员
     * 对应 MM-Wiki 的 SpaceController::addMember()
     */
    @PostMapping("/spaces/{spaceId}/members")
    public Result<KbSpaceMember> addSpaceMember(
        @PathVariable Long spaceId,
        @RequestParam Long userId,
        @RequestParam(defaultValue = "viewer") String privilege,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbSpaceMember member = spaceMemberService.addSpaceMember(spaceId, userId, privilege, currentUserId);
        return Result.success(member);
    }

    /**
     * 更新成员权限
     * 对应 MM-Wiki 的 SpaceController::editMember()
     */
    @PutMapping("/spaces/members/{memberId}")
    public Result<KbSpaceMember> updateMemberPrivilege(
        @PathVariable Long memberId,
        @RequestParam String privilege,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        KbSpaceMember member = spaceMemberService.updateMemberPrivilege(memberId, privilege, currentUserId);
        return Result.success(member);
    }

    /**
     * 移除空间成员
     * 对应 MM-Wiki 的 SpaceController::removeMember()
     */
    @DeleteMapping("/spaces/members/{memberId}")
    public Result<Void> removeSpaceMember(
        @PathVariable Long memberId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = spaceMemberService.removeSpaceMember(memberId, currentUserId);
        return success ? Result.success() : Result.error("移除失败");
    }

    // ========== 文档关注 (从 MM-Wiki 集成) ==========

    /**
     * 关注文档
     * 对应 MM-Wiki 的 FollowController::add()
     */
    @PostMapping("/documents/{id}/follow")
    public Result<KbDocumentFollow> followDocument(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        KbDocumentFollow follow = documentFollowService.followDocument(id, currentUserId);
        return Result.success(follow);
    }

    /**
     * 取消关注文档
     * 对应 MM-Wiki 的 FollowController::cancel()
     */
    @DeleteMapping("/documents/{id}/follow")
    public Result<Void> unfollowDocument(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        boolean success = documentFollowService.unfollowDocument(id, currentUserId);
        return success ? Result.success() : Result.error("取消关注失败");
    }

    /**
     * 获取用户关注的文档列表
     * 对应 MM-Wiki 的 FollowController::index()
     */
    @GetMapping("/follows")
    public Result<List<DocumentVO>> getUserFollowedDocuments(
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户数据");
        }
        List<DocumentVO> documents = documentFollowService.getUserFollowedDocuments(currentUserId);
        return Result.success(documents);
    }

    /**
     * 获取文档的关注者列表
     */
    @GetMapping("/documents/{id}/followers")
    public Result<List<KbDocumentFollow>> getDocumentFollowers(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        knowledgeService.requireAccessibleDocument(id, currentUserId);
        List<KbDocumentFollow> followers = documentFollowService.getDocumentFollowers(id);
        return Result.success(followers);
    }

    // ========== 文档操作日志 (从 MM-Wiki 集成) ==========

    /**
     * 获取文档操作日志
     * 对应 MM-Wiki 的文档操作历史功能
     */
    @GetMapping("/documents/{id}/logs")
    public Result<List<Object>> getDocumentLogs(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<Object> logs = knowledgeService.getDocumentLogs(id, currentUserId);
        return Result.success(logs);
    }

    /**
     * 获取空间操作日志
     * 对应 MM-Wiki 的空间操作历史功能
     */
    @GetMapping("/spaces/{spaceId}/logs")
    public Result<List<Object>> getSpaceLogs(
        @PathVariable Long spaceId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        List<Object> logs = knowledgeService.getSpaceLogs(spaceId, currentUserId);
        return Result.success(logs);
    }

    // ========== 文档评论 (协作编辑核心功能) ==========

    /**
     * 添加文档评论
     * 支持行内评论、引用文本、@提及
     */
    @PostMapping("/documents/{id}/comments")
    public Result<KbDocumentComment> addComment(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @RequestParam String content,
        @RequestParam(required = false) String quoteText,
        @RequestParam(required = false) String position,
        @RequestParam(required = false) List<Long> mentions,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        KbDocumentComment comment = documentCommentService.addComment(
            id, currentUserId, content, quoteText, position, mentions);
        return Result.success(comment);
    }

    /**
     * 回复评论
     */
    @PostMapping("/comments/{id}/reply")
    public Result<KbDocumentComment> replyComment(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @RequestParam String content,
        @RequestParam(required = false) List<Long> mentions,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        KbDocumentComment reply = documentCommentService.replyComment(id, currentUserId, content, mentions);
        return Result.success(reply);
    }

    /**
     * 删除评论
     */
    @DeleteMapping("/comments/{id}")
    public Result<Void> deleteComment(
        @PathVariable Long id,
        @RequestParam(required = false) Long userId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权操作其他用户数据");
        }
        boolean success = documentCommentService.deleteComment(id, currentUserId);
        return success ? Result.success() : Result.error("删除失败");
    }

    /**
     * 解决评论（标记为已解决）
     */
    @PutMapping("/comments/{id}/resolve")
    public Result<Void> resolveComment(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = documentCommentService.resolveComment(id, currentUserId);
        return success ? Result.success() : Result.error("操作失败");
    }

    /**
     * 重新打开评论
     */
    @PutMapping("/comments/{id}/reopen")
    public Result<Void> reopenComment(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = documentCommentService.reopenComment(id, currentUserId);
        return success ? Result.success() : Result.error("操作失败");
    }

    /**
     * 获取文档的所有评论
     */
    @GetMapping("/documents/{id}/comments")
    public Result<List<KbDocumentComment>> getDocumentComments(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        knowledgeService.requireAccessibleDocument(id, currentUserId);
        List<KbDocumentComment> comments = documentCommentService.getDocumentComments(id);
        return Result.success(comments);
    }

    /**
     * 获取@我的评论
     */
    @GetMapping("/mentions")
    public Result<List<KbDocumentComment>> getUserMentions(
            @RequestParam(required = false) Long userId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权查看其他用户数据");
        }
        List<KbDocumentComment> mentions = documentCommentService.getUserMentions(currentUserId);
        return Result.success(mentions);
    }

    // ========== 文档模板管理 ==========

    /**
     * 获取公开模板列表
     */
    @GetMapping("/templates")
    public Result<List<KbDocumentTemplate>> getTemplates(
            @RequestParam(required = false) String category) {
        List<KbDocumentTemplate> templates;
        if (category != null && !category.isEmpty()) {
            templates = documentTemplateService.getTemplatesByCategory(category);
        } else {
            templates = documentTemplateService.getPublicTemplates();
        }
        return Result.success(templates);
    }

    /**
     * 创建模板
     */
    @PostMapping("/templates")
    public Result<KbDocumentTemplate> createTemplate(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String category,
            @RequestParam String content,
            @RequestParam(required = false) Long creatorId,
            @RequestParam(defaultValue = "true") Boolean isPublic,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(creatorId, currentUserId)) {
            return Result.error(403, "无权以其他用户身份创建模板");
        }
        KbDocumentTemplate template = documentTemplateService.createTemplate(
                name, description, category, content, currentUserId, isPublic);
        return Result.success(template);
    }

    /**
     * 从模板创建文档
     */
    @PostMapping("/templates/{templateId}/create-document")
    public Result<Long> createDocumentFromTemplate(
            @PathVariable Long templateId,
            @RequestParam Long spaceId,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "未命名文档") String title,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long currentUserId = getCurrentUserId(userDetails);
        if (isUserMismatch(userId, currentUserId)) {
            return Result.error(403, "无权以其他用户身份创建文档");
        }
        Long documentId = documentTemplateService.createDocumentFromTemplate(
                templateId, spaceId, currentUserId, title);
        return documentId != null ? Result.success(documentId) : Result.error("创建文档失败");
    }

    /**
     * 删除模板
     */
    @DeleteMapping("/templates/{templateId}")
    public Result<Void> deleteTemplate(
        @PathVariable Long templateId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getCurrentUserId(userDetails);
        boolean success = documentTemplateService.deleteTemplate(templateId, currentUserId);
        return success ? Result.success() : Result.error("删除模板失败");
    }

    // ========== 私有辅助方法 ==========

    private Long getCurrentUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    private boolean isUserMismatch(Long requestedUserId, Long currentUserId) {
        return requestedUserId != null && !currentUserId.equals(requestedUserId);
    }
    
    private SpaceVO convertSpaceToVO(KbSpace space) {
        SpaceVO vo = new SpaceVO();
        org.springframework.beans.BeanUtils.copyProperties(space, vo);
        
        // 解析 JSON 字段
        if (space.getTags() != null) {
            vo.setTags(com.alibaba.fastjson2.JSON.parseArray(
                space.getTags(), String.class));
        }
        
        return vo;
    }
    
    private DocumentVO convertDocumentToVO(KbDocument document) {
        DocumentVO vo = new DocumentVO();
        org.springframework.beans.BeanUtils.copyProperties(document, vo);
        return vo;
    }
}
