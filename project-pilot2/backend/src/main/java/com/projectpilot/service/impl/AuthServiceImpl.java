package com.projectpilot.service.impl;

import com.projectpilot.common.ResultCode;
import com.projectpilot.dto.LoginRequest;
import com.projectpilot.dto.RegisterRequest;
import com.projectpilot.entity.User;
import com.projectpilot.entity.Role;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.security.JwtTokenProvider;
import com.projectpilot.service.AuthService;
import com.projectpilot.vo.LoginResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String DEV_ADMIN_USERNAME = "admin";
    private static final String DEV_ADMIN_EMAIL = "admin@projectpilot.local";
    private static final String DEV_ADMIN_PASSWORD = "Admin@123456";

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${auth.bootstrap.dev-force-admin-password:false}")
    private boolean devForceAdminPassword;

    @Override
    public LoginResponse login(LoginRequest request) {
        String identifier = request.getUsername() == null ? "" : request.getUsername().trim();
        User user = userMapper.findByUsername(identifier);
        if (user == null) {
            user = userMapper.findByEmail(identifier);
        }
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        String rawPassword = request.getPassword() == null ? "" : request.getPassword();
        String trimmedPassword = rawPassword.trim();
        String storedPassword = user.getPassword();

        if (storedPassword == null || storedPassword.isBlank()) {
            throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
        }

        boolean passwordMatched = passwordEncoder.matches(rawPassword, storedPassword)
                || (!rawPassword.equals(trimmedPassword) && passwordEncoder.matches(trimmedPassword, storedPassword));

        if (!passwordMatched) {
            if (shouldAutoRecoverDevAdminPassword(identifier, user, trimmedPassword)) {
                user.setPassword(passwordEncoder.encode(DEV_ADMIN_PASSWORD));
                userMapper.updateById(user);
                log.warn("开发环境登录触发管理员密码兜底恢复: username={}", user.getUsername());
            } else {
                throw new BusinessException(ResultCode.USER_PASSWORD_ERROR);
            }
        }

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getId());

        boolean isSuperAdmin = user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1;
        boolean isAdmin = isSuperAdmin;
        if (!isAdmin && user.getRoleId() != null) {
            Role role = roleMapper.selectById(user.getRoleId());
            if (role != null && role.getPermissionType() != null && "all".equalsIgnoreCase(role.getPermissionType())) {
                isAdmin = true;
            }
        }

        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .roleId(user.getRoleId())
                .isAdmin(isAdmin)
                .isSuperAdmin(isSuperAdmin)
                .build();
    }

    private boolean shouldAutoRecoverDevAdminPassword(String identifier, User user, String rawPassword) {
        if (!devForceAdminPassword) {
            return false;
        }
        if (!DEV_ADMIN_PASSWORD.equals(rawPassword)) {
            return false;
        }
        if (user == null || user.getUsername() == null) {
            return false;
        }
        return DEV_ADMIN_USERNAME.equalsIgnoreCase(user.getUsername())
                && (DEV_ADMIN_USERNAME.equalsIgnoreCase(identifier) || DEV_ADMIN_EMAIL.equalsIgnoreCase(identifier));
    }

    @Override
    public void register(RegisterRequest request) {
        String normalizedUsername = request.getUsername().trim();
        if (userMapper.findByUsername(normalizedUsername) != null) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }

        String normalizedEmail = request.getEmail().trim();
        if (userMapper.findByEmail(normalizedEmail) != null) {
            throw new BusinessException(ResultCode.USER_EMAIL_ALREADY_EXISTS);
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(normalizedEmail);
        user.setNickname(resolveNickname(request.getNickname(), normalizedUsername));

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException ex) {
            throw translateRegistrationConflict(ex, normalizedUsername, normalizedEmail);
        }
    }

    private String resolveNickname(String nickname, String username) {
        if (!StringUtils.hasText(nickname)) {
            return username;
        }
        return nickname.trim();
    }

    private BusinessException translateRegistrationConflict(
            DuplicateKeyException ex,
            String username,
            String email
    ) {
        String conflictMessage = "";
        Throwable rootCause = ex.getMostSpecificCause();
        if (rootCause != null && rootCause.getMessage() != null) {
            conflictMessage = rootCause.getMessage().toLowerCase(Locale.ROOT);
        } else if (ex.getMessage() != null) {
            conflictMessage = ex.getMessage().toLowerCase(Locale.ROOT);
        }

        if (conflictMessage.contains("email")) {
            return new BusinessException(ResultCode.USER_EMAIL_ALREADY_EXISTS);
        }
        if (conflictMessage.contains("username")) {
            return new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }

        if (userMapper.findByEmail(email) != null) {
            return new BusinessException(ResultCode.USER_EMAIL_ALREADY_EXISTS);
        }
        if (userMapper.findByUsername(username) != null) {
            return new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }

        return new BusinessException(ResultCode.BAD_REQUEST.getCode(), "用户名或邮箱已被使用");
    }
}
