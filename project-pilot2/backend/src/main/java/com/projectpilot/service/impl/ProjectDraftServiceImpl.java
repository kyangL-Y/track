package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.ProjectDraft;
import com.projectpilot.mapper.ProjectDraftMapper;
import com.projectpilot.service.ProjectDraftService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProjectDraftServiceImpl implements ProjectDraftService {

    private final ProjectDraftMapper projectDraftMapper;

    @Override
    public ProjectDraft saveDraft(ProjectDraft draft, Long userId) {
        // 查找是否已有草稿
        ProjectDraft existing = projectDraftMapper.findLatestByUserId(userId);

        if (existing != null) {
            // 更新现有草稿
            draft.setId(existing.getId());
            draft.setUserId(userId);
            projectDraftMapper.updateById(draft);
        } else {
            // 创建新草稿
            draft.setUserId(userId);
            projectDraftMapper.insert(draft);
        }

        return draft;
    }

    @Override
    public ProjectDraft getLatestDraft(Long userId) {
        return projectDraftMapper.findLatestByUserId(userId);
    }

    @Override
    public void deleteDraft(Long userId) {
        LambdaQueryWrapper<ProjectDraft> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectDraft::getUserId, userId);
        projectDraftMapper.delete(wrapper);
    }
}
