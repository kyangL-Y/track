package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.dto.MeetingScheduleRequest;
import com.projectpilot.dto.MeetingTranscriptRequest;
import com.projectpilot.dto.RecordingUrlRequest;
import com.projectpilot.entity.AiMeeting;
import com.projectpilot.service.AiMeetingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai/meetings")
@RequiredArgsConstructor
public class AiMeetingController {

    private final AiMeetingService meetingService;

    /**
     * 创建会议
     */
    @PostMapping
    public Result<AiMeeting> createMeeting(
            @RequestBody AiMeeting meeting,
            @AuthenticationPrincipal UserDetails userDetails) {
        AiMeeting created = meetingService.createMeeting(meeting, getCurrentUserId(userDetails));
        return Result.success(created);
    }

    /**
     * 生成会议议程
     */
    @PostMapping("/{meetingId}/agenda")
    public Result<String> generateAgenda(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal UserDetails userDetails) {
        String agenda = meetingService.generateAgenda(meetingId, getCurrentUserId(userDetails));
        return Result.success(agenda);
    }

    /**
     * 转写会议录音
     */
    @PostMapping("/transcribe")
    public Result<String> transcribeRecording(@Valid @RequestBody RecordingUrlRequest request) {
        String transcript = meetingService.transcribeRecording(request.getRecordingUrl());
        return Result.success(transcript);
    }

    /**
     * 生成会议摘要
     */
    @PostMapping("/summary")
    public Result<String> generateSummary(@Valid @RequestBody MeetingTranscriptRequest request) {
        String summary = meetingService.generateSummary(request.getTranscript());
        return Result.success(summary);
    }

    /**
     * 提取行动项
     */
    @PostMapping("/extract-actions")
    public Result<List<Map<String, Object>>> extractActionItems(@Valid @RequestBody MeetingTranscriptRequest request) {
        List<Map<String, Object>> actionItems = meetingService.extractActionItems(request.getTranscript(), request.getContext());
        return Result.success(actionItems);
    }

    /**
     * 安排会议
     */
    @PostMapping("/schedule")
    public Result<Map<String, Object>> scheduleMeeting(
            @Valid @RequestBody MeetingScheduleRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Map<String, Object> schedule = meetingService.scheduleMeeting(
                request.getProjectId(),
                request.getParticipantIds(),
                request.getDuration(),
                getCurrentUserId(userDetails));
        return Result.success(schedule);
    }

    /**
     * 发送会议提醒
     */
    @PostMapping("/{meetingId}/remind")
    public Result<?> sendMeetingReminders(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal UserDetails userDetails) {
        meetingService.sendMeetingReminders(meetingId, getCurrentUserId(userDetails));
        return Result.success();
    }

    /**
     * 分析会议效率
     */
    @GetMapping("/{meetingId}/efficiency")
    public Result<Map<String, Object>> analyzeMeetingEfficiency(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Map<String, Object> analysis = meetingService.analyzeMeetingEfficiency(meetingId, getCurrentUserId(userDetails));
        return Result.success(analysis);
    }

    /**
     * 获取会议历史
     */
    @GetMapping("/history/{projectId}")
    public Result<List<Map<String, Object>>> getMeetingHistory(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UserDetails userDetails) {
        List<Map<String, Object>> history = meetingService.getMeetingHistory(projectId, limit, getCurrentUserId(userDetails));
        return Result.success(history);
    }

    /**
     * AI会议助手
     */
    @PostMapping("/{meetingId}/ask")
    public Result<String> askMeetingAssistant(
            @PathVariable Long meetingId,
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        String question = request.get("question");
        String answer = meetingService.askMeetingAssistant(meetingId, question, getCurrentUserId(userDetails));
        return Result.success(answer);
    }

    /**
     * 生成会议报告
     */
    @GetMapping("/{meetingId}/report")
    public Result<Map<String, Object>> generateMeetingReport(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Map<String, Object> report = meetingService.generateMeetingReport(meetingId, getCurrentUserId(userDetails));
        return Result.success(report);
    }

    private Long getCurrentUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
