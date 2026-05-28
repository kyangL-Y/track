package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Webhook;

public interface WebhookService {
    IPage<Webhook> list(Page<Webhook> page, String keyword);
    Webhook getById(Long id);
    Webhook create(Webhook webhook);
    Webhook update(Long id, Webhook webhook);
    void delete(Long id);
}
