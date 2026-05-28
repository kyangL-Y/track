package com.projectpilot.controller;

import com.projectpilot.common.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Tag(name = "分组", description = "分组管理")
public class GroupController {

    @GetMapping
    public Result<?> getGroups(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Map<String, Object> data = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        String[] names = {"销售一组", "销售二组", "市场部", "技术支持", "客户成功"};
        String[] descriptions = {"负责华东区域", "负责华南区域", "品牌推广", "售后技术", "客户维护"};

        for (int i = 0; i < names.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", (long) (i + 1));
            item.put("name", names[i]);
            item.put("description", descriptions[i]);
            item.put("memberCount", (i + 1) * 3);
            item.put("createdAt", "2024-01-" + String.format("%02d", i + 1) + " 10:00:00");
            list.add(item);
        }

        data.put("total", list.size());
        data.put("list", list);

        return Result.success(data);
    }

    @GetMapping("/{id}")
    public Result<?> getGroup(@PathVariable Long id) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("name", "销售一组");
        item.put("description", "负责华东区域销售");
        item.put("memberCount", 5);
        item.put("createdAt", "2024-01-01 10:00:00");
        return Result.success(item);
    }
}
