package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.ProjectDraft;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProjectDraftMapper extends BaseMapper<ProjectDraft> {

    @Select("SELECT * FROM project_drafts WHERE user_id = #{userId} ORDER BY updated_at DESC LIMIT 1")
    ProjectDraft findLatestByUserId(Long userId);
}
