package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.projectpilot.common.Result;
import com.projectpilot.entity.User;
import com.projectpilot.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户管理控制器
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户 CRUD")
public class UserController {

    private final UserService userService;

    /**
     * 分页查询用户列表
     */
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> getUsers(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {

        IPage<User> pageResult = userService.getUsers(page, size, keyword);
        pageResult.getRecords().forEach(this::sanitizeUser);

        Map<String, Object> data = new HashMap<>();
        data.put("total", pageResult.getTotal());
        data.put("list", pageResult.getRecords());

        return Result.success(data);
    }

    /**
     * 获取单个用户
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> getUser(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }
        sanitizeUser(user);
        return Result.success(user);
    }

    /**
     * 创建用户
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> createUser(@RequestBody User user) {
        User created = userService.createUser(user);
        return Result.success(created);
    }

    /**
     * 更新用户
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> updateUser(@PathVariable Long id, @RequestBody User user) {
        User updated = userService.updateUser(id, user);
        return Result.success(updated);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal(expression = "userId") Long currentUserId) {
        userService.deleteUser(id, currentUserId);
        return Result.success();
    }

    /**
     * 批量删除用户
     */
    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> batchDeleteUsers(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal(expression = "userId") Long currentUserId) {
        userService.deleteUsers(ids, currentUserId);
        return Result.success();
    }

    /**
     * 搜索用户
     */
    @GetMapping("/search")
    public Result<?> searchUsers(@RequestParam(required = false) String keyword) {
        IPage<User> pageResult = userService.getUsers(1, 100, keyword);
        pageResult.getRecords().forEach(this::sanitizeUser);
        return Result.success(pageResult.getRecords());
    }

    /**
     * 更新用户状态
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<?> updateStatus(@PathVariable Long id, @RequestBody Map<String, Integer> payload) {
        Integer status = payload.get("status");
        if (status == null) {
            return Result.error("状态值不能为空");
        }
        userService.updateStatus(id, status);
        return Result.success();
    }

    private void sanitizeUser(User user) {
        if (user != null) {
            user.setPassword(null);
        }
    }
}
