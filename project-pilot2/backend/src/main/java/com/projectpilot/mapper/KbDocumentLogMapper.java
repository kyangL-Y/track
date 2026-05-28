package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbDocumentLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档操作日志 Mapper
 */
@Mapper
public interface KbDocumentLogMapper extends BaseMapper<KbDocumentLog> {
}
