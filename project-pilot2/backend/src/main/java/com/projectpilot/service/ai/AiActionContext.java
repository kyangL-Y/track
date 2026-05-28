package com.projectpilot.service.ai;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AiActionContext {
    private Long userId;
    private String sessionId;
}
