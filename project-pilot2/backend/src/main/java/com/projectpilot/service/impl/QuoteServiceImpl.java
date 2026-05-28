package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.ClientDTO;
import com.projectpilot.dto.ProjectCreateRequest;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Organization;
import com.projectpilot.entity.Person;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Quote;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.OrganizationMapper;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.mapper.QuoteMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.ProjectService;
import com.projectpilot.service.SmartTableDataSyncService;
import com.projectpilot.service.QuoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 报价服务实现
 */
@Service
@RequiredArgsConstructor
public class QuoteServiceImpl implements QuoteService {

    private final QuoteMapper quoteMapper;
    private final PersonMapper personMapper;
    private final OrganizationMapper organizationMapper;
    private final ClientMapper clientMapper;
    private final ClientService clientService;
    private final ProjectService projectService;
    private final AdminAccessService adminAccessService;
    private final SmartTableDataSyncService dataSyncService;

    @Override
    public IPage<Quote> getQuoteList(
            Page<Quote> page,
            String search,
            Long personId,
            Long clientId,
            String clientName,
            Long userId
    ) {
        LambdaQueryWrapper<Quote> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Quote::getSubject, search)
                   .or()
                   .like(Quote::getDescription, search);
        }

        if (personId != null) {
            wrapper.eq(Quote::getPersonId, personId);
        }
        if (personId == null && clientId != null) {
            // 兼容来源页透传 clientId：当前报价主表使用 person_id 关联客户。
            wrapper.eq(Quote::getPersonId, clientId);
        }
        if (personId == null && clientId == null && StringUtils.hasText(clientName)) {
            // 无 person_id/client_id 且仅有 clientName 时暂不额外过滤，避免误筛空。
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Quote::getUserId, userId);
        }

        wrapper.orderByDesc(Quote::getCreatedAt);

        return quoteMapper.selectPage(page, wrapper);
    }

    @Override
    public Quote getQuoteById(Long id, Long userId) {
        return requireAccessibleQuote(id, userId);
    }

    @Override
    public Quote createQuote(Quote quote, Long userId) {
        quote.setUserId(userId);
        quoteMapper.insert(quote);
        dataSyncService.syncQuote(quote);
        return quote;
    }

    @Override
    public Quote updateQuote(Long id, Quote quote, Long userId) {
        Quote existing = requireAccessibleQuote(id, userId);
        quote.setId(id);
        quote.setUserId(existing.getUserId());
        quoteMapper.updateById(quote);
        Quote updated = requireAccessibleQuote(id, userId);
        dataSyncService.syncQuote(updated);
        return updated;
    }

    @Override
    public void deleteQuote(Long id, Long userId) {
        requireAccessibleQuote(id, userId);
        quoteMapper.deleteById(id);
        dataSyncService.removeSourceRecord("quotes", id);
    }

    @Override
    public void deleteQuotes(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> normalizedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            normalizedIds.forEach(id -> requireAccessibleQuote(id, userId));
            quoteMapper.deleteBatchIds(normalizedIds);
            normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("quotes", id));
            return;
        }
        LambdaQueryWrapper<Quote> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Quote::getId, normalizedIds).eq(Quote::getUserId, userId);
        Long ownedCount = quoteMapper.selectCount(wrapper);
        if (ownedCount == null || ownedCount.intValue() != normalizedIds.size()) {
            throw new RuntimeException("存在无权限删除的报价");
        }
        quoteMapper.deleteBatchIds(normalizedIds);
        normalizedIds.forEach(id -> dataSyncService.removeSourceRecord("quotes", id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Project convertQuoteToProject(Long id, Long userId) {
        Quote quote = requireAccessibleQuote(id, userId);
        Long ownerUserId = quote.getUserId() != null ? quote.getUserId() : userId;
        Long clientId = resolveClientIdFromQuote(quote, ownerUserId, userId);

        ProjectCreateRequest request = new ProjectCreateRequest();
        request.setName(resolveProjectName(quote));
        request.setType(clientId != null ? "大客户合作" : "其他");
        request.setClientId(clientId);
        request.setBudget(quote.getGrandTotal() != null ? quote.getGrandTotal() : quote.getSubTotal());
        request.setDescription(buildProjectDescription(quote));

        return projectService.createProject(request, null, ownerUserId);
    }

    private Long resolveClientIdFromQuote(Quote quote, Long ownerUserId, Long operatorUserId) {
        Person person = resolvePerson(quote.getPersonId());
        if (person == null) {
            return null;
        }

        Client existingClient = findExistingClient(person, ownerUserId);
        if (existingClient != null) {
            return existingClient.getId();
        }

        ClientDTO dto = new ClientDTO();
        dto.setName(resolveClientName(person));
        dto.setEmails(person.getEmails());
        dto.setContactNumbers(person.getContactNumbers());
        dto.setJobTitle(person.getJobTitle());
        dto.setOrganization(resolveOrganizationName(person));
        dto.setRemark("由报价 #" + quote.getId() + " 转换创建。");
        dto.setUserId(ownerUserId);

        Client created = clientService.createClient(dto, operatorUserId);
        return created.getId();
    }

    private Person resolvePerson(Long personId) {
        if (personId == null) {
            return null;
        }
        return personMapper.selectById(personId);
    }

    private String resolveOrganizationName(Person person) {
        if (person.getOrganizationId() == null) {
            return null;
        }
        Organization organization = organizationMapper.selectById(person.getOrganizationId());
        return organization != null ? organization.getName() : null;
    }

    private String resolveClientName(Person person) {
        if (StringUtils.hasText(person.getName())) {
            return person.getName().trim();
        }
        return "报价客户-" + person.getId();
    }

    private Client findExistingClient(Person person, Long ownerUserId) {
        if (ownerUserId == null || !StringUtils.hasText(person.getName())) {
            return null;
        }
        LambdaQueryWrapper<Client> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Client::getName, person.getName().trim())
                .and(w -> w.eq(Client::getUserId, ownerUserId).or().eq(Client::getCreatorId, ownerUserId))
                .orderByDesc(Client::getId)
                .last("LIMIT 1");
        return clientMapper.selectOne(wrapper);
    }

    private String resolveProjectName(Quote quote) {
        if (StringUtils.hasText(quote.getSubject())) {
            return quote.getSubject().trim();
        }
        return "报价转项目-" + quote.getId();
    }

    private String buildProjectDescription(Quote quote) {
        StringBuilder description = new StringBuilder("由报价 #").append(quote.getId()).append(" 转换创建。");
        if (quote.getGrandTotal() != null) {
            description.append("\n报价总金额：").append(quote.getGrandTotal());
        }
        if (StringUtils.hasText(quote.getDescription())) {
            description.append("\n\n报价说明：").append(quote.getDescription().trim());
        }
        return description.toString();
    }

    private Quote requireAccessibleQuote(Long id, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            Quote quote = quoteMapper.selectById(id);
            if (quote == null) {
                throw new RuntimeException("报价不存在或无权限访问");
            }
            return quote;
        }
        LambdaQueryWrapper<Quote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Quote::getId, id).eq(Quote::getUserId, userId);
        Quote quote = quoteMapper.selectOne(wrapper);
        if (quote == null) {
            throw new RuntimeException("报价不存在或无权限访问");
        }
        return quote;
    }
}
