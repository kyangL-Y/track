package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Webhook;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WebhookMapper extends BaseMapper<Webhook> {
}
