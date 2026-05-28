package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Person;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.PersonService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 客户/联系人服务实现
 */
@Service
@RequiredArgsConstructor
public class PersonServiceImpl implements PersonService {

    private final PersonMapper personMapper;
    private final AdminAccessService adminAccessService;

    @Override
    public IPage<Person> getPersonList(Page<Person> page, String search, Long organizationId, Long userId) {
        LambdaQueryWrapper<Person> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(search)) {
            wrapper.like(Person::getName, search)
                   .or()
                   .like(Person::getJobTitle, search);
        }

        if (organizationId != null) {
            wrapper.eq(Person::getOrganizationId, organizationId);
        }

        if (userId != null && !adminAccessService.hasGlobalAccess(userId)) {
            wrapper.eq(Person::getUserId, userId);
        }

        wrapper.orderByDesc(Person::getCreatedAt);

        return personMapper.selectPage(page, wrapper);
    }

    @Override
    public Person getPersonById(Long id, Long userId) {
        return requireAccessiblePerson(id, userId);
    }

    @Override
    public Person createPerson(Person person, Long userId) {
        // 生成唯一标识
        if (person.getUniqueId() == null) {
            person.setUniqueId(UUID.randomUUID().toString());
        }
        person.setUserId(userId);
        personMapper.insert(person);
        return person;
    }

    @Override
    public Person updatePerson(Long id, Person person, Long userId) {
        Person existing = requireAccessiblePerson(id, userId);
        person.setId(id);
        person.setUserId(existing.getUserId());
        personMapper.updateById(person);
        return requireAccessiblePerson(id, userId);
    }

    @Override
    public void deletePerson(Long id, Long userId) {
        requireAccessiblePerson(id, userId);
        personMapper.deleteById(id);
    }

    @Override
    public void deletePersons(List<Long> ids, Long userId) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        List<Long> normalizedIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (normalizedIds.isEmpty()) {
            return;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            normalizedIds.forEach(id -> requireAccessiblePerson(id, userId));
            personMapper.deleteBatchIds(normalizedIds);
            return;
        }
        LambdaQueryWrapper<Person> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(Person::getId, normalizedIds).eq(Person::getUserId, userId);
        Long ownedCount = personMapper.selectCount(wrapper);
        if (ownedCount == null || ownedCount.intValue() != normalizedIds.size()) {
            throw new RuntimeException("存在无权限删除的客户");
        }
        personMapper.deleteBatchIds(normalizedIds);
    }

    private Person requireAccessiblePerson(Long id, Long userId) {
        if (adminAccessService.hasGlobalAccess(userId)) {
            Person person = personMapper.selectById(id);
            if (person == null) {
                throw new RuntimeException("客户不存在或无权限访问");
            }
            return person;
        }
        LambdaQueryWrapper<Person> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Person::getId, id).eq(Person::getUserId, userId);
        Person person = personMapper.selectOne(wrapper);
        if (person == null) {
            throw new RuntimeException("客户不存在或无权限访问");
        }
        return person;
    }
}
