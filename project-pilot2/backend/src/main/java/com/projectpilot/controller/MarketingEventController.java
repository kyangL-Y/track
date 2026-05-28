package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.MarketingEvent;
import com.projectpilot.service.MarketingEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/marketing/events")
@RequiredArgsConstructor
public class MarketingEventController {

    private final MarketingEventService marketingEventService;

    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        Page<MarketingEvent> pageParam = new Page<>(page, size);
        return Result.success(marketingEventService.list(pageParam, keyword));
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(marketingEventService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody MarketingEvent event) {
        return Result.success(marketingEventService.create(event));
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody MarketingEvent event) {
        return Result.success(marketingEventService.update(id, event));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        marketingEventService.delete(id);
        return Result.success();
    }
}
