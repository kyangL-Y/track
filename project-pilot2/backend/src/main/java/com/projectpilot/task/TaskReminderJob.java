package com.projectpilot.task;

import com.projectpilot.entity.Task;
import com.projectpilot.mapper.NotificationMapper;
import com.projectpilot.mapper.TaskMapper;
import com.projectpilot.service.SmartNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskReminderJob {

    private final TaskMapper taskMapper;
    private final NotificationMapper notificationMapper;
    private final SmartNotificationService notificationService;

    /**
     * 每天早上9点扫描任务到期提醒
     * 规则：今天到期、明天到期、3天内到期、已逾期
     */
    @Scheduled(cron = "0 0 9 * * ?")
    public void sendTaskReminders() {
        log.info("开始扫描任务到期提醒...");
        LocalDate today = LocalDate.now();

        // 已逾期
        List<Task> overdue = taskMapper.selectOverdueTasks(today);
        for (Task t : overdue) {
            notify(t, "task_overdue", "任务已逾期",
                    "任务「" + t.getTitle() + "」已逾期，截止日期：" + t.getDueDate());
        }

        // 今天到期
        List<Task> dueToday = taskMapper.selectTasksDueOn(today);
        for (Task t : dueToday) {
            notify(t, "task_due_today", "任务今天到期",
                    "任务「" + t.getTitle() + "」今天到期，请尽快完成");
        }

        // 明天到期
        List<Task> dueTomorrow = taskMapper.selectTasksDueOn(today.plusDays(1));
        for (Task t : dueTomorrow) {
            notify(t, "task_due_soon", "任务明天到期",
                    "任务「" + t.getTitle() + "」将于明天到期");
        }

        // 3天内到期
        List<Task> due3Days = taskMapper.selectTasksDueOn(today.plusDays(3));
        for (Task t : due3Days) {
            notify(t, "task_due_soon", "任务即将到期",
                    "任务「" + t.getTitle() + "」将于3天后到期");
        }

        log.info("任务提醒扫描完成: 逾期={}, 今天={}, 明天={}, 3天={}",
                overdue.size(), dueToday.size(), dueTomorrow.size(), due3Days.size());
    }

    private void notify(Task task, String type, String title, String content) {
        if (task == null || task.getId() == null || task.getAssigneeId() == null) {
            return;
        }
        try {
            int unreadDuplicates = notificationMapper.countUnreadTaskReminder(
                    task.getAssigneeId(),
                    type,
                    task.getId()
            );
            if (unreadDuplicates > 0) {
                log.debug("跳过重复任务提醒: taskId={}, assigneeId={}, type={}, unreadDuplicates={}",
                        task.getId(), task.getAssigneeId(), type, unreadDuplicates);
                return;
            }
            notificationService.sendNotification(
                    task.getAssigneeId(), type, title, content,
                    Map.of("taskId", task.getId(), "dueDate", task.getDueDate().toString()));
        } catch (Exception e) {
            log.warn("发送任务提醒失败: taskId={}, error={}", task.getId(), e.getMessage());
        }
    }
}
