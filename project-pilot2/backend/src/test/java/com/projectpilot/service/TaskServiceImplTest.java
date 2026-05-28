package com.projectpilot.service;

import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.TaskDTO;
import com.projectpilot.entity.*;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.*;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.impl.TaskServiceImpl;
import com.projectpilot.vo.TaskStatsVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock private TaskMapper taskMapper;
    @Mock private TaskCommentMapper taskCommentMapper;
    @Mock private TaskLogMapper taskLogMapper;
    @Mock private TaskLabelMapper taskLabelMapper;
    @Mock private TaskLabelRelationMapper taskLabelRelationMapper;
    @Mock private UserMapper userMapper;
    @Mock private ProjectMapper projectMapper;
    @Mock private AdminAccessService adminAccessService;
    @InjectMocks private TaskServiceImpl taskService;

    private Project mockProject(Long userId) {
        Project p = new Project();
        p.setId(1L);
        p.setCreatorUserId(userId);
        p.setName("Test Project");
        return p;
    }

    private Task mockTask() {
        Task t = new Task();
        t.setId(10L);
        t.setTitle("Test Task");
        t.setStatus("todo");
        t.setPriority("P2");
        t.setProjectId(1L);
        t.setReporterId(1L);
        return t;
    }

    @Test
    void getTaskById_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskCommentMapper.selectCount(any())).thenReturn(0L);
        when(taskMapper.selectCount(any())).thenReturn(0L);
        when(taskLabelRelationMapper.selectList(any())).thenReturn(List.of());

        Task result = taskService.getTaskById(10L, 1L);
        assertEquals("Test Task", result.getTitle());
    }

    @Test
    void getTaskById_notFound() {
        when(taskMapper.selectById(99L)).thenReturn(null);
        assertThrows(RuntimeException.class, () -> taskService.getTaskById(99L, 1L));
    }

    @Test
    void getTaskById_forbidden() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(999L)); // different user

        assertThrows(BusinessException.class, () -> taskService.getTaskById(10L, 1L));
    }

    @Test
    void createTask_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskMapper.insert(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(10L);
            return 1;
        });
        when(taskLogMapper.insert(any())).thenReturn(1);
        // getTaskById chain
        Task saved = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(saved);
        when(taskCommentMapper.selectCount(any())).thenReturn(0L);
        when(taskMapper.selectCount(any())).thenReturn(0L);
        when(taskLabelRelationMapper.selectList(any())).thenReturn(List.of());

        TaskDTO dto = new TaskDTO();
        dto.setTitle("New Task");
        dto.setProjectId(1L);

        Task result = taskService.createTask(dto, 1L);
        assertNotNull(result);
        verify(taskMapper).insert(any(Task.class));
    }

    @Test
    void createTask_defaultValues() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskMapper.insert(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(10L);
            assertEquals("todo", t.getStatus());
            assertEquals("P2", t.getPriority());
            assertEquals("task", t.getType());
            assertEquals(1L, t.getReporterId());
            return 1;
        });
        when(taskLogMapper.insert(any())).thenReturn(1);
        Task saved = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(saved);
        when(taskCommentMapper.selectCount(any())).thenReturn(0L);
        when(taskMapper.selectCount(any())).thenReturn(0L);
        when(taskLabelRelationMapper.selectList(any())).thenReturn(List.of());

        TaskDTO dto = new TaskDTO();
        dto.setTitle("Task");
        dto.setProjectId(1L);

        taskService.createTask(dto, 1L);
    }

    @Test
    void deleteTask_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskMapper.deleteById(10L)).thenReturn(1);

        assertDoesNotThrow(() -> taskService.deleteTask(10L, 1L));
        verify(taskMapper).deleteById(10L);
    }

    @Test
    void deleteTask_forbidden() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(999L));

        assertThrows(BusinessException.class, () -> taskService.deleteTask(10L, 1L));
    }

    @Test
    void moveTask_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskMapper.updateById(any())).thenReturn(1);

        Task result = taskService.moveTask(10L, "in_progress", 5, 1L);
        assertEquals("in_progress", result.getStatus());
        assertEquals(5, result.getSortOrder());
    }

    @Test
    void getTaskStats_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        TaskStatsVO stats = new TaskStatsVO();
        stats.setTotal(10);
        stats.setDoneCount(5);
        stats.setTodoCount(3);
        stats.setInProgressCount(2);
        stats.setInReviewCount(0);
        when(taskMapper.selectProjectTaskStats(1L)).thenReturn(stats);

        TaskStatsVO result = taskService.getTaskStats(1L, 1L);
        assertEquals(10, result.getTotal());
        assertEquals(5, result.getDoneCount());
    }

    @Test
    void getTaskStats_nullReturnsDefault() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskMapper.selectProjectTaskStats(1L)).thenReturn(null);

        TaskStatsVO result = taskService.getTaskStats(1L, 1L);
        assertEquals(0, result.getTotal());
    }

    @Test
    void addComment_success() {
        when(adminAccessService.hasGlobalAccess(any())).thenReturn(false);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(projectMapper.selectById(1L)).thenReturn(mockProject(1L));
        when(taskCommentMapper.insert(any())).thenReturn(1);
        when(taskLogMapper.insert(any())).thenReturn(1);
        User user = new User();
        user.setNickname("Tester");
        when(userMapper.selectById(1L)).thenReturn(user);

        TaskComment result = taskService.addComment(10L, 1L, "Hello");
        assertEquals("Hello", result.getContent());
        assertEquals("Tester", result.getUserName());
    }

    @Test
    void getTaskById_allowsAdminToAccessOtherUsersProjectTask() {
        when(adminAccessService.hasGlobalAccess(7L)).thenReturn(true);
        Task task = mockTask();
        when(taskMapper.selectById(10L)).thenReturn(task);
        when(taskCommentMapper.selectCount(any())).thenReturn(0L);
        when(taskMapper.selectCount(any())).thenReturn(0L);
        when(taskLabelRelationMapper.selectList(any())).thenReturn(List.of());

        Task result = taskService.getTaskById(10L, 7L);
        assertEquals("Test Task", result.getTitle());
    }
}
