package com.projectpilot.service;

import com.projectpilot.dto.LoginRequest;
import com.projectpilot.dto.RegisterRequest;
import com.projectpilot.entity.User;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.security.JwtTokenProvider;
import com.projectpilot.service.impl.AuthServiceImpl;
import com.projectpilot.vo.LoginResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @InjectMocks private AuthServiceImpl authService;

    private User mockUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setPassword("encoded_pwd");
        user.setNickname("Test");
        user.setEmail("test@example.com");
        return user;
    }

    @Test
    void login_success_byUsername() {
        User user = mockUser();
        when(userMapper.findByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("raw123", "encoded_pwd")).thenReturn(true);
        when(jwtTokenProvider.generateToken("testuser", 1L)).thenReturn("jwt_token");

        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("raw123");

        LoginResponse resp = authService.login(req);
        assertEquals("jwt_token", resp.getToken());
        assertEquals(1L, resp.getUserId());
        assertEquals("testuser", resp.getUsername());
    }
    @Test
    void login_success_byEmail() {
        User user = mockUser();
        when(userMapper.findByUsername("test@example.com")).thenReturn(null);
        when(userMapper.findByEmail("test@example.com")).thenReturn(user);
        when(passwordEncoder.matches("raw123", "encoded_pwd")).thenReturn(true);
        when(jwtTokenProvider.generateToken("testuser", 1L)).thenReturn("jwt_token");

        LoginRequest req = new LoginRequest();
        req.setUsername("test@example.com");
        req.setPassword("raw123");

        LoginResponse resp = authService.login(req);
        assertEquals("jwt_token", resp.getToken());
    }

    @Test
    void login_fail_userNotFound() {
        when(userMapper.findByUsername("nobody")).thenReturn(null);
        when(userMapper.findByEmail("nobody")).thenReturn(null);

        LoginRequest req = new LoginRequest();
        req.setUsername("nobody");
        req.setPassword("pwd");

        assertThrows(BusinessException.class, () -> authService.login(req));
    }

    @Test
    void login_fail_wrongPassword() {
        User user = mockUser();
        when(userMapper.findByUsername("testuser")).thenReturn(user);
        when(passwordEncoder.matches("wrong", "encoded_pwd")).thenReturn(false);

        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("wrong");

        assertThrows(BusinessException.class, () -> authService.login(req));
    }

    @Test
    void login_fail_nullPassword() {
        User user = mockUser();
        user.setPassword(null);
        when(userMapper.findByUsername("testuser")).thenReturn(user);

        LoginRequest req = new LoginRequest();
        req.setUsername("testuser");
        req.setPassword("raw123");

        assertThrows(BusinessException.class, () -> authService.login(req));
    }

    @Test
    void register_success() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("new@example.com")).thenReturn(null);
        when(passwordEncoder.encode("password")).thenReturn("encoded");
        when(userMapper.insert(any(User.class))).thenReturn(1);

        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("password");
        req.setEmail("new@example.com");
        req.setNickname("New");

        assertDoesNotThrow(() -> authService.register(req));
        verify(userMapper).insert(any(User.class));
    }

    @Test
    void register_shouldTrimFieldsBeforeInsert() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("new@example.com")).thenReturn(null);
        when(passwordEncoder.encode("password")).thenReturn("encoded");
        when(userMapper.insert(any(User.class))).thenReturn(1);

        RegisterRequest req = new RegisterRequest();
        req.setUsername("  newuser  ");
        req.setPassword("password");
        req.setEmail("  new@example.com  ");
        req.setNickname("  New Nickname  ");

        authService.register(req);

        verify(userMapper).findByUsername("newuser");
        verify(userMapper).findByEmail("new@example.com");
        verify(userMapper).insert(argThat(user ->
                "newuser".equals(user.getUsername())
                        && "new@example.com".equals(user.getEmail())
                        && "New Nickname".equals(user.getNickname())
        ));
    }

    @Test
    void register_fail_duplicateUsername() {
        when(userMapper.findByUsername("existing")).thenReturn(mockUser());

        RegisterRequest req = new RegisterRequest();
        req.setUsername("existing");
        req.setPassword("password");

        assertThrows(BusinessException.class, () -> authService.register(req));
        verify(userMapper, never()).insert(any());
    }

    @Test
    void register_nicknameDefaultsToUsername() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("new@example.com")).thenReturn(null);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded");
        when(userMapper.insert(any(User.class))).thenReturn(1);

        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("password");
        req.setEmail("new@example.com");
        req.setNickname(null);

        authService.register(req);
        verify(userMapper).insert(argThat(user -> "newuser".equals(user.getNickname())));
    }

    @Test
    void register_fail_duplicateEmail() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("dup@example.com")).thenReturn(mockUser());

        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("password");
        req.setEmail("dup@example.com");

        assertThrows(BusinessException.class, () -> authService.register(req));
        verify(userMapper, never()).insert(any());
    }

    @Test
    void register_fail_duplicateEmailFromDatabaseConstraint() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("dup@example.com")).thenReturn(null);
        when(passwordEncoder.encode("password")).thenReturn("encoded");
        when(userMapper.insert(any(User.class)))
                .thenThrow(new DuplicateKeyException("Duplicate entry 'dup@example.com' for key 'email'"));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("password");
        req.setEmail("dup@example.com");

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.register(req));
        assertEquals(1004, ex.getCode());
        assertEquals("邮箱已被使用", ex.getMessage());
    }

    @Test
    void register_fail_duplicateUsernameFromDatabaseConstraint() {
        when(userMapper.findByUsername("newuser")).thenReturn(null);
        when(userMapper.findByEmail("new@example.com")).thenReturn(null);
        when(passwordEncoder.encode("password")).thenReturn("encoded");
        when(userMapper.insert(any(User.class)))
                .thenThrow(new DuplicateKeyException("Duplicate entry 'newuser' for key 'username'"));

        RegisterRequest req = new RegisterRequest();
        req.setUsername("newuser");
        req.setPassword("password");
        req.setEmail("new@example.com");

        BusinessException ex = assertThrows(BusinessException.class, () -> authService.register(req));
        assertEquals(1003, ex.getCode());
        assertEquals("用户已存在", ex.getMessage());
    }
}
