package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Workflow;
import com.projectpilot.service.WorkflowService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
@Tag(name = "工作流", description = "自动化工作流配置与管理")
public class WorkflowController {

    private final WorkflowService workflowService;

    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        Page<Workflow> pageParam = new Page<>(page, size);
        return Result.success(workflowService.list(pageParam, keyword));
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(workflowService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody Workflow workflow) {
        return Result.success(workflowService.create(workflow));
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody Workflow workflow) {
        return Result.success(workflowService.update(id, workflow));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        workflowService.delete(id);
        return Result.success();
    }

    @PostMapping("/{id}/toggle")
    public Result<?> toggleStatus(@PathVariable Long id) {
        return Result.success(workflowService.toggleStatus(id));
    }
}
