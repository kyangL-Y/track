package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Person;

import java.util.List;

/**
 * 客户/联系人服务接口
 */
public interface PersonService {

    /**
     * 分页查询客户列表
     */
    IPage<Person> getPersonList(Page<Person> page, String search, Long organizationId, Long userId);

    /**
     * 根据ID获取客户详情
     */
    Person getPersonById(Long id, Long userId);

    /**
     * 创建客户
     */
    Person createPerson(Person person, Long userId);

    /**
     * 更新客户
     */
    Person updatePerson(Long id, Person person, Long userId);

    /**
     * 删除客户
     */
    void deletePerson(Long id, Long userId);

    /**
     * 批量删除客户
     */
    void deletePersons(List<Long> ids, Long userId);
}
