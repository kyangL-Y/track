package com.projectpilot.security;

import com.projectpilot.entity.Role;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAccessServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private RoleMapper roleMapper;

    @InjectMocks
    private AdminAccessService adminAccessService;

    @Test
    void shouldReturnTrueForSuperAdmin() {
        User user = new User();
        user.setId(1L);
        user.setIsSuperAdmin(1);
        when(userMapper.selectById(1L)).thenReturn(user);

        assertTrue(adminAccessService.hasGlobalAccess(1L));
    }

    @Test
    void shouldReturnTrueForRoleWithAllPermissionType() {
        User user = new User();
        user.setId(2L);
        user.setRoleId(9L);
        user.setIsSuperAdmin(0);
        Role role = new Role();
        role.setId(9L);
        role.setPermissionType("all");
        when(userMapper.selectById(2L)).thenReturn(user);
        when(roleMapper.selectById(9L)).thenReturn(role);

        assertTrue(adminAccessService.hasGlobalAccess(2L));
    }

    @Test
    void shouldReturnFalseForNormalUser() {
        User user = new User();
        user.setId(3L);
        user.setRoleId(10L);
        user.setIsSuperAdmin(0);
        Role role = new Role();
        role.setId(10L);
        role.setPermissionType("custom");
        when(userMapper.selectById(3L)).thenReturn(user);
        when(roleMapper.selectById(10L)).thenReturn(role);

        assertFalse(adminAccessService.hasGlobalAccess(3L));
    }
}
