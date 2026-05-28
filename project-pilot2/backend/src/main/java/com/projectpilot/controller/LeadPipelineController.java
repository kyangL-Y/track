package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.Result;
import com.projectpilot.entity.LeadPipeline;
import com.projectpilot.entity.LeadStage;
import com.projectpilot.mapper.LeadPipelineMapper;
import com.projectpilot.mapper.LeadStageMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/lead-pipelines")
@RequiredArgsConstructor
@Tag(name = "线索管道", description = "线索管道配置")
public class LeadPipelineController {

    private final LeadPipelineMapper leadPipelineMapper;
    private final LeadStageMapper leadStageMapper;

    @GetMapping
    public Result<?> getPipelines(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        List<LeadPipeline> pipelines = leadPipelineMapper.selectList(null);

        // Batch fetch all stages grouped by pipeline
        List<LeadStage> allStages = leadStageMapper.selectList(
                new LambdaQueryWrapper<LeadStage>().orderByAsc(LeadStage::getSortOrder)
        );
        Map<Long, List<String>> stagesByPipeline = allStages.stream()
                .filter(s -> s.getPipelineId() != null)
                .collect(Collectors.groupingBy(
                        LeadStage::getPipelineId,
                        Collectors.mapping(LeadStage::getName, Collectors.toList())
                ));

        List<Map<String, Object>> list = pipelines.stream().map(p -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("isDefault", p.getIsDefault());
            item.put("rottenDays", p.getRottenDays());
            item.put("stages", stagesByPipeline.getOrDefault(p.getId(), List.of()));
            item.put("createdAt", p.getCreatedAt());
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("total", list.size());
        data.put("list", list);
        return Result.success(data);
    }

    @GetMapping("/stages")
    public Result<List<LeadStage>> getStages() {
        List<LeadStage> stages = leadStageMapper.selectList(
                new LambdaQueryWrapper<LeadStage>().orderByAsc(LeadStage::getSortOrder)
        );
        return Result.success(stages);
    }

    @GetMapping("/{id}/stages")
    public Result<List<LeadStage>> getPipelineStages(@PathVariable Long id) {
        List<LeadStage> stages = leadStageMapper.selectList(
                new LambdaQueryWrapper<LeadStage>()
                        .eq(LeadStage::getPipelineId, id)
                        .orderByAsc(LeadStage::getSortOrder)
        );
        return Result.success(stages);
    }
}
