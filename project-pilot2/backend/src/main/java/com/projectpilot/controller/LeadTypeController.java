package com.projectpilot.controller;

import com.projectpilot.common.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/lead-types")
@RequiredArgsConstructor
@Tag(name = "线索类型", description = "线索类型配置")
public class LeadTypeController {

    @GetMapping
    public Result<?> getTypes(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Map<String, Object> data = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        String[] names = {"新客户", "续费客户", "增购客户", "合作伙伴", "代理商", "集成商"};
        String[] createdAts = {"2024-01-01 00:00:00", "2024-01-01 00:00:00", "2024-01-01 00:00:00", "2024-01-15 10:00:00", "2024-01-15 10:00:00", "2024-02-01 14:30:00"};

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
