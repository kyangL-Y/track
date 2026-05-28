package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.dto.DocumentDTO;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.entity.KbDocumentTemplate;
import com.projectpilot.mapper.KbDocumentTemplateMapper;
import com.projectpilot.service.DocumentTemplateService;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.security.AdminAccessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 文档模板服务实现
 * 支持快速创建标准文档
 */
@Slf4j
@Service
public class DocumentTemplateServiceImpl implements DocumentTemplateService {

    @Autowired
    private KbDocumentTemplateMapper templateMapper;

    @Autowired
    private KnowledgeService knowledgeService;

    @Autowired
    private AdminAccessService adminAccessService;

    @Override
    public List<KbDocumentTemplate> getPublicTemplates() {
        LambdaQueryWrapper<KbDocumentTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentTemplate::getIsPublic, true)
               .orderByDesc(KbDocumentTemplate::getUsageCount);
        return templateMapper.selectList(wrapper);
    }

    @Override
    public List<KbDocumentTemplate> getTemplatesByCategory(String category) {
        LambdaQueryWrapper<KbDocumentTemplate> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(KbDocumentTemplate::getCategory, category)
               .eq(KbDocumentTemplate::getIsPublic, true)
               .orderByDesc(KbDocumentTemplate::getUsageCount);
        return templateMapper.selectList(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public KbDocumentTemplate createTemplate(String name, String description, String category,
                                              String content, Long creatorId, Boolean isPublic) {
        KbDocumentTemplate template = new KbDocumentTemplate();
        template.setName(name);
        template.setDescription(description);
        template.setCategory(category);
        template.setContent(content);
        template.setCreatorId(creatorId);
        template.setIsPublic(isPublic != null ? isPublic : true);
        template.setUsageCount(0);

        templateMapper.insert(template);

        log.info("创建文档模板: name={}, category={}, creatorId={}",
                name, category, creatorId);
        return template;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDocumentFromTemplate(Long templateId, Long spaceId, Long userId, String title) {
        // 获取模板
        KbDocumentTemplate template = templateMapper.selectById(templateId);
        if (template == null) {
            throw new RuntimeException("模板不存在");
        }
        knowledgeService.requireAccessibleSpace(spaceId, userId);

        // 创建文档
        DocumentDTO dto = new DocumentDTO();
        dto.setSpaceId(spaceId);
        dto.setParentId(0L);
        dto.setTitle(title != null ? title : template.getName());
        dto.setContent(template.getContent());

        KbDocument document = knowledgeService.createDocument(dto, userId);

        // 增加模板使用次数
        template.setUsageCount(template.getUsageCount() + 1);
        templateMapper.updateById(template);

        log.info("从模板创建文档: templateId={}, documentId={}, userId={}",
                templateId, document.getId(), userId);
        return document.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTemplate(Long templateId, Long userId) {
        KbDocumentTemplate template = templateMapper.selectById(templateId);
        if (template == null) {
            return false;
        }
        if (!adminAccessService.hasGlobalAccess(userId) && !template.getCreatorId().equals(userId)) {
            throw new RuntimeException("无权删除模板");
        }
        int result = templateMapper.deleteById(templateId);

        log.info("删除模板: templateId={}, result={}", templateId, result);
        return result > 0;
    }
}
