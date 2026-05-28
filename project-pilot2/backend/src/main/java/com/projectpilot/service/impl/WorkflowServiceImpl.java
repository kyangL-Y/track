package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Workflow;
import com.projectpilot.mapper.WorkflowMapper;
import com.projectpilot.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WorkflowServiceImpl implements WorkflowService {

    private final WorkflowMapper workflowMapper;

    @Override
    public IPage<Workflow> list(Page<Workflow> page, String keyword) {
        LambdaQueryWrapper<Workflow> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Workflow::getName, keyword)
                   .or()
                   .like(Workflow::getDescription, keyword);
        }
        wrapper.orderByDesc(Workflow::getCreatedAt);
        return workflowMapper.selectPage(page, wrapper);
    }

    @Override
    public Workflow getById(Long id) {
        return workflowMapper.selectById(id);
    }

    @Override
    public Workflow create(Workflow workflow) {
        if (workflow.getStatus() == null) {
            workflow.setStatus(1);
        }
        workflowMapper.insert(workflow);
        return workflow;
    }

    @Override
    public Workflow update(Long id, Workflow workflow) {
        workflow.setId(id);
        workflowMapper.updateById(workflow);
        return workflowMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        workflowMapper.deleteById(id);
    }

    @Override
    public Workflow toggleStatus(Long id) {
        Workflow workflow = workflowMapper.selectById(id);
        if (workflow == null) {
            throw new RuntimeException("工作流不存在");
        }
        workflow.setStatus(Integer.valueOf(1).equals(workflow.getStatus()) ? 0 : 1);
        workflowMapper.updateById(workflow);
        return workflow;
    }
}
