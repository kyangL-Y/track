package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbDocumentVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档版本历史 Mapper
 */
@Mapper
public interface KbDocumentVersionMapper extends BaseMapper<KbDocumentVersion> {
}
