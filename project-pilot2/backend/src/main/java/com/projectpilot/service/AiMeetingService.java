package com.projectpilot.service;

import com.projectpilot.entity.AiMeeting;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface AiMeetingService extends IService<AiMeeting> {

    /**
     * 创建会议
     */
    AiMeeting createMeeting(AiMeeting meeting, Long currentUserId);

    /**
     * 生成会议议程
     */
    String generateAgenda(Long meetingId, Long currentUserId);

    /**
     * 转写会议录音
     */
    String transcribeRecording(String recordingUrl);

    /**
     * 生成会议摘要
     */
    String generateSummary(String transcript);

    /**
     * 提取行动项
     */
    List<Map<String, Object>> extractActionItems(String transcript, Map<String, Object> context);

    /**
     * 安排会议
     */
    Map<String, Object> scheduleMeeting(Long projectId, List<Long> participantIds, String duration, Long currentUserId);

    /**
     * 发送会议提醒
     */
    void sendMeetingReminders(Long meetingId, Long currentUserId);

    /**
     * 分析会议效率
     */
    Map<String, Object> analyzeMeetingEfficiency(Long meetingId, Long currentUserId);

    /**
     * 获取会议历史
     */
    List<Map<String, Object>> getMeetingHistory(Long projectId, int limit, Long currentUserId);

    /**
     * AI会议助手
     */
    String askMeetingAssistant(Long meetingId, String question, Long currentUserId);

    /**
     * 生成会议报告
     */
    Map<String, Object> generateMeetingReport(Long meetingId, Long currentUserId);
}
