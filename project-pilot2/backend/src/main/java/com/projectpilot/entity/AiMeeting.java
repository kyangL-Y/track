package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = false)
@TableName("ai_meetings")
public class AiMeeting {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @TableField("title")
    private String title;

    @TableField("description")
    private String description;

    @TableField("project_id")
    private Long projectId;

    @TableField("scheduled_start")
    private LocalDateTime scheduledStart;

    @TableField("scheduled_end")
    private LocalDateTime scheduledEnd;

    @TableField("actual_start")
    private LocalDateTime actualStart;

    @TableField("actual_end")
    private LocalDateTime actualEnd;

    @TableField("status")
    private String status; // scheduled/ongoing/completed/cancelled

    @TableField("meeting_url")
    private String meetingUrl;

    @TableField("recording_url")
    private String recordingUrl;

    @TableField("transcript")
    private String transcript;

    @TableField("summary")
    private String summary;

    @TableField("action_items")
    private String actionItems;

    @TableField("participants")
    private String participants; // JSON

    @TableField("created_by")
    private Long createdBy;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}