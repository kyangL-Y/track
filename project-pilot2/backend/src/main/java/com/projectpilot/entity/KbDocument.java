package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 知识库文档实体类 (借鉴 MM-Wiki 的 Document 模型)
 * 对应 MM-Wiki 的 document 表
 */
@Data
@TableName("kb_documents")
public class KbDocument {
    
    /**
     * 主键ID
     * 对应 MM-Wiki 的 document_id 字段
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 所属空间ID
     * 对应 MM-Wiki 的 space_id 字段
     */
    private Long spaceId;
    
    /**
     * 父文档ID (0表示根文档)
     * 对应 MM-Wiki 的 parent_id 字段
     */
    private Long parentId;
    
    /**
     * 文档标题
     * 对应 MM-Wiki 的 name 字段
     */
    private String title;
    
    /**
     * Markdown 内容
     * 对应 MM-Wiki 的 content 字段
     */
    @TableField(value = "content", jdbcType = org.apache.ibatis.type.JdbcType.LONGVARCHAR)
    private String content;
    
    /**
     * HTML 内容缓存
     * 对应 MM-Wiki 的 content_html 字段
     */
    @TableField(value = "content_html", jdbcType = org.apache.ibatis.type.JdbcType.LONGVARCHAR)
    private String contentHtml;
    
    /**
     * 文档类型 (1=页面, 2=目录)
     * 对应 MM-Wiki 的 type 字段
     */
    private Integer type;
    
    /**
     * 文档路径 (父文档ID链)
     * 对应 MM-Wiki 的 path 字段
     */
    private String path;
    
    /**
     * 排序序号
     * 对应 MM-Wiki 的 sequence 字段
     */
    private Integer sortOrder;
    
    /**
     * 浏览次数
     * 对应 MM-Wiki 的 view_count 字段
     */
    private Integer viewCount;
    
    /**
     * 当前版本号
     * 对应 MM-Wiki 的 version 字段
     */
    private Integer version;
    
    /**
     * 创建人ID
     * 对应 MM-Wiki 的 create_user_id 字段
     */
    private Long creatorId;
    
    /**
     * 最后编辑人ID
     * 对应 MM-Wiki 的 edit_user_id 字段
     */
    private Long lastEditorId;
    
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
    
    /**
     * 空间名称 (非数据库字段)
     */
    @TableField(exist = false)
    private String spaceName;
    
    /**
     * 创建人名称 (非数据库字段)
     */
    @TableField(exist = false)
    private String creatorName;
    
    /**
     * 最后编辑人名称 (非数据库字段)
     */
    @TableField(exist = false)
    private String lastEditorName;
}
