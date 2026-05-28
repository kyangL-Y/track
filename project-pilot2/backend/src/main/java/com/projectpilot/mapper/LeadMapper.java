package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Lead;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 线索 Mapper
 */
@Mapper
public interface LeadMapper extends BaseMapper<Lead> {

    @Select("SELECT status, COUNT(*) AS cnt, SUM(COALESCE(lead_value,0)) AS totalValue " +
            "FROM leads WHERE deleted=0 AND status IN (0,1) GROUP BY status")
    List<Map<String, Object>> selectLeadValueByStatus();
}
