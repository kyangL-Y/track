package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.Map;

@Data
public class MeetingTranscriptRequest {
    @NotBlank(message = "内容不能为空")
    private String transcript;
    private Map<String, Object> context;
}
