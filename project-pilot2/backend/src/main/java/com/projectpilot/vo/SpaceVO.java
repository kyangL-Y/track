package com.projectpilot.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 空间 VO (视图对象)
 */
@Data
public class SpaceVO {
    
    /**
     * 空间ID
     */
    private Long id;
    
    /**
     * 空间名称
     */
    private String name;
    
    /**
     * 图标
     */
    private String icon;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 访问级别
     */
    private String accessLevel;
    
    /**
     * 访问级别标签
     */
    private String accessLevelLabel;
    
    /**
     * 是否允许分享
     */
    private Boolean allowShare;
    
    /**
     * 是否允许下载
     */
    private Boolean allowDownload;
    
    /**
     * 标签列表
     */
    private List<String> tags;
    
    /**
     * 文档数量
     */
    private Integer documentCount;
    
    /**
     * 创建人ID
     */
    private Long creatorId;
    
    /**
     * 创建人姓名
     */
    private String creatorName;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    
    /**
     * 获取访问级别标签
     */
    public String getAccessLevelLabel() {
        if (accessLevel == null) return "";
        switch (accessLevel) {
            case "public": return "公开";
            case "private": return "私有";
            case "team": return "团队";
            default: return accessLevel;
        }
    }
}
