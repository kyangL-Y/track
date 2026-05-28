package com.projectpilot.service;

import com.projectpilot.entity.User;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.service.impl.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Spy
    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void deleteUserShouldRejectDeletingCurrentLoggedInUser() {
        doReturn(mockUser(3L, 0)).when(userService).getById(3L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.deleteUser(3L, 3L)
        );

        assertEquals("不能删除当前登录账号", exception.getMessage());
        verify(userService, never()).removeById(anyLong());
    }

    @Test
    void deleteUserShouldRejectDeletingSuperAdmin() {
        doReturn(mockUser(9L, 1)).when(userService).getById(9L);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.deleteUser(9L, 3L)
        );

        assertEquals("不能删除超级管理员账户", exception.getMessage());
        verify(userService, never()).removeById(anyLong());
    }

    @Test
    void batchDeleteUsersShouldDeleteNormalizedAllowedIds() {
        List<Long> normalizedIds = List.of(2L, 4L);
        doReturn(List.of(mockUser(2L, 0), mockUser(4L, 0))).when(userService).listByIds(normalizedIds);
        doReturn(true).when(userService).removeByIds(normalizedIds);

        boolean deleted = userService.deleteUsers(Arrays.asList(2L, 4L, 2L, null), 99L);

        assertTrue(deleted);
        verify(userService).removeByIds(normalizedIds);
    }

    @Test
    void batchDeleteUsersShouldRejectCurrentLoggedInUserInBatch() {
        List<Long> ids = List.of(2L, 3L);
        doReturn(List.of(mockUser(2L, 0), mockUser(3L, 0))).when(userService).listByIds(ids);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> userService.deleteUsers(ids, 3L)
        );

        assertEquals("不能删除当前登录账号", exception.getMessage());
        verify(userService, never()).removeByIds(any());
    }

    private User mockUser(Long id, Integer isSuperAdmin) {
        User user = new User();
        user.setId(id);
        user.setIsSuperAdmin(isSuperAdmin);
        return user;
    }
}
