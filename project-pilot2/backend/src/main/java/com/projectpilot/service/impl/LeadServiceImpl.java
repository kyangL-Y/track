package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Lead;
import com.projectpilot.entity.Organization;
import com.projectpilot.entity.Person;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.LeadMapper;
import com.projectpilot.mapper.OrganizationMapper;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.LeadService;
import com.projectpilot.service.SmartTableDataSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 线索服务实现
 */
@Service
@RequiredArgsConstructor
public class LeadServiceImpl implements LeadService {

    private final LeadMapper leadMapper;
    private final PersonMapper personMapper;
    private final OrganizationMapper organizationMapper;
    private final ClientMapper clientMapper;
    private final ClientService clientService;
    private final AdminAccessService adminAccessService;
    private final SmartTableDataSyncService dataSyncService;

    @Override
    public IPage<Lead> getLeadList(Page<Lead> page, String search, Integer status,
                                   Long leadPipelineId, Long leadStageId, Long userId) {
        LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Lead::getTitle, search)
                   .or()
                   .like(Lead::getDescription, search);
        }

        if (status != null) {
            wrapper.eq(Lead::getStatus, status);
        }

        if (leadPipelineId != null) {
            wrapper.eq(Lead::getLeadPipelineId, leadPipelineId);
        }

        if (leadStageId != null) {
            wrapper.eq(Lead::getLeadStageId, leadStageId);
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Lead::getUserId, userId);
        }

        wrapper.orderByDesc(Lead::getCreatedAt);

        return leadMapper.selectPage(page, wrapper);
    }

    @Override
    public Lead getLeadById(Long id, Long userId) {
        return requireAccessibleLead(id, userId);
    }

    @Override
    public Lead createLead(Lead lead, Long userId) {
        // 默认状态为进行中
        if (lead.getStatus() == null) {
            lead.setStatus(0);
        }
        lead.setUserId(userId);
        leadMapper.insert(lead);
        dataSyncService.syncLead(lead);
        return lead;
    }

    @Override
    public Lead updateLead(Long id, Lead lead, Long userId) {
        Lead existing = requireAccessibleLead(id, userId);
        lead.setId(id);
        lead.setUserId(existing.getUserId());
        leadMapper.updateById(lead);
        Lead updated = requireAccessibleLead(id, userId);
        dataSyncService.syncLead(updated);
        return updated;
    }

    @Override
    public void deleteLead(Long id, Long userId) {
        requireAccessibleLead(id, userId);
        leadMapper.deleteById(id);
        dataSyncService.removeSourceRecord("leads", id);
    }

    @Override
    public void deleteLeads(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> normalizedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            normalizedIds.forEach(id -> requireAccessibleLead(id, userId));
            leadMapper.deleteBatchIds(normalizedIds);
            normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("leads", id));
            return;
        }
        LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Lead::getId, normalizedIds).eq(Lead::getUserId, userId);
        Long ownedCount = leadMapper.selectCount(wrapper);
        if (ownedCount == null || ownedCount.intValue() != normalizedIds.size()) {
            throw new RuntimeException("存在无权限删除的线索");
        }
        leadMapper.deleteBatchIds(normalizedIds);
        normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("leads", id));
    }

    @Override
    public Lead convertLeadStatus(Long id, Integer status, String lostReason, Long userId) {
        Lead lead = requireAccessibleLead(id, userId);

        lead.setStatus(status);
        if (status == 2 && StringUtils.hasText(lostReason)) {
            lead.setLostReason(lostReason);
        }

        if (status == 1 || status == 2) {
            lead.setClosedAt(LocalDateTime.now());
        }

        leadMapper.updateById(lead);
        dataSyncService.syncLead(lead);
        return lead;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Client convertLeadToClient(Long id, Long userId) {
        Lead lead = requireAccessibleLead(id, userId);
        Person person = resolvePerson(lead.getPersonId());
        Long ownerUserId = lead.getUserId() != null ? lead.getUserId() : userId;

        Client existingClient = findExistingClient(lead, person, ownerUserId);
        if (existingClient != null) {
            markLeadAsWon(lead);
            return existingClient;
        }

        ClientDTO dto = new ClientDTO();
        dto.setName(resolveClientName(lead, person));
        dto.setEmails(person != null ? person.getEmails() : null);
        dto.setContactNumbers(person != null ? person.getContactNumbers() : null);
        dto.setJobTitle(person != null ? person.getJobTitle() : null);
        dto.setOrganization(resolveOrganizationName(person));
        dto.setRemark(buildLeadRemark(lead));
        dto.setUserId(ownerUserId);

        Client client = clientService.createClient(dto, userId);
        markLeadAsWon(lead);
        return client;
    }

    private void markLeadAsWon(Lead lead) {
        lead.setStatus(1);
        if (lead.getClosedAt() == null) {
            lead.setClosedAt(LocalDateTime.now());
        }
        leadMapper.updateById(lead);
        dataSyncService.syncLead(lead);
    }

    private Person resolvePerson(Long personId) {
        if (personId == null) {
            return null;
        }
        return personMapper.selectById(personId);
    }

    private String resolveOrganizationName(Person person) {
        if (person == null || person.getOrganizationId() == null) {
            return null;
        }
        Organization organization = organizationMapper.selectById(person.getOrganizationId());
        return organization != null ? organization.getName() : null;
    }

    private String resolveClientName(Lead lead, Person person) {
        if (person != null && StringUtils.hasText(person.getName())) {
            return person.getName().trim();
        }
        if (StringUtils.hasText(lead.getTitle())) {
            return lead.getTitle().trim();
        }
        return "线索客户-" + lead.getId();
    }

    private String buildLeadRemark(Lead lead) {
        StringBuilder remark = new StringBuilder("由线索 #").append(lead.getId()).append(" 转换创建。");
        if (StringUtils.hasText(lead.getDescription())) {
            remark.append("\n\n线索描述：").append(lead.getDescription().trim());
        }
        return remark.toString();
    }

    private Client findExistingClient(Lead lead, Person person, Long ownerUserId) {
        if (ownerUserId == null) {
            return null;
        }

        // 先查是否已由当前线索创建过客户，保障同一线索重复点击时幂等。
        String leadMarker = "由线索 #" + lead.getId() + " 转换创建。";
        LambdaQueryWrapper<Client> byLeadWrapper = new LambdaQueryWrapper<>();
        byLeadWrapper.like(Client::getRemark, leadMarker)
                .and(w -> w.eq(Client::getUserId, ownerUserId).or().eq(Client::getCreatorId, ownerUserId))
                .orderByDesc(Client::getId)
                .last("LIMIT 1");
        Client byLead = clientMapper.selectOne(byLeadWrapper);
        if (byLead != null) {
            return byLead;
        }

        // 线索已绑定联系人时，不再按姓名/联系方式和历史客户合并，避免串客。
        if (person != null) {
            return null;
        }

        // 仅在线索未绑定联系人时，才按名称做兜底复用。
        String candidateName = resolveClientName(lead, null);
        if (!StringUtils.hasText(candidateName)) {
            return null;
        }

        LambdaQueryWrapper<Client> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Client::getName, candidateName.trim())
                .and(w -> w.eq(Client::getUserId, ownerUserId).or().eq(Client::getCreatorId, ownerUserId))
                .orderByDesc(Client::getId)
                .last("LIMIT 1");
        return clientMapper.selectOne(wrapper);
    }

    private Lead requireAccessibleLead(Long id, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            Lead lead = leadMapper.selectById(id);
            if (lead == null) {
                throw new RuntimeException("线索不存在或无权限访问");
            }
            return lead;
        }
        LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Lead::getId, id).eq(Lead::getUserId, userId);
        Lead lead = leadMapper.selectOne(wrapper);
        if (lead == null) {
            throw new RuntimeException("线索不存在或无权限访问");
        }
        return lead;
    }
}
