package com.projectpilot.security;

import com.projectpilot.config.SecurityConfig;
import com.projectpilot.controller.RoleController;
import com.projectpilot.controller.UserController;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.web.bind.annotation.RequestMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AdminAuthorizationAnnotationTest {

    @Test
    void userControllerShouldProtectOnlyMutationsAndSensitiveReads() throws NoSuchMethodException {
        PreAuthorize classPreAuthorize = UserController.class.getAnnotation(PreAuthorize.class);
        RequestMapping requestMapping = UserController.class.getAnnotation(RequestMapping.class);

        assertNull(classPreAuthorize, "UserController 不应再使用类级别 @PreAuthorize");
        assertNotNull(requestMapping, "UserController 缺少 @RequestMapping");
        assertArrayEquals(new String[]{"/api/users"}, requestMapping.value());

        assertAdmin(UserController.class.getMethod("getUsers", Integer.class, Integer.class, String.class));
        assertAdmin(UserController.class.getMethod("getUser", Long.class));
        assertAdmin(UserController.class.getMethod("createUser", com.projectpilot.entity.User.class));
        assertAdmin(UserController.class.getMethod("updateUser", Long.class, com.projectpilot.entity.User.class));
        assertAdmin(UserController.class.getMethod("deleteUser", Long.class, Long.class));
        assertAdmin(UserController.class.getMethod("batchDeleteUsers", List.class, Long.class));
        assertAdmin(UserController.class.getMethod("updateStatus", Long.class, java.util.Map.class));
    }

    @Test
    void roleControllerShouldRequireAdminRole() {
        PreAuthorize preAuthorize = RoleController.class.getAnnotation(PreAuthorize.class);
        RequestMapping requestMapping = RoleController.class.getAnnotation(RequestMapping.class);

        assertNotNull(preAuthorize, "RoleController 缺少 @PreAuthorize");
        assertEquals("hasRole('ADMIN')", preAuthorize.value());
        assertNotNull(requestMapping, "RoleController 缺少 @RequestMapping");
        assertArrayEquals(new String[]{"/api/roles"}, requestMapping.value());
    }

    @Test
    void securityConfigShouldEnableMethodSecurity() {
        EnableMethodSecurity enableMethodSecurity = SecurityConfig.class.getAnnotation(EnableMethodSecurity.class);
        assertNotNull(enableMethodSecurity, "SecurityConfig 缺少 @EnableMethodSecurity");
    }

    private void assertAdmin(Method method) {
        PreAuthorize preAuthorize = method.getAnnotation(PreAuthorize.class);
        assertNotNull(preAuthorize, () -> method.getName() + " 缺少 @PreAuthorize");
        assertEquals("hasRole('ADMIN')", preAuthorize.value());
    }
}
