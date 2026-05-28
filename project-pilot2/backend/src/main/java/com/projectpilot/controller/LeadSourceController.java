package com.projectpilot.controller;

import com.projectpilot.common.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/lead-sources")
@RequiredArgsConstructor
@Tag(name = "线索来源", description = "线索来源配置")
public class LeadSourceController {

    @GetMapping
    public Result<?> getSources(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Map<String, Object> data = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        String[] names = {"官网", "展会", "转介绍", "电话销售", "社交媒体", "广告投放", "合作伙伴", "线下活动"};
        String[] createdAts = {"2024-01-01 00:00:00", "2024-01-01 00:00:00", "2024-01-01 00:00:00", "2024-01-01 00:00:00", "2024-01-15 10:00:00", "2024-01-15 10:00:00", "2024-02-01 14:30:00", "2024-02-01 14:30:00"};

        for (int i = 0; i < names.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", (long) (i + 1));
            item.put("name", names[i]);
            item.put("createdAt", createdAts[i]);
            list.add(item);
        }

        data.put("total", list.size());
        data.put("list", list);

        return Result.success(data);
    }
}
