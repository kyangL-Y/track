package com.projectpilot.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RecordingUrlRequest {
    @NotBlank(message = "录音URL不能为空")
    private String recordingUrl;
}
