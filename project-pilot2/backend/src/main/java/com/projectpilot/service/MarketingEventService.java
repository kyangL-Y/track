package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.MarketingEvent;

public interface MarketingEventService {
    IPage<MarketingEvent> list(Page<MarketingEvent> page, String keyword);
    MarketingEvent getById(Long id);
    MarketingEvent create(MarketingEvent event);
    MarketingEvent update(Long id, MarketingEvent event);
    void delete(Long id);
}
