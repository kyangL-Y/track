package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Client;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 客户 Mapper 接口
 * 借鉴 Krayin CRM 的 PersonRepository
 */
@Mapper
public interface ClientMapper extends BaseMapper<Client> {
    
    /**
     * 根据标签查询客户
     * 对应 Krayin 的 Person::tags() 关联查询
     */
    @Select("<script>" +
            "SELECT DISTINCT c.* FROM clients c " +
            "INNER JOIN client_tags ct ON c.id = ct.client_id " +
            "WHERE c.deleted = 0 AND ct.tag_name IN " +
            "<foreach collection='tagNames' item='tag' open='(' separator=',' close=')'>" +
            "#{tag}" +
            "</foreach>" +
            "</script>")
    List<Client> selectByTags(@Param("tagNames") List<String> tagNames);
    
    /**
     * 查询客户及其项目统计
     * 商业化差异功能
     */
    @Select("SELECT c.*, " +
            "COUNT(DISTINCT p.id) as project_count, " +
            "SUM(CASE WHEN p.status = '已完成' THEN 1 ELSE 0 END) as success_project_count " +
            "FROM clients c " +
            "LEFT JOIN projects p ON c.id = p.client_id AND p.deleted = 0 " +
            "WHERE c.id = #{clientId} AND c.deleted = 0 " +
            "GROUP BY c.id")
    Client selectWithProjectStats(@Param("clientId") Long clientId);

    /**
     * 查询客户详情及关联项目（一次查询解决N+1问题）
     */
    @Select("SELECT c.*, p.id as project_id, p.name as project_name, p.status as project_status, " +
            "p.start_date as project_start_date, p.end_date as project_end_date, p.created_at as project_created_at " +
            "FROM clients c " +
            "LEFT JOIN projects p ON c.id = p.client_id AND p.deleted = 0 " +
            "WHERE c.id = #{clientId} AND c.deleted = 0 " +
            "ORDER BY p.created_at DESC")
    List<Map<String, Object>> selectClientWithProjects(@Param("clientId") Long clientId);

    /**
     * 批量查询客户的沟通记录（优化N+1）
     */
    @Select("<script>" +
            "SELECT cc.*, c.name as client_name " +
            "FROM client_communications cc " +
            "INNER JOIN clients c ON cc.client_id = c.id " +
            "WHERE cc.client_id IN " +
            "<foreach collection='clientIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            " AND cc.deleted = 0 " +
            "ORDER BY cc.client_id, cc.created_at DESC " +
            "</script>")
    List<Map<String, Object>> selectCommunicationsByClientIds(@Param("clientIds") List<Long> clientIds);
    
    /**
     * 查询客户列表（带项目统计）
     */
    Page<Client> selectPageWithStats(Page<Client> page, @Param("keyword") String keyword);
    
    /**
     * 更新客户健康分
     * 商业化差异功能
     */
    @Update("UPDATE clients SET health_score = #{healthScore}, updated_at = NOW() " +
            "WHERE id = #{clientId}")
    int updateHealthScore(@Param("clientId") Long clientId, @Param("healthScore") Integer healthScore);

    /**
     * 查询客户活动记录（最近 20 条）
     */
    @Select("SELECT * FROM client_activities " +
            "WHERE client_id = #{clientId} AND deleted = 0 " +
            "ORDER BY created_at DESC LIMIT 20")
    List<Map<String, Object>> selectClientActivities(@Param("clientId") Long clientId);
}
