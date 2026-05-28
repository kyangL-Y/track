package com.projectpilot.controller;

import com.projectpilot.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {

    @GetMapping
    public Result<?> getLocations(
            @RequestParam Long warehouse_id,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", (long) i);
            item.put("warehouseId", warehouse_id);
            item.put("name", "位置-" + i);
            item.put("createdAt", "2024-03-" + String.format("%02d", i) + " 10:00:00");
            list.add(item);
        }
        return Result.success(list);
    }

    @PostMapping
    public Result<?> createLocation(@RequestBody Map<String, Object> payload) {
        Map<String, Object> location = new HashMap<>();
        location.put("id", 99L);
        location.put("warehouseId", payload.get("warehouse_id"));
        location.put("name", payload.get("name"));
        location.put("createdAt", "2024-03-10 10:00:00");
        return Result.success(location);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteLocation(@PathVariable Long id) {
        return Result.success();
    }
}
