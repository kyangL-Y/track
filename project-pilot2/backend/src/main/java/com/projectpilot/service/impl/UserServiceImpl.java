package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.User;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final PasswordEncoder passwordEncoder;

    @Override
    public IPage<User> getUsers(Integer page, Integer size, String keyword) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(User::getUsername, keyword)
                    .or()
                    .like(User::getNickname, keyword)
                    .or()
                    .like(User::getEmail, keyword)
            );
        }

        wrapper.orderByDesc(User::getCreatedAt);

        return page(new Page<>(page, size), wrapper);
    }

    @Override
    public User getByUsername(String username) {
        return lambdaQuery()
                .eq(User::getUsername, username)
                .one();
    }

    @Override
    @Transactional
    public User createUser(User user) {
        if (getByUsername(user.getUsername()) != null) {
            throw new BusinessException("用户名已存在");
        }

        if (StringUtils.hasText(user.getEmail())) {
            User existingEmail = lambdaQuery()
                    .eq(User::getEmail, user.getEmail())
                    .one();
            if (existingEmail != null) {
                throw new BusinessException("邮箱已被使用");
            }
        }

        if (StringUtils.hasText(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            throw new BusinessException("创建用户时必须提供密码");
        }

        if (user.getStatus() == null) {
            user.setStatus(1);
        }

        user.setIsSuperAdmin(0);

        save(user);
        user.setPassword(null);
        return user;
    }

    @Override
    @Transactional
    public User updateUser(Long id, User user) {
        User existing = getById(id);
        if (existing == null) {
            throw new BusinessException("用户不存在");
        }

        if (StringUtils.hasText(user.getUsername()) && !user.getUsername().equals(existing.getUsername())) {
            User other = getByUsername(user.getUsername());
            if (other != null && !other.getId().equals(id)) {
                throw new BusinessException("用户名已存在");
            }
            existing.setUsername(user.getUsername());
        }

        if (StringUtils.hasText(user.getEmail()) && !user.getEmail().equals(existing.getEmail())) {
            User other = lambdaQuery()
                    .eq(User::getEmail, user.getEmail())
                    .one();
            if (other != null && !other.getId().equals(id)) {
                throw new BusinessException("邮箱已被使用");
            }
            existing.setEmail(user.getEmail());
        }

        if (StringUtils.hasText(user.getNickname())) {
            existing.setNickname(user.getNickname());
        }
        if (StringUtils.hasText(user.getAvatar())) {
            existing.setAvatar(user.getAvatar());
        }
        if (user.getRoleId() != null) {
            existing.setRoleId(user.getRoleId());
        }
        if (user.getStatus() != null) {
            if (existing.getIsSuperAdmin() != null && existing.getIsSuperAdmin() == 1 && user.getStatus() == 0) {
                throw new BusinessException("不能禁用超级管理员账户");
            }
            existing.setStatus(user.getStatus());
        }

        if (StringUtils.hasText(user.getPassword())) {
            existing.setPassword(passwordEncoder.encode(user.getPassword()));
        }

        updateById(existing);
        existing.setPassword(null);
        return existing;
    }

    @Override
    @Transactional
    public boolean deleteUser(Long id, Long currentUserId) {
        User existing = getById(id);
        validateDeletableUser(existing, currentUserId);
        return removeById(id);
    }

    @Override
    @Transactional
    public boolean deleteUsers(List<Long> ids, Long currentUserId) {
        if (ids == null || ids.isEmpty()) {
            return true;
        }

        List<Long> normalizedIds = ids.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(LinkedHashSet::new),
                        List::copyOf
                ));

        if (normalizedIds.isEmpty()) {
            return true;
        }

        Map<Long, User> existingUsers = listByIds(normalizedIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));

        for (Long id : normalizedIds) {
            User existing = existingUsers.get(id);
            if (existing == null) {
                throw new BusinessException("用户不存在");
            }
            validateDeletableUser(existing, currentUserId);
        }

        return removeByIds(normalizedIds);
    }

    @Override
    @Transactional
    public boolean updateStatus(Long id, Integer status) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1 && status == 0) {
            throw new BusinessException("不能禁用超级管理员账户");
        }

        user.setStatus(status);
        return updateById(user);
    }

    private void validateDeletableUser(User user, Long currentUserId) {
        if (user == null) {
            throw new BusinessException("用户不存在");
        }

        if (currentUserId != null && currentUserId.equals(user.getId())) {
            throw new BusinessException("不能删除当前登录账号");
        }

        if (user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1) {
            throw new BusinessException("不能删除超级管理员账户");
        }
    }
}
