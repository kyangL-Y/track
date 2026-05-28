package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.projectpilot.entity.User;

import java.util.List;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {

    /**
     * 分页查询用户
     */
    IPage<User> getUsers(Integer page, Integer size, String keyword);

    /**
     * 根据用户名查询
     */
    User getByUsername(String username);

    /**
     * 创建用户
     */
    User createUser(User user);

    /**
     * 更新用户
     */
    User updateUser(Long id, User user);

    /**
     * 删除用户
     */
    boolean deleteUser(Long id, Long currentUserId);

    /**
     * 批量删除用户
     */
    boolean deleteUsers(List<Long> ids, Long currentUserId);

    /**
     * 更新用户状态
     */
    boolean updateStatus(Long id, Integer status);
}
