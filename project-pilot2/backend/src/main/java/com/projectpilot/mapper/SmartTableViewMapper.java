package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableView;
import org.apache.ibatis.annotations.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.util.List;

@Mapper
public interface SmartTableViewMapper extends BaseMapper<SmartTableView> {

    @Select("SELECT id, table_id, name, view_type, config, sort_order, is_default, created_at, updated_at, deleted FROM smart_table_views WHERE table_id = #{tableId} AND deleted = 0 ORDER BY sort_order ASC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "view_type", property = "viewType"),
        @Result(column = "config", property = "config", typeHandler = JacksonTypeHandler.class),
        @Result(column = "sort_order", property = "sortOrder"),
        @Result(column = "is_default", property = "isDefault"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    List<SmartTableView> selectByTableId(@Param("tableId") Long tableId);

    @Select("SELECT id, table_id, name, view_type, config, sort_order, is_default, created_at, updated_at, deleted FROM smart_table_views WHERE table_id = #{tableId} AND is_default = 1 AND deleted = 0 LIMIT 1")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "name", property = "name"),
        @Result(column = "view_type", property = "viewType"),
        @Result(column = "config", property = "config", typeHandler = JacksonTypeHandler.class),
        @Result(column = "sort_order", property = "sortOrder"),
        @Result(column = "is_default", property = "isDefault"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    SmartTableView selectDefaultView(@Param("tableId") Long tableId);
}
