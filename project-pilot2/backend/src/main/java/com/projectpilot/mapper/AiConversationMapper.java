package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.AiConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface AiConversationMapper extends BaseMapper<AiConversation> {

    @Select("SELECT * FROM ai_conversations WHERE user_id = #{userId} AND session_id = #{sessionId} ORDER BY created_at DESC LIMIT #{limit}")
    List<AiConversation> selectBySession(@Param("userId") Long userId, @Param("sessionId") String sessionId, @Param("limit") int limit);

    @Select("SELECT DISTINCT session_id FROM ai_conversations WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT 10")
    List<String> selectRecentSessions(@Param("userId") Long userId);
}