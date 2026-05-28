package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Tag;
import com.projectpilot.service.TagService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 标签管理控制器
 */
@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
@io.swagger.v3.oas.annotations.tags.Tag(name = "标签", description = "标签管理")
public class TagController {

    private final TagService tagService;

    /**
     * 分页查询标签列表
     */
    @GetMapping
    public Result<?> getTags(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        IPage<Tag> pageResult = tagService.getTags(page, size, keyword);

        Map<String, Object> data = new HashMap<>();
        data.put("total", pageResult.getTotal());
        data.put("list", pageResult.getRecords());

        return Result.success(data);
    }

    /**
     * 获取所有标签（用于下拉选择）
     */
    @GetMapping("/all")
    public Result<?> getAllTags() {
        List<Tag> tags = tagService.getAllTags();
        return Result.success(tags);
    }

    /**
     * 获取单个标签
     */
    @GetMapping("/{id}")
    public Result<?> getTag(@PathVariable Long id) {
        Tag tag = tagService.getById(id);
        if (tag == null) {
            return Result.error("标签不存在");
        }
        return Result.success(tag);
    }

    /**
     * 创建标签
     */
    @PostMapping
    public Result<?> createTag(@RequestBody Tag tag) {
        Tag created = tagService.createTag(tag);
        return Result.success(created);
    }

    /**
     * 更新标签
     */
    @PutMapping("/{id}")
    public Result<?> updateTag(@PathVariable Long id, @RequestBody Tag tag) {
        Tag updated = tagService.updateTag(id, tag);
        return Result.success(updated);
    }

    /**
     * 删除标签
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteTag(@PathVariable Long id) {
        tagService.deleteTag(id);
        return Result.success();
    }
}
