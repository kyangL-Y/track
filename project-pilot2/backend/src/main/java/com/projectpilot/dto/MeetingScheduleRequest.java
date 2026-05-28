package com.projectpilot.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.util.List;

@Data
public class MeetingScheduleRequest {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;
    private List<Long> participantIds;
    private String duration;
}
