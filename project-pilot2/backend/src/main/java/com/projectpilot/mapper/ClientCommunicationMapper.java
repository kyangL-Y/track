package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.ClientCommunication;
import org.apache.ibatis.annotations.Mapper;

/**
 * 客户沟通记录 Mapper
 */
@Mapper
public interface ClientCommunicationMapper extends BaseMapper<ClientCommunication> {
}
