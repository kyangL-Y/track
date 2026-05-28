package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.AiSuggestion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AiSuggestionMapper extends BaseMapper<AiSuggestion> {

    @Select("SELECT * FROM ai_suggestions WHERE project_id = #{projectId} ORDER BY created_at DESC LIMIT 1")
    AiSuggestion findLatestByProjectId(Long projectId);
}
