package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Task;
import com.projectpilot.vo.TaskStatsVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Mapper
public interface TaskMapper extends BaseMapper<Task> {

    @Select("SELECT " +
            "COUNT(*) as total, " +
            "SUM(CASE WHEN status = 'todo' THEN 1 ELSE 0 END) as todoCount, " +
            "SUM(CASE WHEN status = 'in_progress' THEN 1 ELSE 0 END) as inProgressCount, " +
            "SUM(CASE WHEN status = 'in_review' THEN 1 ELSE 0 END) as inReviewCount, " +
            "SUM(CASE WHEN status = 'done' THEN 1 ELSE 0 END) as doneCount " +
            "FROM tasks WHERE project_id = #{projectId} AND deleted = 0")
    TaskStatsVO selectProjectTaskStats(@Param("projectId") Long projectId);

    @Select("SELECT COUNT(*) FROM tasks " +
            "WHERE project_id = #{projectId} AND deleted = 0 " +
            "AND due_date IS NOT NULL AND due_date < #{today} " +
            "AND status <> 'done'")
    Long countOverdueTasks(@Param("projectId") Long projectId, @Param("today") LocalDate today);

    @Select("SELECT COUNT(*) FROM tasks " +
            "WHERE project_id = #{projectId} AND deleted = 0 " +
            "AND due_date IS NOT NULL AND due_date >= #{startDate} AND due_date <= #{endDate} " +
            "AND status <> 'done'")
    Long countDueBetweenTasks(
            @Param("projectId") Long projectId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Select("SELECT COUNT(*) FROM tasks " +
            "WHERE project_id = #{projectId} AND deleted = 0 " +
            "AND priority IN ('P0', 'P1') AND status <> 'done'")
    Long countHighPriorityOpenTasks(@Param("projectId") Long projectId);

    /**
     * 查询项目最近更新的任务（用于活动流）
     */
    @Select("SELECT * FROM tasks " +
            "WHERE project_id = #{projectId} AND deleted = 0 " +
            "ORDER BY updated_at DESC " +
            "LIMIT #{limit}")
    List<Task> selectRecentUpdatedTasks(@Param("projectId") Long projectId,
                                        @Param("limit") int limit);

    @Select("SELECT * FROM tasks " +
            "WHERE deleted = 0 AND status <> 'done' " +
            "AND due_date IS NOT NULL AND due_date = #{targetDate} " +
            "AND assignee_id IS NOT NULL")
    List<Task> selectTasksDueOn(@Param("targetDate") LocalDate targetDate);

    @Select("SELECT * FROM tasks " +
            "WHERE deleted = 0 AND status <> 'done' " +
            "AND due_date IS NOT NULL AND due_date < #{today} " +
            "AND assignee_id IS NOT NULL")
    List<Task> selectOverdueTasks(@Param("today") LocalDate today);

    // Batch: all projects' task stats in one query (eliminates N+1)
    @Select("SELECT project_id AS projectId, COUNT(*) AS total, " +
            "SUM(CASE WHEN status='done' THEN 1 ELSE 0 END) AS doneCount " +
            "FROM tasks WHERE deleted=0 GROUP BY project_id")
    List<Map<String, Object>> selectAllProjectTaskStats();

    // Batch: all projects' overdue task counts in one query
    @Select("SELECT project_id AS projectId, COUNT(*) AS overdueCount " +
            "FROM tasks WHERE deleted=0 AND status<>'done' " +
            "AND due_date IS NOT NULL AND due_date < #{today} GROUP BY project_id")
    List<Map<String, Object>> selectAllProjectOverdueCounts(@Param("today") LocalDate today);

    /**
     * 批量查询任务及其关联数据（解决N+1问题）
     */
    @Select("<script>" +
            "SELECT t.*, " +
            "u.username as assignee_name, u.email as assignee_email, " +
            "p.name as project_name, p.status as project_status " +
            "FROM tasks t " +
            "LEFT JOIN users u ON t.assignee_id = u.id " +
            "LEFT JOIN projects p ON t.project_id = p.id AND p.deleted = 0 " +
            "WHERE t.deleted = 0 " +
            "<if test='projectId != null'> AND t.project_id = #{projectId} </if>" +
            "<if test='status != null and status != \"\"'> AND t.status = #{status} </if>" +
            "<if test='priority != null and priority != \"\"'> AND t.priority = #{priority} </if>" +
            "<if test='type != null and type != \"\"'> AND t.type = #{type} </if>" +
            "<if test='assigneeId != null'> AND t.assignee_id = #{assigneeId} </if>" +
            "<if test='search != null and search != \"\"'> " +
            "AND (t.title LIKE CONCAT('%', #{search}, '%') OR t.description LIKE CONCAT('%', #{search}, '%')) " +
            "</if>" +
            "ORDER BY t.created_at DESC " +
            "LIMIT #{offset}, #{size}" +
            "</script>")
    List<Map<String, Object>> selectTasksWithRelations(@Param("projectId") Long projectId,
                                                       @Param("status") String status,
                                                       @Param("priority") String priority,
                                                       @Param("type") String type,
                                                       @Param("assigneeId") Long assigneeId,
                                                       @Param("search") String search,
                                                       @Param("offset") int offset,
                                                       @Param("size") int size);

    /**
     * 看板数据查询（一次获取所有状态的任务及关联信息）
     */
    @Select("SELECT t.*, " +
            "u.username as assignee_name, u.avatar as assignee_avatar, " +
            "p.name as project_name " +
            "FROM tasks t " +
            "LEFT JOIN users u ON t.assignee_id = u.id " +
            "LEFT JOIN projects p ON t.project_id = p.id AND p.deleted = 0 " +
            "WHERE t.deleted = 0 " +
            "<if test='projectId != null'> AND t.project_id = #{projectId} </if>" +
            "ORDER BY t.sort_order ASC, t.created_at DESC")
    List<Map<String, Object>> selectKanbanTasksWithRelations(@Param("projectId") Long projectId);

    /**
     * 批量查询任务评论及用户信息
     */
    @Select("SELECT tc.*, u.username as author_name, u.avatar as author_avatar " +
            "FROM task_comments tc " +
            "LEFT JOIN users u ON tc.user_id = u.id " +
            "WHERE tc.task_id = #{taskId} AND tc.deleted = 0 " +
            "ORDER BY tc.created_at ASC")
    List<Map<String, Object>> selectCommentsWithUser(@Param("taskId") Long taskId);

    /**
     * 查询团队绩效统计数据
     */
    @Select("SELECT " +
            "u.id as userId, u.username, " +
            "COUNT(t.id) as totalTasks, " +
            "SUM(CASE WHEN t.status = 'done' THEN 1 ELSE 0 END) as completedTasks, " +
            "AVG(CASE WHEN t.status = 'done' AND t.completed_at IS NOT NULL " +
            "    THEN DATEDIFF(t.completed_at, t.created_at) ELSE NULL END) as avgCompletionDays " +
            "FROM users u " +
            "LEFT JOIN tasks t ON u.id = t.assignee_id AND t.deleted = 0 " +
            "    AND DATE(t.created_at) >= #{startDate} " +
            "WHERE u.deleted = 0 " +
            "GROUP BY u.id, u.username " +
            "ORDER BY completedTasks DESC")
    List<Map<String, Object>> selectTeamPerformanceStats(@Param("startDate") LocalDate startDate);
}
