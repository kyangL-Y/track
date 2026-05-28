package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableFormulaCache;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SmartTableFormulaCacheMapper extends BaseMapper<SmartTableFormulaCache> {

    @Select("SELECT * FROM smart_table_formula_cache WHERE table_id = #{tableId} AND record_id = #{recordId} AND field_id = #{fieldId}")
    SmartTableFormulaCache selectByCacheKey(@Param("tableId") Long tableId, @Param("recordId") Long recordId, @Param("fieldId") Long fieldId);

    @Select("SELECT * FROM smart_table_formula_cache WHERE table_id = #{tableId} AND record_id = #{recordId}")
    java.util.List<SmartTableFormulaCache> selectByTableAndRecord(@Param("tableId") Long tableId, @Param("recordId") Long recordId);
}