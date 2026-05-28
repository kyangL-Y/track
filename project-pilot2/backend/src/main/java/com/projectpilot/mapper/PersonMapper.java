package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Person;
import org.apache.ibatis.annotations.Mapper;

/**
 * 客户/联系人 Mapper
 */
@Mapper
public interface PersonMapper extends BaseMapper<Person> {
}
