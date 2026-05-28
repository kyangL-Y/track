package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.MarketingCampaign;

public interface MarketingCampaignService {
    IPage<MarketingCampaign> list(Page<MarketingCampaign> page, String keyword);
    MarketingCampaign getById(Long id);
    MarketingCampaign create(MarketingCampaign campaign);
    MarketingCampaign update(Long id, MarketingCampaign campaign);
    void delete(Long id);
}
