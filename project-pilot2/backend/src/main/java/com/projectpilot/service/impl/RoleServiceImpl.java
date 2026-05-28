package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.Role;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.service.RoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 角色服务实现
 */
@Service
public class RoleServiceImpl extends ServiceImpl<RoleMapper, Role> implements RoleService {

    @Override
    public IPage<Role> getRoles(Integer page, Integer size, String keyword) {
        LambdaQueryWrapper<Role> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Role::getName, keyword)
                    .or()
                    .like(Role::getDescription, keyword)
            );
        }

        wrapper.orderByAsc(Role::getId);

        return page(new Page<>(page, size), wrapper);
    }

    @Override
    @Transactional
    public Role createRole(Role role) {
        // 检查角色名是否存在
        Role existing = lambdaQuery()
                .eq(Role::getName, role.getName())
                .one();
        if (existing != null) {
            throw new BusinessException("角色名已存在");
        }

        if (role.getPermissionType() == null) {
            role.setPermissionType("custom");
        }

        save(role);
        return role;
    }

    @Override
    @Transactional
    public Role updateRole(Long id, Role role) {
        Role existing = getById(id);
        if (existing == null) {
            throw new BusinessException("角色不存在");
        }

        // 检查角色名是否被其他角色使用
        if (StringUtils.hasText(role.getName()) && !role.getName().equals(existing.getName())) {
            Role other = lambdaQuery()
                    .eq(Role::getName, role.getName())
                    .one();
            if (other != null) {
                throw new BusinessException("角色名已存在");
            }
            existing.setName(role.getName());
        }

        if (StringUtils.hasText(role.getDescription())) {
            existing.setDescription(role.getDescription());
        }
        if (role.getPermissionType() != null) {
            existing.setPermissionType(role.getPermissionType());
        }
        if (role.getPermissions() != null) {
            existing.setPermissions(role.getPermissions());
        }

        updateById(existing);
        return existing;
    }

    @Override
    @Transactional
    public boolean deleteRole(Long id) {
        Role existing = getById(id);
        if (existing == null) {
            throw new BusinessException("角色不存在");
        }

        // 防止删除管理员角色
        if ("管理员".equals(existing.getName()) || "all".equals(existing.getPermissionType())) {
            throw new BusinessException("不能删除管理员角色");
        }

        return removeById(id);
    }
}
