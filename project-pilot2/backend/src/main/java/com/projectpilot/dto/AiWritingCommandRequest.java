package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.Map;

@Data
public class AiWritingCommandRequest {
    @NotBlank(message = "命令不能为空")
    private String command;

    @NotBlank(message = "内容不能为空")
    private String content;

    private Map<String, Object> params;
}
