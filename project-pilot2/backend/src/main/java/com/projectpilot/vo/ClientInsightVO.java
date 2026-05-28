package com.projectpilot.vo;

import lombok.Data;
import java.util.List;

/**
 * 客户洞察 VO (商业化差异功能)
 * AI 分析客户历史数据生成的洞察
 */
@Data
public class ClientInsightVO {
    
    /**
     * 客户ID
     */
    private Long clientId;
    
    /**
     * 客户名称
     */
    private String clientName;
    
    /**
     * 客户偏好洞察
     */
    private List<Insight> preferences;
    
    /**
     * 风险预警
     */
    private List<Insight> risks;
    
    /**
     * 机会识别
     */
    private List<Insight> opportunities;
    
    /**
     * 沟通建议
     */
    private List<String> communicationTips;
    
    /**
     * 历史项目模式
     */
    private ProjectPattern projectPattern;
    
    /**
     * 洞察内部类
     */
    @Data
    public static class Insight {
        /**
         * 洞察内容
         */
        private String content;
        
        /**
         * 置信度 (0-1)
         */
        private Double confidence;
        
        /**
         * 来源 (project_id/activity_id)
         */
        private String source;
        
        /**
         * 来源描述
         */
        private String sourceDescription;
    }
    
    /**
     * 项目模式内部类
     */
    @Data
    public static class ProjectPattern {
        /**
         * 偏好的项目类型
         */
        private String preferredProjectType;
        
        /**
         * 平均决策周期（天）
         */
        private Integer avgDecisionDays;
        
        /**
         * 预算敏感度 (low/medium/high)
         */
        private String budgetSensitivity;
        
        /**
         * 需求变更频率 (low/medium/high)
         */
        private String changeFrequency;
        
        /**
         * 偏好的沟通方式
         */
        private String preferredCommunication;
        
        /**
         * 偏好的会议时间
         */
        private String preferredMeetingTime;
    }
}
