package com.projectpilot.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 客户 VO (视图对象)
 * 用于返回给前端的数据
 */
@Data
public class ClientVO {
    
    /**
     * 客户ID
     */
    private Long id;
    
    /**
     * 客户名称
     */
    private String name;
    
    /**
     * 邮箱列表
     */
    private List<String> emailList;
    
    /**
     * 联系电话列表
     */
    private List<String> contactNumberList;
    
    /**
     * 职位
     */
    private String jobTitle;
    
    /**
     * 所属组织/公司
     */
    private String organization;
    
    /**
     * 行业
     */
    private String industry;
    
    /**
     * 战略等级 (S/A/B/C)
     */
    private String strategicLevel;
    
    /**
     * 战略等级标签
     */
    private String strategicLevelLabel;
    
    /**
     * 客户健康分 (0-100)
     */
    private Integer healthScore;
    
    /**
     * 健康状态 (healthy/warning/danger)
     */
    private String healthStatus;
    
    /**
     * 客户标签
     */
    private List<String> tags;
    
    /**
     * 负责人ID
     */
    private Long userId;
    
    /**
     * 负责人姓名
     */
    private String userName;
    
    /**
     * 项目总数
     */
    private Integer projectCount;
    
    /**
     * 成功项目数
     */
    private Integer successProjectCount;
    
    /**
     * 项目成功率
     */
    private Double successRate;
    
    /**
     * 备注
     */
    private String remark;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 获取战略等级标签
     */
    public String getStrategicLevelLabel() {
        if (strategicLevel == null) return "";
        switch (strategicLevel) {
            case "S": return "战略级";
            case "A": return "重要";
            case "B": return "普通";
            case "C": return "一般";
            default: return strategicLevel;
        }
    }
    
    /**
     * 获取健康状态
     */
    public String getHealthStatus() {
        if (healthScore == null) return "unknown";
        if (healthScore >= 80) return "healthy";
        if (healthScore >= 60) return "warning";
        return "danger";
    }
    
    /**
     * 计算项目成功率
     */
    public Double getSuccessRate() {
        if (projectCount == null || projectCount == 0) return 0.0;
        if (successProjectCount == null) return 0.0;
        return (double) successProjectCount / projectCount * 100;
    }
}
