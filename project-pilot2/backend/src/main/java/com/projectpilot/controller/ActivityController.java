package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Activity;
import com.projectpilot.service.ActivityService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 活动控制器
 */
@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
@Tag(name = "活动管理", description = "销售活动记录与管理")
public class ActivityController {

    private final ActivityService activityService;

    /**
     * 分页查询活动列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "created_at") String sort,
            @RequestParam(defaultValue = "desc") String order,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Activity> pageParam = new Page<>(page, size);
        return Result.success(activityService.getActivityList(pageParam, search, type, sort, order, userId));
    }

    /**
     * 获取日历视图活动
     */
    @GetMapping("/calendar")
    public Result<?> calendar(
            @RequestParam String startDate,
            @RequestParam String endDate,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        // Parse date strings (format: M/d/yyyy or yyyy-MM-dd)
        LocalDateTime start = parseDate(startDate);
        LocalDateTime end = parseDate(endDate);
        if (end != null) {
            end = end.plusDays(1).minusSeconds(1); // Include the whole end day
        }
        List<Activity> activities = activityService.getCalendarActivities(start, end, userId);

        // 转换为日历事件格式
        List<Map<String, Object>> events = activities.stream().map(activity -> {
            Map<String, Object> event = new HashMap<>();
            event.put("id", activity.getId());
            event.put("title", activity.getTitle());
            event.put("start", activity.getScheduleFrom());
            event.put("end", activity.getScheduleTo());
            event.put("description", activity.getComment());
            event.put("type", activity.getType());
            event.put("isDone", activity.getIsDone());

            // 根据类型设置颜色
            String background = getColorByType(activity.getType());
            event.put("background", background);
            event.put("textColor", "#ffffff");

            return event;
        }).collect(Collectors.toList());

        return Result.success(events);
    }

    /**
     * 获取活动详情
     */
    @GetMapping("/{id}")
    public Result<Activity> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(activityService.getActivityById(id, userId));
    }

    /**
     * 创建活动
     */
    @PostMapping
    public Result<Activity> create(
            @RequestBody Activity activity,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(activityService.createActivity(activity, userId));
    }

    /**
     * 更新活动
     */
    @PutMapping("/{id}")
    public Result<Activity> update(
            @PathVariable Long id,
            @RequestBody Activity activity,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(activityService.updateActivity(id, activity, userId));
    }

    /**
     * 更新活动状态
     */
    @PutMapping("/{id}/status")
    public Result<Activity> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Boolean isDone = body.get("is_done");
        return Result.success(activityService.updateActivityStatus(id, isDone, userId));
    }

    /**
     * 删除活动
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        activityService.deleteActivity(id, userId);
        return Result.success();
    }

    /**
     * 批量删除活动
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        activityService.deleteActivities(ids, userId);
        return Result.success();
    }

    /**
     * 根据活动类型获取颜色
     */
    private String getColorByType(String type) {
        if (type == null) return "#4F46E5";

        switch (type.toLowerCase()) {
            case "call":
                return "#10B981"; // 绿色 - 电话
            case "meeting":
                return "#4F46E5"; // 紫色 - 会议
            case "lunch":
                return "#F59E0B"; // 橙色 - 午餐
            case "task":
                return "#0891B2"; // 青色 - 任务
            case "email":
                return "#EC4899"; // 粉色 - 邮件
            case "deadline":
                return "#EF4444"; // 红色 - 截止日期
            default:
                return "#6B7280"; // 灰色 - 默认
        }
    }

    /**
     * 解析日期字符串
     */
    private LocalDateTime parseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) {
            return null;
        }
        try {
            // Try M/d/yyyy format first
            if (dateStr.contains("/")) {
                String[] parts = dateStr.split("/");
                int month = Integer.parseInt(parts[0]);
                int day = Integer.parseInt(parts[1]);
                int year = Integer.parseInt(parts[2]);
                return LocalDateTime.of(year, month, day, 0, 0);
            }
            // Try yyyy-MM-dd format
            if (dateStr.contains("-")) {
                String[] parts = dateStr.split("-");
                int year = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]);
                int day = Integer.parseInt(parts[2]);
                return LocalDateTime.of(year, month, day, 0, 0);
            }
        } catch (Exception e) {
            // Return null if parsing fails
        }
        return null;
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
