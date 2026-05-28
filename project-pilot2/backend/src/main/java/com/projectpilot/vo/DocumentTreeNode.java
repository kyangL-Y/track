package com.projectpilot.vo;

import lombok.Data;
import java.util.List;

/**
 * 文档树节点 VO
 * 用于展示文档的树形结构
 */
@Data
public class DocumentTreeNode {
    
    /**
     * 文档ID
     */
    private Long id;
    
    /**
     * 文档标题
     */
    private String title;
    
    /**
     * 父文档ID
     */
    private Long parentId;
    
    /**
     * 文档类型 (1=页面, 2=目录)
     */
    private Integer type;
    
    /**
     * 排序序号
     */
    private Integer sortOrder;
    
    /**
     * 浏览次数
     */
    private Integer viewCount;
    
    /**
     * 图标
     */
    private String icon;
    
    /**
     * 子节点列表
     */
    private List<DocumentTreeNode> children;
    
    /**
     * 是否有子节点
     */
    private Boolean hasChildren;
    
    /**
     * 获取图标
     */
    public String getIcon() {
        if (icon != null) return icon;
        return type != null && type == 2 ? "folder" : "document";
    }
    
    /**
     * 是否有子节点
     */
    public Boolean getHasChildren() {
        return children != null && !children.isEmpty();
    }
}
