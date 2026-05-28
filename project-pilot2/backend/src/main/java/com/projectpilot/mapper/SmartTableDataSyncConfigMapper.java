package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTableDataSyncConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SmartTableDataSyncConfigMapper extends BaseMapper<SmartTableDataSyncConfig> {

    @Select("SELECT * FROM smart_table_data_sync_configs WHERE table_id = #{tableId} AND deleted = 0 LIMIT 1")
    SmartTableDataSyncConfig selectByTableId(@Param("tableId") Long tableId);
}
