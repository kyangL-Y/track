package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.Tag;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.TagMapper;
import com.projectpilot.service.TagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 标签服务实现
 */
@Service
public class TagServiceImpl extends ServiceImpl<TagMapper, Tag> implements TagService {

    @Override
    public IPage<Tag> getTags(Integer page, Integer size, String keyword) {
        LambdaQueryWrapper<Tag> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.like(Tag::getName, keyword);
        }

        wrapper.orderByDesc(Tag::getCreatedAt);

        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public List<Tag> getAllTags() {
        return lambdaQuery()
                .orderByDesc(Tag::getCreatedAt)
                .list();
    }

    @Override
    @Transactional
    public Tag createTag(Tag tag) {
        // 检查标签名是否存在
        Tag existing = lambdaQuery()
                .eq(Tag::getName, tag.getName())
                .one();
        if (existing != null) {
            throw new BusinessException("标签名已存在");
        }

        // 默认颜色
        if (!StringUtils.hasText(tag.getColor())) {
            tag.setColor("#3B82F6");
        }

        save(tag);
        return tag;
    }

    @Override
    @Transactional
    public Tag updateTag(Long id, Tag tag) {
        Tag existing = getById(id);
        if (existing == null) {
            throw new BusinessException("标签不存在");
        }

        // 检查标签名是否被其他标签使用
        if (StringUtils.hasText(tag.getName()) && !tag.getName().equals(existing.getName())) {
            Tag other = lambdaQuery()
                    .eq(Tag::getName, tag.getName())
                    .one();
            if (other != null) {
                throw new BusinessException("标签名已存在");
            }
            existing.setName(tag.getName());
        }

        if (StringUtils.hasText(tag.getColor())) {
            existing.setColor(tag.getColor());
        }

        updateById(existing);
        return existing;
    }

    @Override
    @Transactional
    public boolean deleteTag(Long id) {
        Tag existing = getById(id);
        if (existing == null) {
            throw new BusinessException("标签不存在");
        }

        return removeById(id);
    }
}
