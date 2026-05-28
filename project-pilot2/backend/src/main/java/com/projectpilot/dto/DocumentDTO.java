package com.projectpilot.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 文档 DTO (数据传输对象)
 * 用于接收前端请求参数
 */
@Data
public class DocumentDTO {
    
    /**
     * 文档ID (更新时需要)
     */
    private Long id;
    
    /**
     * 所属空间ID
     */
    @NotNull(message = "空间ID不能为空")
    private Long spaceId;
    
    /**
     * 父文档ID (0表示根文档)
     */
    private Long parentId = 0L;
    
    /**
     * 文档标题
     */
    @NotBlank(message = "文档标题不能为空")
    @Size(max = 200, message = "文档标题长度不能超过200")
    private String title;
    
    /**
     * Markdown 内容
     */
    private String content;
    
    /**
     * 文档类型 (1=页面, 2=目录)
     */
    private Integer type = 1;
    
    /**
     * 变更说明 (用于版本记录)
     */
    @Size(max = 500, message = "变更说明长度不能超过500")
    private String changeLog;
}
