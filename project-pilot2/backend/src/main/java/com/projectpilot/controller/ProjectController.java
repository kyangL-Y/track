package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.Project;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.service.CosService;
import com.projectpilot.service.ProjectService;
import com.projectpilot.service.TaskService;
import com.projectpilot.vo.AiSuggestionVO;
import com.projectpilot.vo.ProjectTrackingOverviewVO;
import com.projectpilot.vo.TaskStatsVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Tag(name = "项目管理", description = "项目 CRUD、状态流转、AI 建议")
public class ProjectController {

    private final ProjectService projectService;
    private final CosService cosService;
    private final TaskService taskService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Project> createProject(
            @Valid @RequestPart("project") ProjectCreateRequest request,
            @RequestPart(value = "files", required = false) List<MultipartFile> files,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Project project = projectService.createProject(request, files, userId);
        return Result.success(project);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<Project> createProjectJson(
            @Valid @RequestBody ProjectCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Project project = projectService.createProject(request, null, userId);
        return Result.success(project);
    }

    @GetMapping
    public Result<Page<Project>> getProjectList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String clientName,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectService.getProjectList(userId, type, status, clientId, clientName, page, size));
    }

    @GetMapping("/{id}")
    public Result<Project> getProjectDetail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectService.getProjectDetail(id, userId));
    }

    @PutMapping("/{id}")
    public Result<Project> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody ProjectCreateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectService.updateProject(id, request, userId));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteProject(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        projectService.deleteProject(id, userId);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    public Result<Void> updateProjectStatus(
            @PathVariable Long id,
            @Valid @RequestBody com.projectpilot.dto.ProjectStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        projectService.updateProjectStatus(id, request.getStatus(), userId);
        return Result.success();
    }

    @GetMapping("/{id}/ai-suggestion")
    public Result<AiSuggestionVO> getAiSuggestion(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        projectService.getProjectDetail(id, userId);
        return Result.success(projectService.getAiSuggestion(id));
    }

    @GetMapping("/{id}/files/{key}/download-url")
    public Result<String> getFileDownloadUrl(
            @PathVariable Long id,
            @PathVariable String key,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Project project = projectService.getProjectDetail(id, userId);
        if (!containsCosKey(project, key)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return Result.success(cosService.getDownloadUrl(key));
    }

    @GetMapping("/dashboard")
    public Result<Map<String, Object>> getDashboardStats(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectService.getDashboardStats(userId));
    }

    @GetMapping("/{id}/task-stats")
    public Result<TaskStatsVO> getTaskStats(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(taskService.getTaskStats(id, userId));
    }

    @GetMapping("/{id}/tracking-overview")
    public Result<ProjectTrackingOverviewVO> getTrackingOverview(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectService.getTrackingOverview(id, userId));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    private boolean containsCosKey(Project project, String key) {
        if (project.getCosKeys() == null || project.getCosKeys().isEmpty()) {
            return false;
        }

        return project.getCosKeys().stream()
                .map(Project.CosFile::getKey)
                .filter(Objects::nonNull)
                .anyMatch(key::equals);
    }
}
