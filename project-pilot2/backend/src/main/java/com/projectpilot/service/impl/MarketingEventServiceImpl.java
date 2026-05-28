package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.MarketingEvent;
import com.projectpilot.mapper.MarketingEventMapper;
import com.projectpilot.service.MarketingEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MarketingEventServiceImpl implements MarketingEventService {

    private final MarketingEventMapper marketingEventMapper;

    @Override
    public IPage<MarketingEvent> list(Page<MarketingEvent> page, String keyword) {
        LambdaQueryWrapper<MarketingEvent> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(MarketingEvent::getName, keyword)
                   .or()
                   .like(MarketingEvent::getDescription, keyword);
        }
        wrapper.orderByDesc(MarketingEvent::getCreatedAt);
        return marketingEventMapper.selectPage(page, wrapper);
    }

    @Override
    public MarketingEvent getById(Long id) {
        return marketingEventMapper.selectById(id);
    }

    @Override
    public MarketingEvent create(MarketingEvent event) {
        marketingEventMapper.insert(event);
        return event;
    }

    @Override
    public MarketingEvent update(Long id, MarketingEvent event) {
        event.setId(id);
        marketingEventMapper.updateById(event);
        return marketingEventMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        marketingEventMapper.deleteById(id);
    }
}
