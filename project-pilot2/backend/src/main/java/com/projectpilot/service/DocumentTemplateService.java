package com.projectpilot.service;

import com.projectpilot.entity.KbDocumentTemplate;

import java.util.List;

/**
 * 文档模板服务接口
 * 支持快速创建标准文档
 */
public interface DocumentTemplateService {

    /**
     * 获取所有公开模板
     */
    List<KbDocumentTemplate> getPublicTemplates();

    /**
     * 根据分类获取模板
     */
    List<KbDocumentTemplate> getTemplatesByCategory(String category);

    /**
     * 创建模板
     */
    KbDocumentTemplate createTemplate(String name, String description, String category,
                                       String content, Long creatorId, Boolean isPublic);

    /**
     * 从模板创建文档
     */
    Long createDocumentFromTemplate(Long templateId, Long spaceId, Long userId, String title);

    /**
     * 删除模板
     */
    boolean deleteTemplate(Long templateId, Long userId);
}
