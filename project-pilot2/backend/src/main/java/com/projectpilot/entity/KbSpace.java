package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 知识库空间实体类 (借鉴 MM-Wiki 的 Space 模型)
 * 对应 MM-Wiki 的 space 表
 */
@Data
@TableName("kb_spaces")
public class KbSpace {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 空间名称
     * 对应 MM-Wiki 的 name 字段
     */
    private String name;
    
    /**
     * 图标
     * 对应 MM-Wiki 的 icon 字段
     */
    private String icon;
    
    /**
     * 描述
     * 对应 MM-Wiki 的 description 字段
     */
    private String description;
    
    /**
     * 访问级别 (public/private/team)
     * 对应 MM-Wiki 的 visit_level 字段
     */
    private String accessLevel;
    
    /**
     * 是否允许分享
     * 对应 MM-Wiki 的 share 字段
     */
    private Boolean allowShare;
    
    /**
     * 是否允许下载
     * 对应 MM-Wiki 的 download 字段
     */
    private Boolean allowDownload;
    
    /**
     * 标签 (JSON 数组)
     * 对应 MM-Wiki 的 tags 字段
     */
    private String tags;
    
    /**
     * 创建人ID
     * 对应 MM-Wiki 的 create_user_id 字段
     */
    private Long creatorId;
    
    /**
     * 文档数量 (非数据库字段)
     */
    @TableField(exist = false)
    private Integer documentCount;
    
    /**
     * 创建时间
     * 对应 MM-Wiki 的 create_time 字段
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     * 对应 MM-Wiki 的 update_time 字段
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    
    /**
     * 软删除标记
     * 对应 MM-Wiki 的 is_delete 字段
     */
    @TableLogic
    private Integer deleted;
}
