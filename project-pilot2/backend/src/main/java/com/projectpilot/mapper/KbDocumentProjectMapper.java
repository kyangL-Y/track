package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbDocumentProject;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档项目关联 Mapper
 */
@Mapper
public interface KbDocumentProjectMapper extends BaseMapper<KbDocumentProject> {
}
