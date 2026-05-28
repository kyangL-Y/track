package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Workflow;

public interface WorkflowService {
    IPage<Workflow> list(Page<Workflow> page, String keyword);
    Workflow getById(Long id);
    Workflow create(Workflow workflow);
    Workflow update(Long id, Workflow workflow);
    void delete(Long id);
    Workflow toggleStatus(Long id);
}
