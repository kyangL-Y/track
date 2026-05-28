package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.projectpilot.entity.Tag;

import java.util.List;

/**
 * 标签服务接口
 */
public interface TagService extends IService<Tag> {

    /**
     * 分页查询标签
     */
    IPage<Tag> getTags(Integer page, Integer size, String keyword);

    /**
     * 获取所有标签
     */
    List<Tag> getAllTags();

    /**
     * 创建标签
     */
    Tag createTag(Tag tag);

    /**
     * 更新标签
     */
    Tag updateTag(Long id, Tag tag);

    /**
     * 删除标签
     */
    boolean deleteTag(Long id);
}
