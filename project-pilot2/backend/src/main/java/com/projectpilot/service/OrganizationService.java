package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Organization;

import java.util.List;

/**
 * 组织服务接口
 */
public interface OrganizationService {

    /**
     * 分页查询组织列表
     */
    IPage<Organization> getOrganizationList(Page<Organization> page, String search, Long userId);

    /**
     * 根据ID获取组织详情
     */
    Organization getOrganizationById(Long id, Long userId);

    /**
     * 创建组织
     */
    Organization createOrganization(Organization organization, Long userId);

    /**
     * 更新组织
     */
    Organization updateOrganization(Long id, Organization organization, Long userId);

    /**
     * 删除组织
     */
    void deleteOrganization(Long id, Long userId);

    /**
     * 批量删除组织
     */
    void deleteOrganizations(List<Long> ids, Long userId);
}
