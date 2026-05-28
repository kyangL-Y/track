package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableTemplate;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface SmartTableTemplateMapper extends BaseMapper<SmartTableTemplate> {

    @Select("SELECT * FROM smart_table_templates ORDER BY category, id")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "name", property = "name"),
        @Result(column = "icon", property = "icon"),
        @Result(column = "description", property = "description"),
        @Result(column = "category", property = "category"),
        @Result(column = "fields", property = "fields", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "views", property = "views", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "sample_records", property = "sampleRecords", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt")
    })
    List<SmartTableTemplate> selectAll();

    @Select("SELECT * FROM smart_table_templates WHERE category = #{category} ORDER BY id")
    @Results({
        @Result(column = "id", property = "id"),
        @Result(column = "name", property = "name"),
        @Result(column = "icon", property = "icon"),
        @Result(column = "description", property = "description"),
        @Result(column = "category", property = "category"),
        @Result(column = "fields", property = "fields", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "views", property = "views", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "sample_records", property = "sampleRecords", typeHandler = com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler.class),
        @Result(column = "created_at", property = "createdAt"),
        @Result(column = "updated_at", property = "updatedAt")
    })
    List<SmartTableTemplate> selectByCategory(@Param("category") String category);
}
