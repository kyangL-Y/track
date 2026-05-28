package com.projectpilot.service.ai;

import com.projectpilot.entity.AiSuggestion;
import com.projectpilot.entity.Project;
import com.projectpilot.mapper.AiSuggestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiSuggestionService {

    private final MilvusService milvusService;
    private final QwenService qwenService;
    private final EmbeddingService embeddingService;
    private final AiSuggestionMapper aiSuggestionMapper;

    private static final int TOP_K = 5;

    /**
     * 异步生成 AI 建议
     */
    @Async
    public void generateSuggestionAsync(Project project) {
        try {
            AiSuggestion suggestion = generateSuggestion(project);
            aiSuggestionMapper.insert(suggestion);
            boolean complete = StringUtils.hasText(suggestion.getInsights())
                    && StringUtils.hasText(suggestion.getRisks())
                    && StringUtils.hasText(suggestion.getRecommendations());
            if (complete) {
                log.info("AI 建议生成成功, projectId={}", project.getId());
            } else {
                log.warn("AI 建议生成不完整，将在读取时触发重新生成, projectId={}, insights={}, risks={}, recommendations={}",
                        project.getId(),
                        StringUtils.hasText(suggestion.getInsights()),
                        StringUtils.hasText(suggestion.getRisks()),
                        StringUtils.hasText(suggestion.getRecommendations()));
            }
        } catch (Exception e) {
            log.error("AI 建议生成失败, projectId={}", project.getId(), e);
        }
    }

    /**
     * 生成 AI 建议
     */
    public AiSuggestion generateSuggestion(Project project) {
        // 1. 构建项目信息文本
        String projectInfo = buildProjectInfo(project);

        // 2. 尝试通过 Milvus 检索相关案例（降级：Milvus 不可用时跳过）
        List<String> caseTexts = List.of();
        List<String> caseIds = List.of();
        try {
            List<Float> queryVector = embeddingService.getEmbedding(projectInfo);
            List<MilvusService.CaseResult> caseResults;
            if (project.getClientId() != null) {
                caseResults = milvusService.searchByClientId(queryVector, project.getClientId(), TOP_K);
                if (caseResults.size() < TOP_K) {
                    List<MilvusService.CaseResult> typeResults = milvusService.searchByProjectType(
                            queryVector, project.getType(), TOP_K - caseResults.size());
                    caseResults.addAll(typeResults);
                }
            } else {
                caseResults = milvusService.searchByProjectType(queryVector, project.getType(), TOP_K);
            }
            caseTexts = caseResults.stream().map(MilvusService.CaseResult::getCaseText).collect(Collectors.toList());
            caseIds = caseResults.stream().map(MilvusService.CaseResult::getCaseId).collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("Milvus 不可用，降级为无案例模式: {}", e.getMessage());
        }

        // 3. 调用 Qwen 生成建议
        QwenService.AiSuggestionResult result = qwenService.generateSuggestion(projectInfo, caseTexts);

        // 6. 构建并返回 AI 建议实体
        AiSuggestion suggestion = new AiSuggestion();
        suggestion.setProjectId(project.getId());
        suggestion.setInsights(result.getInsights());
        suggestion.setRisks(result.getRisks());
        suggestion.setRecommendations(result.getRecommendations());
        suggestion.setSourceCases(caseIds.isEmpty() ? null : caseIds);

        return suggestion;
    }

    private String buildProjectInfo(Project project) {
        StringBuilder sb = new StringBuilder();
        sb.append("项目名称: ").append(project.getName()).append("\n");
        sb.append("项目类型: ").append(project.getType()).append("\n");

        if (project.getStartDate() != null) {
            sb.append("开始日期: ").append(project.getStartDate()).append("\n");
        }
        if (project.getEndDate() != null) {
            sb.append("结束日期: ").append(project.getEndDate()).append("\n");
        }
        if (project.getBudget() != null) {
            sb.append("预算: ").append(project.getBudget()).append(" 元\n");
        }
        if (project.getDescription() != null && !project.getDescription().isEmpty()) {
            sb.append("项目描述: ").append(project.getDescription()).append("\n");
        }
        if (project.getClientId() != null) {
            sb.append("这是一个大客户项目，客户ID: ").append(project.getClientId()).append("\n");
        }

        return sb.toString();
    }
}
