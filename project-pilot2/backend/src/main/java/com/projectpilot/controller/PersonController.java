package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Person;
import com.projectpilot.service.PersonService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 客户/联系人控制器
 */
@RestController
@RequestMapping("/api/persons")
@RequiredArgsConstructor
@Tag(name = "联系人", description = "联系人信息管理")
public class PersonController {

    private final PersonService personService;
    private final Map<Long, List<Map<String, Object>>> personActivities = new ConcurrentHashMap<>();
    private final Map<Long, List<Map<String, Object>>> personNotes = new ConcurrentHashMap<>();
    private final Map<Long, List<Map<String, Object>>> personTags = new ConcurrentHashMap<>();

    /**
     * 分页查询客户列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long organizationId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Person> pageParam = new Page<>(page, perPage);
        return Result.success(personService.getPersonList(pageParam, search, organizationId, userId));
    }

    @GetMapping("/search")
    public Result<?> search(
            @RequestParam(required = false) String keyword,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Page<Person> pageParam = new Page<>(1, 20);
        return Result.success(personService.getPersonList(pageParam, keyword, null, userId).getRecords());
    }

    /**
     * 获取客户详情
     */
    @GetMapping("/{id}")
    public Result<Person> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(personService.getPersonById(id, userId));
    }

    /**
     * 创建客户
     */
    @PostMapping
    public Result<Person> create(
            @RequestBody Person person,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(personService.createPerson(person, userId));
    }

    /**
     * 更新客户
     */
    @PutMapping("/{id}")
    public Result<Person> update(
            @PathVariable Long id,
            @RequestBody Person person,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(personService.updatePerson(id, person, userId));
    }

    /**
     * 删除客户
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.deletePerson(id, userId);
        return Result.success();
    }

    /**
     * 批量删除客户
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.deletePersons(ids, userId);
        return Result.success();
    }

    /**
     * 获取客户活动记录
     */
    @GetMapping("/{id}/activities")
    public Result<List<Map<String, Object>>> activities(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);
        List<Map<String, Object>> items = personActivities.getOrDefault(id, Collections.emptyList());
        return Result.success(items);
    }

    /**
     * 添加客户活动
     */
    @PostMapping("/{id}/activities")
    public Result<Map<String, Object>> addActivity(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        Map<String, Object> activity = new HashMap<>();
        activity.put("id", System.currentTimeMillis());
        activity.put("personId", id);
        activity.put("type", params.get("type"));
        activity.put("title", params.get("title"));
        activity.put("comment", params.get("comment"));
        activity.put("scheduleFrom", params.get("scheduleFrom"));
        activity.put("scheduleTo", params.get("scheduleTo"));
        activity.put("location", params.get("location"));
        activity.put("createdAt", LocalDateTime.now());
        activity.put("userId", userId);

        personActivities.computeIfAbsent(id, key -> new CopyOnWriteArrayList<>()).add(0, activity);
        return Result.success(activity);
    }

    /**
     * 编辑客户活动
     */
    @PutMapping("/{id}/activities/{activityId}")
    public Result<Map<String, Object>> updateActivity(
            @PathVariable Long id,
            @PathVariable Long activityId,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        List<Map<String, Object>> items = personActivities.getOrDefault(id, new CopyOnWriteArrayList<>());
        for (Map<String, Object> activity : items) {
            Long currentId = toLong(activity.get("id"));
            if (currentId != null && currentId.equals(activityId)) {
                if (params.containsKey("type")) {
                    activity.put("type", params.get("type"));
                }
                if (params.containsKey("title")) {
                    activity.put("title", params.get("title"));
                }
                if (params.containsKey("comment")) {
                    activity.put("comment", params.get("comment"));
                }
                if (params.containsKey("scheduleFrom")) {
                    activity.put("scheduleFrom", params.get("scheduleFrom"));
                }
                if (params.containsKey("scheduleTo")) {
                    activity.put("scheduleTo", params.get("scheduleTo"));
                }
                if (params.containsKey("location")) {
                    activity.put("location", params.get("location"));
                }
                activity.put("updatedAt", LocalDateTime.now());
                return Result.success(activity);
            }
        }

        throw new RuntimeException("活动不存在");
    }

    /**
     * 删除客户活动
     */
    @DeleteMapping("/{id}/activities/{activityId}")
    public Result<Void> deleteActivity(
            @PathVariable Long id,
            @PathVariable Long activityId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        List<Map<String, Object>> items = personActivities.getOrDefault(id, new ArrayList<>());
        items.removeIf(activity -> {
            Long currentId = toLong(activity.get("id"));
            return currentId != null && currentId.equals(activityId);
        });
        return Result.success();
    }

    /**
     * 获取客户备注
     */
    @GetMapping("/{id}/notes")
    public Result<List<Map<String, Object>>> notes(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);
        List<Map<String, Object>> items = personNotes.getOrDefault(id, Collections.emptyList());
        return Result.success(items);
    }

    /**
     * 添加客户备注
     */
    @PostMapping("/{id}/notes")
    public Result<Map<String, Object>> addNote(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        Map<String, Object> note = new HashMap<>();
        note.put("id", System.currentTimeMillis());
        note.put("personId", id);
        note.put("content", params.get("content"));
        note.put("createdAt", LocalDateTime.now());
        note.put("userId", userId);

        personNotes.computeIfAbsent(id, key -> new CopyOnWriteArrayList<>()).add(0, note);
        return Result.success(note);
    }

    /**
     * 编辑客户备注
     */
    @PutMapping("/{id}/notes/{noteId}")
    public Result<Map<String, Object>> updateNote(
            @PathVariable Long id,
            @PathVariable Long noteId,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        List<Map<String, Object>> items = personNotes.getOrDefault(id, new CopyOnWriteArrayList<>());
        for (Map<String, Object> note : items) {
            Long currentId = toLong(note.get("id"));
            if (currentId != null && currentId.equals(noteId)) {
                if (params.containsKey("content")) {
                    note.put("content", params.get("content"));
                }
                note.put("updatedAt", LocalDateTime.now());
                return Result.success(note);
            }
        }

        throw new RuntimeException("备注不存在");
    }

    /**
     * 删除客户备注
     */
    @DeleteMapping("/{id}/notes/{noteId}")
    public Result<Void> deleteNote(
            @PathVariable Long id,
            @PathVariable Long noteId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        List<Map<String, Object>> items = personNotes.getOrDefault(id, new ArrayList<>());
        items.removeIf(note -> {
            Long currentId = toLong(note.get("id"));
            return currentId != null && currentId.equals(noteId);
        });
        return Result.success();
    }

    /**
     * 获取客户标签
     */
    @GetMapping("/{id}/tags")
    public Result<List<Map<String, Object>>> tags(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);
        List<Map<String, Object>> items = personTags.getOrDefault(id, Collections.emptyList());
        return Result.success(items);
    }

    /**
     * 添加客户标签
     */
    @PostMapping("/{id}/tags")
    public Result<Map<String, Object>> addTag(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        Map<String, Object> tag = new HashMap<>();
        tag.put("id", params.getOrDefault("id", System.currentTimeMillis()));
        tag.put("name", params.getOrDefault("name", "未命名标签"));
        tag.put("color", params.getOrDefault("color", "#3B82F6"));

        personTags.computeIfAbsent(id, key -> new CopyOnWriteArrayList<>()).add(0, tag);
        return Result.success(tag);
    }

    /**
     * 删除客户标签
     */
    @DeleteMapping("/{id}/tags/{tagId}")
    public Result<Void> removeTag(
            @PathVariable Long id,
            @PathVariable Long tagId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        personService.getPersonById(id, userId);

        List<Map<String, Object>> tags = personTags.getOrDefault(id, new ArrayList<>());
        tags.removeIf(tag -> {
            Object value = tag.get("id");
            if (value == null) {
                return false;
            }
            try {
                return Long.parseLong(String.valueOf(value)) == tagId;
            } catch (NumberFormatException ignored) {
                return false;
            }
        });

        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
