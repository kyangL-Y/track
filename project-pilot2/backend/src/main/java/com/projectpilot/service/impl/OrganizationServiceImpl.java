package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Organization;
import com.projectpilot.mapper.OrganizationMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.OrganizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 组织服务实现
 */
@Service
@RequiredArgsConstructor
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationMapper organizationMapper;
    private final AdminAccessService adminAccessService;

    @Override
    public IPage<Organization> getOrganizationList(Page<Organization> page, String search, Long userId) {
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Organization::getName, search);
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Organization::getUserId, userId);
        }

        wrapper.orderByDesc(Organization::getCreatedAt);

        return organizationMapper.selectPage(page, wrapper);
    }

    @Override
    public Organization getOrganizationById(Long id, Long userId) {
        return requireAccessibleOrganization(id, userId);
    }

    @Override
    public Organization createOrganization(Organization organization, Long userId) {
        organization.setUserId(userId);
        organizationMapper.insert(organization);
        return organization;
    }

    @Override
    public Organization updateOrganization(Long id, Organization organization, Long userId) {
        Organization existing = requireAccessibleOrganization(id, userId);
        organization.setId(id);
        organization.setUserId(existing.getUserId());
        organizationMapper.updateById(organization);
        return requireAccessibleOrganization(id, userId);
    }

    @Override
    public void deleteOrganization(Long id, Long userId) {
        requireAccessibleOrganization(id, userId);
        organizationMapper.deleteById(id);
    }

    @Override
    public void deleteOrganizations(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> normalizedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            normalizedIds.forEach(id -> requireAccessibleOrganization(id, userId));
            organizationMapper.deleteBatchIds(normalizedIds);
            return;
        }
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Organization::getId, normalizedIds).eq(Organization::getUserId, userId);
        Long ownedCount = organizationMapper.selectCount(wrapper);
        if (ownedCount == null || ownedCount.intValue() != normalizedIds.size()) {
            throw new RuntimeException("存在无权限删除的组织");
        }
        organizationMapper.deleteBatchIds(normalizedIds);
    }

    private Organization requireAccessibleOrganization(Long id, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            Organization organization = organizationMapper.selectById(id);
            if (organization == null) {
                throw new RuntimeException("组织不存在或无权限访问");
            }
            return organization;
        }
        LambdaQueryWrapper<Organization> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Organization::getId, id).eq(Organization::getUserId, userId);
        Organization organization = organizationMapper.selectOne(wrapper);
        if (organization == null) {
            throw new RuntimeException("组织不存在或无权限访问");
        }
        return organization;
    }
}
