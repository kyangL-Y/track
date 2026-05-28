package com.projectpilot.controller;

import com.projectpilot.common.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/attributes")
@RequiredArgsConstructor
@Tag(name = "自定义属性", description = "自定义属性管理")
public class AttributeController {

    @GetMapping
    public Result<?> getAttributes(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Map<String, Object> data = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        String[] names = {"公司规模", "行业类型", "预算范围", "决策周期", "紧急程度"};
        String[] types = {"select", "select", "select", "select", "select"};
        String[] entityTypes = {"lead", "lead", "lead", "lead", "lead"};

        for (int i = 0; i < names.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", (long) (i + 1));
            item.put("name", names[i]);
            item.put("code", "attr_" + (i + 1));
            item.put("type", types[i]);
            item.put("entityType", entityTypes[i]);
            item.put("required", i < 2);
            item.put("createdAt", "2024-01-" + String.format("%02d", i + 1) + " 10:00:00");
            list.add(item);
        }

        data.put("total", list.size());
        data.put("list", list);

        return Result.success(data);
    }

    @GetMapping("/{id}")
    public Result<?> getAttribute(@PathVariable Long id) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("name", "公司规模");
        item.put("code", "company_size");
        item.put("type", "select");
        item.put("entityType", "lead");
        item.put("required", true);
        item.put("options", Arrays.asList("1-10人", "11-50人", "51-200人", "200人以上"));
        item.put("createdAt", "2024-01-01 10:00:00");
        return Result.success(item);
    }
}
