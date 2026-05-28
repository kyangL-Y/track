package com.projectpilot.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 空间 DTO (数据传输对象)
 */
@Data
public class SpaceDTO {
    
    /**
     * 空间名称
     */
    @NotBlank(message = "空间名称不能为空")
    @Size(max = 100, message = "空间名称长度不能超过100")
    private String name;
    
    /**
     * 图标
     */
    @Size(max = 50, message = "图标长度不能超过50")
    private String icon;
    
    /**
     * 描述
     */
    private String description;
    
    /**
     * 访问级别 (public/private/team)
     */
    private String accessLevel;
    
    /**
     * 是否允许分享
     */
    private Boolean allowShare;
    
    /**
     * 是否允许下载
     */
    private Boolean allowDownload;
    
    /**
     * 标签
     */
    private List<String> tags;
}
