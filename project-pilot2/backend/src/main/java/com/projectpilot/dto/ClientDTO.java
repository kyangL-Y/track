package com.projectpilot.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 客户 DTO (数据传输对象)
 * 用于接收前端请求参数
 */
@Data
public class ClientDTO {
    
    /**
     * 客户名称
     */
    @NotBlank(message = "客户名称不能为空")
    @Size(max = 100, message = "客户名称长度不能超过100")
    private String name;
    
    /**
     * 邮箱列表
     */
    private List<String> emails;
    
    /**
     * 联系电话列表
     */
    private List<String> contactNumbers;
    
    /**
     * 职位
     */
    @Size(max = 100, message = "职位长度不能超过100")
    private String jobTitle;
    
    /**
     * 所属组织/公司
     */
    @Size(max = 200, message = "组织名称长度不能超过200")
    private String organization;
    
    /**
     * 行业
     */
    @Size(max = 50, message = "行业长度不能超过50")
    private String industry;
    
    /**
     * 战略等级 (S/A/B/C)
     */
    private String strategicLevel;
    
    /**
     * 客户标签
     */
    private List<String> tags;
    
    /**
     * 负责人ID
     */
    private Long userId;
    
    /**
     * 备注
     */
    private String remark;
}
