package com.projectpilot.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 文档 VO (视图对象)
 */
@Data
public class DocumentVO {
    
    /**
     * 文档ID
     */
    private Long id;
    
    /**
     * 所属空间ID
     */
    private Long spaceId;
    
    /**
     * 空间名称
     */
    private String spaceName;
    
    /**
     * 父文档ID
     */
    private Long parentId;
    
    /**
     * 文档标题
     */
    private String title;
    
    /**
     * Markdown 内容
     */
    private String content;
    
    /**
     * HTML 内容
     */
    private String contentHtml;
    
    /**
     * 文档类型 (1=页面, 2=目录)
     */
    private Integer type;
    
    /**
     * 文档类型标签
     */
    private String typeLabel;
    
    /**
     * 文档路径
     */
    private String path;
    
    /**
     * 排序序号
     */
    private Integer sortOrder;
    
    /**
     * 浏览次数
     */
    private Integer viewCount;
    
    /**
     * 当前版本号
     */
    private Integer version;
    
    /**
     * 创建人ID
     */
    private Long creatorId;
    
    /**
     * 创建人姓名
     */
    private String creatorName;
    
    /**
     * 最后编辑人ID
     */
    private Long lastEditorId;
    
    /**
     * 最后编辑人姓名
     */
    private String lastEditorName;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 是否已收藏
     */
    private Boolean isFavorite;
    
    /**
     * 关联的项目数量
     */
    private Integer relatedProjectCount;
    
    /**
     * 获取文档类型标签
     */
    public String getTypeLabel() {
        if (type == null) return "";
        return type == 1 ? "页面" : "目录";
    }
}
