package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.Result;
import com.projectpilot.entity.LeadStage;
import com.projectpilot.mapper.LeadStageMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/lead-stages")
@RequiredArgsConstructor
@Tag(name = "线索阶段", description = "线索阶段配置")
public class LeadStageController {

    private final LeadStageMapper leadStageMapper;

    @GetMapping
    public Result<List<LeadStage>> getStages() {
        List<LeadStage> stages = leadStageMapper.selectList(
                new LambdaQueryWrapper<LeadStage>().orderByAsc(LeadStage::getSortOrder)
        );
        return Result.success(stages);
    }

    @GetMapping("/{id}")
    public Result<LeadStage> getStage(@PathVariable Long id) {
        LeadStage stage = leadStageMapper.selectById(id);
        if (stage == null) {
            return Result.error("阶段不存在");
        }
        return Result.success(stage);
    }
}
