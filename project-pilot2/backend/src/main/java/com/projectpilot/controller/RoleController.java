package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Role;
import com.projectpilot.service.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 角色管理控制器
 */
@RestController
@RequestMapping("/api/roles")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@Tag(name = "角色管理", description = "角色与权限配置（仅管理员）")
public class RoleController {

    private final RoleService roleService;

    /**
     * 分页查询角色列表
     */
    @GetMapping
    public Result<?> getRoles(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        IPage<Role> pageResult = roleService.getRoles(page, size, keyword);

        Map<String, Object> data = new HashMap<>();
        data.put("total", pageResult.getTotal());
        data.put("list", pageResult.getRecords());

        return Result.success(data);
    }

    /**
     * 获取所有角色（用于下拉选择）
     */
    @GetMapping("/all")
    public Result<?> getAllRoles() {
        List<Role> roles = roleService.list();
        return Result.success(roles);
    }

    /**
     * 获取单个角色
     */
    @GetMapping("/{id}")
    public Result<?> getRole(@PathVariable Long id) {
        Role role = roleService.getById(id);
        if (role == null) {
            return Result.error("角色不存在");
        }
        return Result.success(role);
    }

    /**
     * 创建角色
     */
    @PostMapping
    public Result<?> createRole(@RequestBody Role role) {
        Role created = roleService.createRole(role);
        return Result.success(created);
    }

    /**
     * 更新角色
     */
    @PutMapping("/{id}")
    public Result<?> updateRole(@PathVariable Long id, @RequestBody Role role) {
        Role updated = roleService.updateRole(id, role);
        return Result.success(updated);
    }

    /**
     * 删除角色
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteRole(@PathVariable Long id) {
        roleService.deleteRole(id);
        return Result.success();
    }
}
