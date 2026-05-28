package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.TaskDTO;
import com.projectpilot.entity.Task;
import com.projectpilot.entity.TaskComment;
import com.projectpilot.entity.TaskLabel;
import com.projectpilot.entity.TaskLog;
import com.projectpilot.vo.TaskStatsVO;

import java.util.List;
import java.util.Map;

/**
 * 任务服务接口
 */
public interface TaskService {

    IPage<Task> getTaskList(Page<Task> page, Long projectId, Long clientId, String clientName,
                            String status, String priority, String type, Long assigneeId,
                            String search, Long userId);

    Task getTaskById(Long id, Long userId);

    Task createTask(TaskDTO dto, Long userId);

    Task updateTask(Long id, TaskDTO dto, Long userId);

    void deleteTask(Long id, Long userId);

    void deleteTasks(List<Long> ids, Long userId);

    Map<String, List<Task>> getKanbanData(Long projectId, Long clientId, String clientName, Long userId);

    Task moveTask(Long id, String status, Integer sortOrder, Long userId);

    List<Task> getSubtasks(Long parentTaskId, Long userId);

    List<TaskComment> getComments(Long taskId, Long userId);

    TaskComment addComment(Long taskId, Long userId, String content);

    List<TaskLog> getLogs(Long taskId, Long userId);

    List<TaskLabel> getLabels(Long projectId, Long userId);

    TaskLabel createLabel(TaskLabel label, Long userId);

    TaskStatsVO getTaskStats(Long projectId, Long userId);
}
