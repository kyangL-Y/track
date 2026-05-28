package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableForm;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface SmartTableFormMapper extends BaseMapper<SmartTableForm> {

    @Select("SELECT * FROM smart_table_forms WHERE table_id = #{tableId} AND deleted = 0 ORDER BY created_at DESC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "token", property = "token"),
        @Result(column = "fields", property = "fields", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "settings", property = "settings", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "enabled", property = "enabled"),
        @Result(column = "expires_at", property = "expiresAt"),
        @Result(column = "max_responses", property = "maxResponses"),
        @Result(column = "response_count", property = "responseCount"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    List<SmartTableForm> selectByTableId(@Param("tableId") Long tableId);

    @Select("SELECT * FROM smart_table_forms WHERE token = #{token} AND deleted = 0")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "token", property = "token"),
        @Result(column = "fields", property = "fields", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "settings", property = "settings", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "enabled", property = "enabled"),
        @Result(column = "expires_at", property = "expiresAt"),
        @Result(column = "max_responses", property = "maxResponses"),
        @Result(column = "response_count", property = "responseCount"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    SmartTableForm selectByToken(@Param("token") String token);

    @Select("SELECT * FROM smart_table_forms WHERE token = #{token} AND deleted = 0 FOR UPDATE")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "token", property = "token"),
        @Result(column = "fields", property = "fields", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "settings", property = "settings", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "enabled", property = "enabled"),
        @Result(column = "expires_at", property = "expiresAt"),
        @Result(column = "max_responses", property = "maxResponses"),
        @Result(column = "response_count", property = "responseCount"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    SmartTableForm selectByTokenForUpdate(@Param("token") String token);
}
