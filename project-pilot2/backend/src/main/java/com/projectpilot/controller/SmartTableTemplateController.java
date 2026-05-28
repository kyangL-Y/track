package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTableTemplate;
import com.projectpilot.service.SmartTableTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smart-table-templates")
@RequiredArgsConstructor
public class SmartTableTemplateController {

    private final SmartTableTemplateService templateService;

    @GetMapping
    public Result<List<SmartTableTemplate>> getTemplates(
            @RequestParam(required = false) String category) {
        if (category != null && !category.isEmpty()) {
            return Result.success(templateService.getTemplatesByCategory(category));
        }
        return Result.success(templateService.getAllTemplates());
    }

    @GetMapping("/{id}")
    public Result<SmartTableTemplate> getTemplate(@PathVariable Long id) {
        return Result.success(templateService.getTemplateById(id));
    }
}
