package com.projectpilot.security;

import com.projectpilot.entity.Role;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CustomUserDetailsServiceTest {

    @Test
    void shouldGrantAdminOnlyWhenRolePermissionTypeIsAll() {
        UserMapper userMapper = mock(UserMapper.class);
        RoleMapper roleMapper = mock(RoleMapper.class);

        User user = new User();
        user.setId(1L);
        user.setUsername("someone");
        user.setPassword("hashed");
        user.setRoleId(10L);

        Role role = new Role();
        role.setId(10L);
        role.setPermissionType("all");

        when(userMapper.findByUsername("someone")).thenReturn(user);
        when(roleMapper.selectById(10L)).thenReturn(role);

        CustomUserDetailsService service = new CustomUserDetailsService(userMapper, roleMapper);
        UserDetails details = service.loadUserByUsername("someone");

        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void shouldNotGrantAdminWhenRoleIsMissingOrNotAll() {
        UserMapper userMapper = mock(UserMapper.class);
        RoleMapper roleMapper = mock(RoleMapper.class);

        User user = new User();
        user.setId(1L);
        user.setUsername("admin");
        user.setPassword("hashed");
        user.setRoleId(null);
        user.setIsSuperAdmin(0);

        when(userMapper.findByUsername("admin")).thenReturn(user);

        CustomUserDetailsService service = new CustomUserDetailsService(userMapper, roleMapper);
        UserDetails details = service.loadUserByUsername("admin");

        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
        assertFalse(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        verify(roleMapper, never()).selectById(any());
    }

    @Test
    void shouldGrantSuperAdminWhenFlagIsSet() {
        UserMapper userMapper = mock(UserMapper.class);
        RoleMapper roleMapper = mock(RoleMapper.class);

        User user = new User();
        user.setId(1L);
        user.setUsername("root");
        user.setPassword("hashed");
        user.setRoleId(null);
        user.setIsSuperAdmin(1);

        when(userMapper.findByUsername("root")).thenReturn(user);

        CustomUserDetailsService service = new CustomUserDetailsService(userMapper, roleMapper);
        UserDetails details = service.loadUserByUsername("root");

        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN")));
        assertTrue(details.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        verify(roleMapper, never()).selectById(any());
    }
}
