package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import java.util.List;

@Mapper
public interface SmartTableRecordMapper extends BaseMapper<SmartTableRecord> {

    @Select("SELECT id, table_id, data, created_by, created_at, updated_at, deleted FROM smart_table_records WHERE table_id = #{tableId} AND deleted = 0 ORDER BY created_at ASC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "data", property = "data", typeHandler = JacksonTypeHandler.class),
        @Result(column = "created_by", property = "createdBy"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    List<SmartTableRecord> selectByTableId(@Param("tableId") Long tableId);

    @Select("SELECT id, table_id, data, created_by, created_at, updated_at, deleted FROM smart_table_records WHERE table_id = #{tableId} AND JSON_UNQUOTE(JSON_EXTRACT(data, '$._source')) = 'form' AND CAST(JSON_UNQUOTE(JSON_EXTRACT(data, '$._formId')) AS UNSIGNED) = #{formId} AND deleted = 0 ORDER BY created_at DESC")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "table_id", property = "tableId"),
        @Result(column = "data", property = "data", typeHandler = JacksonTypeHandler.class),
        @Result(column = "created_by", property = "createdBy"),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt"),
        @Result(column = "deleted", property = "deleted")
    })
    List<SmartTableRecord> selectByFormId(@Param("tableId") Long tableId, @Param("formId") Long formId);

    @Select("SELECT COUNT(*) FROM smart_table_records WHERE table_id = #{tableId} AND deleted = 0")
    Integer countByTableId(@Param("tableId") Long tableId);
}
