package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ProjectMapper extends BaseMapper<Project> {

    @Select("SELECT AVG(health_score) AS avgHealth, SUM(budget) AS totalBudget, " +
            "SUM(actual_cost) AS totalActualCost FROM projects WHERE deleted=0")
    Map<String, Object> selectFinancialAggregates();

    @Select("SELECT DISTINCT client_id FROM projects WHERE deleted=0 AND status='进行中' AND client_id IS NOT NULL")
    List<Long> selectActiveClientIds();

    /**
     * 优化Dashboard统计查询 - 一次SQL获取所有统计数据
     */
    @Select("SELECT " +
            "COUNT(*) as total_count, " +
            "type, " +
            "status, " +
            "COUNT(CASE WHEN health_score < 60 THEN 1 END) as high_risk_count, " +
            "AVG(health_score) as avg_health_score " +
            "FROM projects " +
            "WHERE creator_user_id = #{userId} AND deleted = 0 " +
            "GROUP BY type, status")
    List<Map<String, Object>> selectDashboardStats(@Param("userId") Long userId);

    @Select("SELECT " +
            "COUNT(*) as total_count, " +
            "type, " +
            "status, " +
            "COUNT(CASE WHEN health_score < 60 THEN 1 END) as high_risk_count, " +
            "AVG(health_score) as avg_health_score " +
            "FROM projects " +
            "WHERE deleted = 0 " +
            "GROUP BY type, status")
    List<Map<String, Object>> selectDashboardStatsAll();

    /**
     * 获取高风险项目列表（优化版）
     */
    @Select("SELECT id, name, type, status, health_score, created_at " +
            "FROM projects " +
            "WHERE creator_user_id = #{userId} AND deleted = 0 AND health_score < 60 " +
            "ORDER BY health_score ASC " +
            "LIMIT 5")
    List<Map<String, Object>> selectHighRiskProjects(@Param("userId") Long userId);

    @Select("SELECT id, name, type, status, health_score, created_at " +
            "FROM projects " +
            "WHERE deleted = 0 AND health_score < 60 " +
            "ORDER BY health_score ASC " +
            "LIMIT 5")
    List<Map<String, Object>> selectHighRiskProjectsAll();

    /**
     * 批量查询项目及其客户信息（解决N+1问题）
     */
    @Select("SELECT p.*, c.name as client_name, c.organization as client_organization " +
            "FROM projects p " +
            "LEFT JOIN clients c ON p.client_id = c.id AND c.deleted = 0 " +
            "WHERE p.creator_user_id = #{userId} AND p.deleted = 0 " +
            "<if test='type != null and type != \"\"'> AND p.type = #{type} </if>" +
            "<if test='status != null and status != \"\"'> AND p.status = #{status} </if>" +
            "ORDER BY p.created_at DESC " +
            "LIMIT #{offset}, #{size}")
    List<Map<String, Object>> selectProjectsWithClient(@Param("userId") Long userId,
                                                       @Param("type") String type,
                                                       @Param("status") String status,
                                                       @Param("offset") int offset,
                                                       @Param("size") int size);
}
