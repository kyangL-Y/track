package com.projectpilot.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 仪表盘服务接口
 */
public interface DashboardService {

    /**
     * 获取整体统计数据
     */
    Map<String, Object> getOverallStats(LocalDate startDate, LocalDate endDate);

    /**
     * 获取营收统计
     */
    Map<String, Object> getRevenueStats(LocalDate startDate, LocalDate endDate);

    /**
     * 获取线索统计（按月）
     */
    Map<String, Object> getTotalLeadsStats(LocalDate startDate, LocalDate endDate);

    /**
     * 获取热门产品
     */
    List<Map<String, Object>> getTopProducts(LocalDate startDate, LocalDate endDate, int limit);

    /**
     * 获取热门客户
     */
    List<Map<String, Object>> getTopPersons(LocalDate startDate, LocalDate endDate, int limit);

    /**
     * 获取各阶段线索数
     */
    List<Map<String, Object>> getLeadsByStages(LocalDate startDate, LocalDate endDate);

    /**
     * 获取各来源营收
     */
    List<Map<String, Object>> getRevenueBySources(LocalDate startDate, LocalDate endDate);

    /**
     * 获取各类型营收
     */
    List<Map<String, Object>> getRevenueByTypes(LocalDate startDate, LocalDate endDate);
}
