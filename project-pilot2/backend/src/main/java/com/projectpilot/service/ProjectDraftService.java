package com.projectpilot.service;

import com.projectpilot.entity.ProjectDraft;

public interface ProjectDraftService {
    /**
     * 保存草稿
     */
    ProjectDraft saveDraft(ProjectDraft draft, Long userId);

    /**
     * 获取用户最新的草稿
     */
    ProjectDraft getLatestDraft(Long userId);

    /**
     * 删除草稿
     */
    void deleteDraft(Long userId);
}
