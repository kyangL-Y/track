package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableField;
import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.util.List;

@Mapper
public interface SmartTableFieldMapper extends BaseMapper<SmartTableField> {

    @Select("SELECT id, table_id, name, field_key, field_type, options, width, sort_order, required, created_at, updated_at, deleted FROM smart_table_fields WHERE table_id = #{tableId} AND deleted = 0 ORDER BY sort_order ASC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "field_key", property = "fieldKey"),
        @Result(column = "field_type", property = "fieldType"),
        @Result(column = "options", property = "options", typeHandler = JacksonTypeHandler.class),
        @Result(column = "width", property = "width"),
        @Result(column = "sort_order", property = "sortOrder"),
        @Result(column = "required", property = "required"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    List<SmartTableField> selectByTableId(@Param("tableId") Long tableId);

    @Select("SELECT MAX(sort_order) FROM smart_table_fields WHERE table_id = #{tableId} AND deleted = 0")
    Integer getMaxSortOrder(@Param("tableId") Long tableId);

    @Select("SELECT COUNT(*) FROM smart_table_fields WHERE table_id = #{tableId} AND deleted = 0")
    Integer countByTableId(@Param("tableId") Long tableId);
}
