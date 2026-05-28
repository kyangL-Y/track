package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.*;
import com.projectpilot.mapper.*;
import com.projectpilot.service.GlobalSearchService;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.vo.DocumentVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;

@Service
@RequiredArgsConstructor
public class GlobalSearchServiceImpl implements GlobalSearchService {

    private final ClientMapper clientMapper;
    private final ProjectMapper projectMapper;
    private final LeadMapper leadMapper;
    private final PersonMapper personMapper;
    private final KbDocumentMapper documentMapper;
    private final KnowledgeService knowledgeService;
    private final AdminAccessService adminAccessService;

    @Override
    public Map<String, Object> search(String keyword, int limit, Long userId) {
        Map<String, Object> results = new LinkedHashMap<>();
        if (!StringUtils.hasText(keyword)) {
            return results;
        }
        int sanitizedLimit = Math.max(1, Math.min(limit, 20));
        boolean hasGlobalAccess = adminAccessService.hasGlobalAccess(userId);

        // 搜索客户
        LambdaQueryWrapper<Client> clientWrapper = new LambdaQueryWrapper<>();
        applyClientAccessFilter(clientWrapper, userId, hasGlobalAccess);
        clientWrapper.like(Client::getName, keyword)
                     .or().like(Client::getOrganization, keyword);
        clientWrapper.last("LIMIT " + sanitizedLimit);
        List<Client> clients = clientMapper.selectList(clientWrapper);
        if (!clients.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Client c : clients) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", c.getId());
                m.put("name", c.getName());
                m.put("organization", c.getOrganization());
                items.add(m);
            }
            results.put("clients", items);
        }

        // 搜索项目
        LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
        applyProjectAccessFilter(projectWrapper, userId, hasGlobalAccess);
        projectWrapper.like(Project::getName, keyword)
                      .or().like(Project::getDescription, keyword);
        projectWrapper.last("LIMIT " + sanitizedLimit);
        List<Project> projects = projectMapper.selectList(projectWrapper);
        if (!projects.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Project p : projects) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", p.getId());
                m.put("name", p.getName());
                m.put("status", p.getStatus());
                items.add(m);
            }
            results.put("projects", items);
        }

        // 搜索线索
        LambdaQueryWrapper<Lead> leadWrapper = new LambdaQueryWrapper<>();
        applyLeadAccessFilter(leadWrapper, userId, hasGlobalAccess);
        leadWrapper.like(Lead::getTitle, keyword)
                   .or().like(Lead::getDescription, keyword);
        leadWrapper.last("LIMIT " + sanitizedLimit);
        List<Lead> leads = leadMapper.selectList(leadWrapper);
        if (!leads.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Lead l : leads) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", l.getId());
                m.put("title", l.getTitle());
                m.put("status", l.getStatus());
                items.add(m);
            }
            results.put("leads", items);
        }

        // 搜索联系人
        LambdaQueryWrapper<Person> personWrapper = new LambdaQueryWrapper<>();
        applyPersonAccessFilter(personWrapper, userId, hasGlobalAccess);
        personWrapper.like(Person::getName, keyword);
        personWrapper.last("LIMIT " + sanitizedLimit);
        List<Person> persons = personMapper.selectList(personWrapper);
        if (!persons.isEmpty()) {
            List<Map<String, Object>> items = new ArrayList<>();
            for (Person p : persons) {
                Map<String, Object> m = new HashMap<>();
                m.put("id", p.getId());
                m.put("name", p.getName());
                items.add(m);
            }
            results.put("persons", items);
        }

        // 搜索知识库文档
        try {
            List<DocumentVO> docs = knowledgeService.searchByTitle(keyword, sanitizedLimit, userId);
            if (!docs.isEmpty()) {
                List<Map<String, Object>> items = new ArrayList<>();
                for (DocumentVO d : docs) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", d.getId());
                    m.put("title", d.getTitle());
                    m.put("spaceId", d.getSpaceId());
                    items.add(m);
                }
                results.put("documents", items);
            }
        } catch (Exception e) {
            // fulltext search may fail, ignore
        }

        return results;
    }

    private void applyClientAccessFilter(LambdaQueryWrapper<Client> wrapper, Long userId, boolean hasGlobalAccess) {
        if (hasGlobalAccess) {
            return;
        }
        if (userId == null) {
            wrapper.isNull(Client::getId);
            return;
        }
        wrapper.and(w -> w.eq(Client::getUserId, userId).or().eq(Client::getCreatorId, userId));
    }

    private void applyProjectAccessFilter(LambdaQueryWrapper<Project> wrapper, Long userId, boolean hasGlobalAccess) {
        if (hasGlobalAccess) {
            return;
        }
        if (userId == null) {
            wrapper.isNull(Project::getId);
            return;
        }
        wrapper.eq(Project::getCreatorUserId, userId);
    }

    private void applyLeadAccessFilter(LambdaQueryWrapper<Lead> wrapper, Long userId, boolean hasGlobalAccess) {
        if (hasGlobalAccess) {
            return;
        }
        if (userId == null) {
            wrapper.isNull(Lead::getId);
            return;
        }
        wrapper.eq(Lead::getUserId, userId);
    }

    private void applyPersonAccessFilter(LambdaQueryWrapper<Person> wrapper, Long userId, boolean hasGlobalAccess) {
        if (hasGlobalAccess) {
            return;
        }
        if (userId == null) {
            wrapper.isNull(Person::getId);
            return;
        }
        wrapper.eq(Person::getUserId, userId);
    }
}
