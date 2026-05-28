package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Activity;
import com.projectpilot.mapper.ActivityMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ActivityService;
import com.projectpilot.service.SmartTableDataSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 活动服务实现
 */
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private final ActivityMapper activityMapper;
    private final AdminAccessService adminAccessService;
    private final SmartTableDataSyncService dataSyncService;

    @Override
    public IPage<Activity> getActivityList(
            Page<Activity> page,
            String search,
            String type,
            String sort,
            String order,
            Long userId
    ) {
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Activity::getTitle, search)
                   .or()
                   .like(Activity::getComment, search);
        }

        if (StringUtils.hasText(type)) {
            wrapper.eq(Activity::getType, type);
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Activity::getUserId, userId);
        }

        boolean asc = "asc".equalsIgnoreCase(order);
        if ("schedule_from".equalsIgnoreCase(sort) || "scheduleFrom".equalsIgnoreCase(sort)) {
            wrapper.orderBy(true, asc, Activity::getScheduleFrom);
            wrapper.orderByDesc(Activity::getCreatedAt);
        } else {
            wrapper.orderBy(true, asc, Activity::getCreatedAt);
        }

        return activityMapper.selectPage(page, wrapper);
    }

    @Override
    public List<Activity> getCalendarActivities(LocalDateTime startDate, LocalDateTime endDate, Long userId) {
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();

        if (startDate != null) {
            wrapper.ge(Activity::getScheduleFrom, startDate);
        }

        if (endDate != null) {
            wrapper.le(Activity::getScheduleTo, endDate);
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Activity::getUserId, userId);
        }

        wrapper.orderByAsc(Activity::getScheduleFrom);

        return activityMapper.selectList(wrapper);
    }

    @Override
    public Activity getActivityById(Long id, Long userId) {
        return requireAccessibleActivity(id, userId);
    }

    @Override
    public Activity createActivity(Activity activity, Long userId) {
        activity.setUserId(userId);
        activityMapper.insert(activity);
        dataSyncService.syncActivity(activity);
        return activity;
    }

    @Override
    public Activity updateActivity(Long id, Activity activity, Long userId) {
        Activity existing = requireAccessibleActivity(id, userId);
        activity.setId(id);
        activity.setUserId(existing.getUserId());
        activityMapper.updateById(activity);
        Activity updated = requireAccessibleActivity(id, userId);
        dataSyncService.syncActivity(updated);
        return updated;
    }

    @Override
    public Activity updateActivityStatus(Long id, Boolean isDone, Long userId) {
        Activity activity = requireAccessibleActivity(id, userId);
        activity.setIsDone(isDone);
        activityMapper.updateById(activity);
        dataSyncService.syncActivity(activity);
        return activity;
    }

    @Override
    public void deleteActivity(Long id, Long userId) {
        requireAccessibleActivity(id, userId);
        activityMapper.deleteById(id);
        dataSyncService.removeSourceRecord("activities", id);
    }

    @Override
    public void deleteActivities(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> normalizedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            normalizedIds.forEach(id -> requireAccessibleActivity(id, userId));
            activityMapper.deleteBatchIds(normalizedIds);
            normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("activities", id));
            return;
        }
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Activity::getId, normalizedIds).eq(Activity::getUserId, userId);
        Long ownedCount = activityMapper.selectCount(wrapper);
        if (ownedCount == null || ownedCount.intValue() != normalizedIds.size()) {
            throw new RuntimeException("存在无权限删除的活动");
        }
        activityMapper.deleteBatchIds(normalizedIds);
        normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("activities", id));
    }

    private Activity requireAccessibleActivity(Long id, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            Activity activity = activityMapper.selectById(id);
            if (activity == null) {
                throw new RuntimeException("活动不存在或无权限访问");
            }
            return activity;
        }
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getId, id).eq(Activity::getUserId, userId);
        Activity activity = activityMapper.selectOne(wrapper);
        if (activity == null) {
            throw new RuntimeException("活动不存在或无权限访问");
        }
        return activity;
    }
}
