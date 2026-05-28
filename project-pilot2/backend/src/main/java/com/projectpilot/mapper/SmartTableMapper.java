package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface SmartTableMapper extends BaseMapper<SmartTable> {

    @Select("SELECT * FROM smart_tables WHERE deleted = 0 ORDER BY created_at DESC")
    List<SmartTable> selectAllTables();

    @Select("SELECT * FROM smart_tables WHERE space_id = #{spaceId} AND deleted = 0 ORDER BY created_at DESC")
    List<SmartTable> selectBySpaceId(@Param("spaceId") Long spaceId);

    @Select("SELECT * FROM smart_tables WHERE created_by = #{userId} AND deleted = 0 ORDER BY created_at DESC")
    List<SmartTable> selectByCreator(@Param("userId") Long userId);

    /**
     * 查询表格及其字段信息（解决N+1问题）
     */
    @Select("SELECT st.*, stf.id as field_id, stf.name as field_name, stf.type as field_type, " +
            "stf.sort_order as field_sort_order, stf.is_required as field_required " +
            "FROM smart_tables st " +
            "LEFT JOIN smart_table_fields stf ON st.id = stf.table_id AND stf.deleted = 0 " +
            "WHERE st.id = #{tableId} AND st.deleted = 0 " +
            "ORDER BY stf.sort_order ASC")
    List<Map<String, Object>> selectTableWithFields(@Param("tableId") Long tableId);

    /**
     * 查询记录及其字段关联数据（解决N+1问题）
     */
    @Select("SELECT str.*, stf.name as field_name, stf.type as field_type, " +
            "u.username as creator_name " +
            "FROM smart_table_records str " +
            "LEFT JOIN smart_table_fields stf ON JSON_EXTRACT(str.field_values, CONCAT('$.', stf.id)) IS NOT NULL " +
            "LEFT JOIN users u ON str.created_by = u.id " +
            "WHERE str.table_id = #{tableId} AND str.deleted = 0 " +
            "ORDER BY str.created_at DESC")
    List<Map<String, Object>> selectRecordsWithFieldData(@Param("tableId") Long tableId);

    /**
     * 批量查询用户可见的表格及权限信息
     */
    @Select("SELECT st.*, stm.role as permission_role, " +
            "CASE WHEN st.created_by = #{userId} OR stm.role = 'manager' THEN 1 ELSE 0 END as can_manage " +
            "FROM smart_tables st " +
            "LEFT JOIN smart_table_members stm ON st.id = stm.table_id AND stm.user_id = #{userId} AND stm.deleted = 0 " +
            "WHERE st.deleted = 0 AND (st.created_by = #{userId} OR stm.id IS NOT NULL) " +
            "ORDER BY st.created_at DESC")
    List<Map<String, Object>> selectVisibleTablesWithPermissions(@Param("userId") Long userId);
}
