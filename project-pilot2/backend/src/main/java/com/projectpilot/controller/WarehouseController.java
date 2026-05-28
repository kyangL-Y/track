package com.projectpilot.controller;

import com.projectpilot.common.Result;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
@Tag(name = "仓库", description = "仓库管理")
public class WarehouseController {

    @GetMapping
    public Result<?> getWarehouses(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Map<String, Object> data = new HashMap<>();
        List<Map<String, Object>> list = new ArrayList<>();

        String[] names = {"北京总仓", "上海分仓", "广州分仓", "深圳分仓", "成都分仓", "武汉分仓"};
        String[] locations = {"北京市朝阳区XX路XX号", "上海市浦东新区XX路XX号", "广州市天河区XX路XX号", "深圳市南山区XX路XX号", "成都市高新区XX路XX号", "武汉市洪山区XX路XX号"};
        String[] createdAts = {"2024-01-01 00:00:00", "2024-01-15 10:00:00", "2024-02-01 14:30:00", "2024-02-15 09:00:00", "2024-03-01 11:00:00", "2024-03-15 16:00:00"};

        for (int i = 0; i < names.length; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", (long) (i + 1));
            item.put("name", names[i]);
            item.put("location", locations[i]);
            item.put("createdAt", createdAts[i]);
            list.add(item);
        }

        data.put("total", list.size());
        data.put("list", list);

        return Result.success(data);
    }

    @GetMapping("/{id}")
    public Result<?> getWarehouse(@PathVariable Long id) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", id);
        item.put("name", "北京总仓");
        item.put("description", "总部仓库，负责全国调配");
        item.put("contact_name", "张三");
        item.put("contact_email", "zhangsan@example.com");
        item.put("contact_phone", "13800000000");
        item.put("contact_address", "北京市朝阳区XX路XX号");
        item.put("country", "中国");
        item.put("state", "北京");
        item.put("city", "北京");
        item.put("postcode", "100000");
        item.put("createdAt", "2024-01-01 10:00:00");
        return Result.success(item);
    }
}
