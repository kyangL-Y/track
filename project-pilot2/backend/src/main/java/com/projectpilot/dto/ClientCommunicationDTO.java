package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客户沟通记录 DTO
 */
@Data
public class ClientCommunicationDTO {

    @NotNull(message = "沟通时间不能为空")
    private LocalDateTime commTime;

    @NotBlank(message = "沟通方式不能为空")
    @Size(max = 20, message = "沟通方式长度不能超过20")
    private String commMethod;

    @NotBlank(message = "沟通摘要不能为空")
    @Size(max = 500, message = "沟通摘要长度不能超过500")
    private String summary;

    private String content;

    private Long followUpUserId;

    private Long projectId;
}
