package com.projectpilot.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.Project;
import com.projectpilot.vo.AiSuggestionVO;
import com.projectpilot.vo.ProjectTrackingOverviewVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

public interface ProjectService extends IService<Project> {
    Project createProject(ProjectCreateRequest request, List<MultipartFile> files, Long userId);
    Project updateProject(Long id, ProjectCreateRequest request, Long userId);
    Page<Project> getProjectList(
            Long userId,
            String type,
            String status,
            Long clientId,
            String clientName,
            int page,
            int size
    );
    Project getProjectDetail(Long id, Long userId);
    void deleteProject(Long id, Long userId);
    void updateProjectStatus(Long id, String status, Long userId);
    AiSuggestionVO getAiSuggestion(Long projectId);
    Map<String, Object> getDashboardStats(Long userId);
    ProjectTrackingOverviewVO getTrackingOverview(Long projectId, Long userId);
}
