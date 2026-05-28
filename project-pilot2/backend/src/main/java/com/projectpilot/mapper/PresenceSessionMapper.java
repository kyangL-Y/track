package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.PresenceSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PresenceSessionMapper extends BaseMapper<PresenceSession> {

    @Select("SELECT * FROM presence_sessions WHERE entity_type = #{entityType} AND entity_id = #{entityId} AND last_seen > DATE_SUB(NOW(), INTERVAL 30 SECOND)")
    List<PresenceSession> selectActiveSessions(@Param("entityType") String entityType, @Param("entityId") Long entityId);

    @Select("SELECT * FROM presence_sessions WHERE user_id = #{userId}")
    List<PresenceSession> selectByUserId(@Param("userId") Long userId);
}