package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Activity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 活动服务接口
 */
public interface ActivityService {

    /**
     * 分页查询活动列表
     */
    IPage<Activity> getActivityList(Page<Activity> page, String search, String type, String sort, String order, Long userId);

    /**
     * 获取日历视图活动
     */
    List<Activity> getCalendarActivities(LocalDateTime startDate, LocalDateTime endDate, Long userId);

    /**
     * 根据ID获取活动详情
     */
    Activity getActivityById(Long id, Long userId);

    /**
     * 创建活动
     */
    Activity createActivity(Activity activity, Long userId);

    /**
     * 更新活动
     */
    Activity updateActivity(Long id, Activity activity, Long userId);

    /**
     * 更新活动状态
     */
    Activity updateActivityStatus(Long id, Boolean isDone, Long userId);

    /**
     * 删除活动
     */
    void deleteActivity(Long id, Long userId);

    /**
     * 批量删除活动
     */
    void deleteActivities(List<Long> ids, Long userId);
}
