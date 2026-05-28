package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Webhook;
import com.projectpilot.mapper.WebhookMapper;
import com.projectpilot.service.WebhookService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class WebhookServiceImpl implements WebhookService {

    private final WebhookMapper webhookMapper;

    @Override
    public IPage<Webhook> list(Page<Webhook> page, String keyword) {
        LambdaQueryWrapper<Webhook> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Webhook::getName, keyword)
                   .or()
                   .like(Webhook::getDescription, keyword);
        }
        wrapper.orderByDesc(Webhook::getCreatedAt);
        return webhookMapper.selectPage(page, wrapper);
    }

    @Override
    public Webhook getById(Long id) {
        return webhookMapper.selectById(id);
    }

    @Override
    public Webhook create(Webhook webhook) {
        if (webhook.getStatus() == null) {
            webhook.setStatus(1);
        }
        webhookMapper.insert(webhook);
        return webhook;
    }

    @Override
    public Webhook update(Long id, Webhook webhook) {
        webhook.setId(id);
        webhookMapper.updateById(webhook);
        return webhookMapper.selectById(id);
    }

    @Override
    public void delete(Long id) {
        webhookMapper.deleteById(id);
    }
}
