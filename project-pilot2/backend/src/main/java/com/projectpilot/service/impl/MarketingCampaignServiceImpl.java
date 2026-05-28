package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.MarketingCampaign;
import com.projectpilot.mapper.MarketingCampaignMapper;
import com.projectpilot.service.MarketingCampaignService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MarketingCampaignServiceImpl implements MarketingCampaignService {

    private final MarketingCampaignMapper marketingCampaignMapper;

    @Override
    public IPage<MarketingCampaign> list(Page<MarketingCampaign> page, String keyword) {
        LambdaQueryWrapper<MarketingCampaign> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(MarketingCampaign::getName, keyword)
                   .or()
                   .like(MarketingCampaign::getSubject, keyword);
        }
        wrapper.orderByDesc(MarketingCampaign::getCreatedAt);
        return marketingCampaignMapper.selectPage(page, wrapper);
    }

    @Override
    public MarketingCampaign getById(Long id) {
        return marketingCampaignMapper.selectById(id);
    }

    @Override
    public MarketingCampaign create(MarketingCampaign campaign) {
        if (campaign.getStatus() == null) {
            campaign.setStatus(1);
        }
        marketingCampaignMapper.insert(campaign);
        return campaign;
    }

    @Override
    public MarketingCampaign update(Long id, MarketingCampaign campaign) {
        campaign.setId(id);
        marketingCampaignMapper.updateById(campaign);
        return marketingCampaignMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        marketingCampaignMapper.deleteById(id);
    }
}
