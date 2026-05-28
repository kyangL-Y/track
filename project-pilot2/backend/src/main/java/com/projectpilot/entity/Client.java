package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 客户实体类 (借鉴 Krayin CRM 的 Person 模型)
 * 对应 Krayin 的 persons 表
 */
@Data
@TableName("clients")
public class Client {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 客户名称
     */
    private String name;
    
    /**
     * 邮箱列表 (JSON 格式存储)
     * 对应 Krayin 的 emails 字段
     */
    private String emails;
    
    /**
     * 联系电话列表 (JSON 格式存储)
     * 对应 Krayin 的 contact_numbers 字段
     */
    private String contactNumbers;
    
    /**
     * 职位
     * 对应 Krayin 的 job_title 字段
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
     * 商业化差异功能
     */
    private String strategicLevel;
    
    /**
     * 客户健康分 (0-100)
     * 商业化差异功能
     */
    private Integer healthScore;
    
    /**
     * 客户偏好 (JSON 格式)
     * 商业化差异功能 - 记录客户习惯
     */
    private String preferences;
    
    /**
     * 客户标签 (JSON 数组)
     * 对应 Krayin 的 tags 关联
     */
    private String tags;
    
    /**
     * 负责人ID
     * 对应 Krayin 的 user_id
     */
    private Long userId;
    
    /**
     * 创建人ID
     */
    private Long creatorId;
    
    /**
     * 备注
     */
    private String remark;
    
    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    
    /**
     * 软删除标记
     */
    @TableLogic
    private Integer deleted;
    
    /**
     * 关联的项目列表 (非数据库字段)
     */
    @TableField(exist = false)
    private List<Project> projects;
    
    /**
     * 项目总数 (非数据库字段)
     */
    @TableField(exist = false)
    private Integer projectCount;
    
    /**
     * 成功项目数 (非数据库字段)
     */
    @TableField(exist = false)
    private Integer successProjectCount;
}
