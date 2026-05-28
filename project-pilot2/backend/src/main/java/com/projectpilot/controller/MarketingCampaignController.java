package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.MarketingCampaign;
import com.projectpilot.service.MarketingCampaignService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/marketing/campaigns")
@RequiredArgsConstructor
public class MarketingCampaignController {

    private final MarketingCampaignService marketingCampaignService;

    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        Page<MarketingCampaign> pageParam = new Page<>(page, size);
        return Result.success(marketingCampaignService.list(pageParam, keyword));
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id) {
        return Result.success(marketingCampaignService.getById(id));
    }

    @PostMapping
    public Result<?> create(@RequestBody MarketingCampaign campaign) {
        return Result.success(marketingCampaignService.create(campaign));
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody MarketingCampaign campaign) {
        return Result.success(marketingCampaignService.update(id, campaign));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        marketingCampaignService.delete(id);
        return Result.success();
    }
}
