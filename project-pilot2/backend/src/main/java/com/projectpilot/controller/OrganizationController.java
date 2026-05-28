package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Organization;
import com.projectpilot.service.OrganizationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 组织控制器
 */
@RestController
@RequestMapping("/api/organizations")
@RequiredArgsConstructor
@Tag(name = "组织管理", description = "公司/组织信息管理")
public class OrganizationController {

    private final OrganizationService organizationService;

    /**
     * 分页查询组织列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) String search,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Organization> pageParam = new Page<>(page, perPage);
        return Result.success(organizationService.getOrganizationList(pageParam, search, userId));
    }

    /**
     * 获取组织详情
     */
    @GetMapping("/{id}")
    public Result<Organization> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(organizationService.getOrganizationById(id, userId));
    }

    /**
     * 创建组织
     */
    @PostMapping
    public Result<Organization> create(
            @RequestBody Organization organization,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(organizationService.createOrganization(organization, userId));
    }

    /**
     * 更新组织
     */
    @PutMapping("/{id}")
    public Result<Organization> update(
            @PathVariable Long id,
            @RequestBody Organization organization,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(organizationService.updateOrganization(id, organization, userId));
    }

    /**
     * 删除组织
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        organizationService.deleteOrganization(id, userId);
        return Result.success();
    }

    /**
     * 批量删除组织
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        organizationService.deleteOrganizations(ids, userId);
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
