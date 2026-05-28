package com.projectpilot.vo;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 客户详情 VO
 * 包含客户基本信息、项目列表、活动记录等
 */
@Data
public class ClientDetailVO {
    
    /**
     * 客户基本信息
     */
    private ClientVO client;
    
    /**
     * 关联的项目列表
     */
    private List<ProjectSimpleVO> projects;
    
    /**
     * 最近的活动记录
     */
    private List<ClientActivityVO> recentActivities;
    
    /**
     * 客户偏好
     */
    private Map<String, Object> preferences;
    
    /**
     * 项目统计
     */
    private ProjectStatistics projectStats;
    
    /**
     * 项目统计内部类
     */
    @Data
    public static class ProjectStatistics {
        /**
         * 总项目数
         */
        private Integer total;
        
        /**
         * 进行中项目数
         */
        private Integer inProgress;
        
        /**
         * 已完成项目数
         */
        private Integer completed;
        
        /**
         * 延期项目数
         */
        private Integer delayed;
        
        /**
         * 平均项目周期（天）
         */
        private Double avgDuration;
        
        /**
         * 平均项目预算
         */
        private Double avgBudget;
    }
}
