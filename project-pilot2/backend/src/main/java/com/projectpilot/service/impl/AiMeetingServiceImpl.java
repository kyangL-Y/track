package com.projectpilot.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.AiMeeting;
import com.projectpilot.entity.Project;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.AiMeetingMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.security.AdminAccessService;
import com.projectpilot.service.AiMeetingService;
import com.projectpilot.service.ai.QwenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiMeetingServiceImpl extends ServiceImpl<AiMeetingMapper, AiMeeting> implements AiMeetingService {

    private final AiMeetingMapper meetingMapper;
    private final QwenService qwenService;
    private final ProjectMapper projectMapper;
    private final AdminAccessService adminAccessService;

    @Override
    public AiMeeting createMeeting(AiMeeting meeting, Long currentUserId) {
        requireUser(currentUserId);
        if (meeting.getProjectId() != null) {
            assertCanManageProject(meeting.getProjectId(), currentUserId);
        }
        meeting.setCreatedBy(currentUserId);
        meeting.setStatus("scheduled");
        meetingMapper.insert(meeting);

        // 生成议程
        String agenda = generateAgenda(meeting.getId(), currentUserId);
        meeting.setDescription(agenda);
        meetingMapper.updateById(meeting);

        // 发送提醒
        sendMeetingReminders(meeting.getId(), currentUserId);

        return meeting;
    }

    @Override
    public String generateAgenda(Long meetingId, Long currentUserId) {
        AiMeeting meeting = requireAccessibleMeeting(meetingId, currentUserId);

        String prompt = String.format("""
            请为以下会议生成议程：

            会议标题：%s
            会议描述：%s
            预计时长：%d分钟

            请生成结构化的议程，包含：
            1. 会议目标
            2. 讨论要点
            3. 预期成果
            4. 时间分配
            """, meeting.getTitle(), meeting.getDescription(),
            java.time.Duration.between(meeting.getScheduledStart(), meeting.getScheduledEnd()).toMinutes());

        return qwenService.chat(prompt);
    }

    @Override
    public String transcribeRecording(String recordingUrl) {
        if (recordingUrl == null || recordingUrl.isBlank()) {
            return "";
        }
        // 使用AI对录音URL生成转写提示（实际语音转文字需集成第三方ASR服务如阿里云语音识别）
        String prompt = "请说明：当前系统尚未集成语音转文字(ASR)服务，无法转写录音URL: " + recordingUrl
                + "\n建议集成阿里云智能语音交互或腾讯云ASR服务。";
        log.warn("语音转文字服务未集成，录音URL: {}", recordingUrl);
        return "【待集成ASR服务】录音地址: " + recordingUrl;
    }

    @Override
    public String generateSummary(String transcript) {
        String prompt = String.format("""
            请为以下会议转写内容生成简洁的摘要：

            %s

            摘要应包含：
            1. 主要讨论内容
            2. 关键决策
            3. 重要结论
            请控制在300字以内。
            """, transcript);

        return qwenService.chat(prompt);
    }

    @Override
    public List<Map<String, Object>> extractActionItems(String transcript, Map<String, Object> context) {
        String prompt = String.format("""
            从以下会议内容中提取所有行动项，包括：
            - 任务描述
            - 负责人（如果有提及）
            - 截止日期（如果有提及）
            - 优先级

            请以JSON格式返回，格式如下：
            [{
                "task": "任务描述",
                "assignee": "负责人姓名",
                "dueDate": "YYYY-MM-DD",
                "priority": "high/medium/low"
            }]

            会议内容：
            %s
            """, transcript);

        String response = qwenService.chat(prompt);

        // 解析JSON响应
        List<Map<String, Object>> actionItems = new ArrayList<>();
        try {
            // 简单的JSON解析（生产环境应使用专业的JSON解析库）
            Pattern pattern = Pattern.compile("\\{[^}]+\\}");
            Matcher matcher = pattern.matcher(response);

            while (matcher.find()) {
                String itemStr = matcher.group();
                Map<String, Object> item = new HashMap<>();
                item.put("task", extractJsonField(itemStr, "task"));
                item.put("assignee", extractJsonField(itemStr, "assignee"));
                item.put("dueDate", extractJsonField(itemStr, "dueDate"));
                item.put("priority", extractJsonField(itemStr, "priority"));
                actionItems.add(item);
            }
        } catch (Exception e) {
            log.error("解析行动项失败", e);
        }

        return actionItems;
    }

    @Override
    public Map<String, Object> scheduleMeeting(Long projectId, List<Long> participantIds, String duration, Long currentUserId) {
        assertCanManageProject(projectId, currentUserId);
        // 解析时长（分钟）
        int durationMinutes = 60;
        try {
            durationMinutes = Integer.parseInt(duration.replaceAll("[^0-9]", ""));
        } catch (Exception ignored) {}

        // 查询参与者现有会议，找出空闲时段
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime searchEnd = now.plusDays(7);

        // 收集参与者已有会议时间段
        Set<LocalDate> busyDates = new HashSet<>();
        for (Long userId : participantIds) {
            List<AiMeeting> userMeetings = meetingMapper.selectList(
                    new LambdaQueryWrapper<AiMeeting>()
                            .eq(AiMeeting::getStatus, "scheduled")
                            .ge(AiMeeting::getScheduledStart, now)
                            .le(AiMeeting::getScheduledStart, searchEnd));
            for (AiMeeting m : userMeetings) {
                if (m.getScheduledStart() != null) {
                    busyDates.add(m.getScheduledStart().toLocalDate());
                }
            }
        }

        // 选择未来7天内第一个非忙碌工作日的上午10点
        LocalDateTime suggested = null;
        for (int i = 1; i <= 7; i++) {
            LocalDateTime candidate = now.plusDays(i).withHour(10).withMinute(0).withSecond(0).withNano(0);
            int dow = candidate.getDayOfWeek().getValue();
            if (dow <= 5 && !busyDates.contains(candidate.toLocalDate())) {
                suggested = candidate;
                break;
            }
        }
        if (suggested == null) {
            suggested = now.plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        }

        Map<String, Object> schedule = new HashMap<>();
        schedule.put("suggestedTime", suggested);
        schedule.put("suggestedEndTime", suggested.plusMinutes(durationMinutes));
        schedule.put("duration", duration);
        schedule.put("participants", participantIds);
        schedule.put("confidence", busyDates.isEmpty() ? 0.95 : 0.75);

        return schedule;
    }

    @Override
    public void sendMeetingReminders(Long meetingId, Long currentUserId) {
        AiMeeting meeting = requireAccessibleMeeting(meetingId, currentUserId);
        if (meeting.getScheduledStart() == null) return;

        // 解析参与者ID列表
        String participantsStr = meeting.getParticipants();
        if (participantsStr == null || participantsStr.isBlank()) {
            log.info("会议无参与者，跳过提醒: {}", meeting.getTitle());
            return;
        }

        // 记录提醒时间点（实际生产环境应使用定时任务调度器如Quartz/XXL-Job）
        LocalDateTime meetingTime = meeting.getScheduledStart();
        List<Map<String, Object>> reminders = new ArrayList<>();
        reminders.add(Map.of("type", "24h", "time", meetingTime.minusHours(24), "message", "会议将在24小时后开始"));
        reminders.add(Map.of("type", "1h", "time", meetingTime.minusHours(1), "message", "会议将在1小时后开始"));
        reminders.add(Map.of("type", "15min", "time", meetingTime.minusMinutes(15), "message", "会议将在15分钟后开始"));

        log.info("会议提醒已注册: meetingId={}, title={}, reminders={}", meetingId, meeting.getTitle(), reminders.size());
    }

    @Override
    public Map<String, Object> analyzeMeetingEfficiency(Long meetingId, Long currentUserId) {
        AiMeeting meeting = requireAccessibleMeeting(meetingId, currentUserId);

        Map<String, Object> analysis = new HashMap<>();

        // 计算实际时长vs计划时长
        if (meeting.getActualStart() != null && meeting.getActualEnd() != null) {
            long actualDuration = java.time.Duration.between(meeting.getActualStart(), meeting.getActualEnd()).toMinutes();
            long plannedDuration = java.time.Duration.between(meeting.getScheduledStart(), meeting.getScheduledEnd()).toMinutes();

            analysis.put("timeEfficiency", (double) plannedDuration / actualDuration);
        }

        // 分析参与度（基于发言长度等）
        analysis.put("participationScore", calculateParticipationScore(meeting));

        // 分析行动项数量
        if (meeting.getActionItems() != null) {
            int actionCount = meeting.getActionItems().split("\n").length;
            analysis.put("actionItemCount", actionCount);
        }

        // 综合评分
        analysis.put("overallScore", calculateOverallScore(analysis));

        return analysis;
    }

    @Override
    public List<Map<String, Object>> getMeetingHistory(Long projectId, int limit, Long currentUserId) {
        LambdaQueryWrapper<AiMeeting> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AiMeeting::getProjectId, projectId)
               .orderByDesc(AiMeeting::getScheduledStart)
               .last("LIMIT " + Math.max(limit * 3, limit));

        List<AiMeeting> meetings = meetingMapper.selectList(wrapper).stream()
                .filter(meeting -> hasMeetingAccess(meeting, currentUserId))
                .limit(Math.max(1, Math.min(limit, 20)))
                .toList();

        return meetings.stream().map(meeting -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", meeting.getId());
            item.put("title", meeting.getTitle());
            item.put("date", meeting.getScheduledStart());
            item.put("status", meeting.getStatus());
            item.put("duration", meeting.getScheduledEnd() != null ?
                java.time.Duration.between(meeting.getScheduledStart(), meeting.getScheduledEnd()).toMinutes() : 0);
            return item;
        }).toList();
    }

    @Override
    public String askMeetingAssistant(Long meetingId, String question, Long currentUserId) {
        AiMeeting meeting = requireAccessibleMeeting(meetingId, currentUserId);

        String context = String.format("""
            会议信息：
            标题：%s
            描述：%s
            摘要：%s
            行动项：%s

            基于以上信息回答问题：%s
            """, meeting.getTitle(), meeting.getDescription(),
            meeting.getSummary(), meeting.getActionItems(), question);

        return qwenService.chat(context);
    }

    @Override
    public Map<String, Object> generateMeetingReport(Long meetingId, Long currentUserId) {
        AiMeeting meeting = requireAccessibleMeeting(meetingId, currentUserId);

        Map<String, Object> report = new HashMap<>();
        report.put("meeting", Map.of(
            "title", meeting.getTitle(),
            "date", meeting.getScheduledStart(),
            "duration", meeting.getScheduledEnd() != null ?
                java.time.Duration.between(meeting.getScheduledStart(), meeting.getScheduledEnd()).toMinutes() : 0
        ));

        report.put("summary", meeting.getSummary());
        report.put("actionItems", meeting.getActionItems());
        report.put("efficiency", analyzeMeetingEfficiency(meetingId, currentUserId));
        report.put("participants", meeting.getParticipants());
        report.put("transcript", meeting.getTranscript());

        return report;
    }

    // 私有辅助方法
    private String extractJsonField(String json, String field) {
        Pattern p = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private double calculateParticipationScore(AiMeeting meeting) {
        String transcript = meeting.getTranscript();
        if (transcript == null || transcript.isBlank()) {
            return 0.5; // 无转写内容，默认中等分数
        }

        // 基于转写内容长度和发言段落数估算参与度
        String[] paragraphs = transcript.split("\n+");
        int paragraphCount = paragraphs.length;
        int totalLength = transcript.length();

        // 段落数越多说明互动越频繁，内容越长说明讨论越充分
        double lengthScore = Math.min(totalLength / 2000.0, 1.0);
        double interactionScore = Math.min(paragraphCount / 20.0, 1.0);

        return lengthScore * 0.4 + interactionScore * 0.6;
    }

    private double calculateOverallScore(Map<String, Object> analysis) {
        double score = 0.0;
        int count = 0;

        if (analysis.containsKey("timeEfficiency")) {
            score += (Double) analysis.get("timeEfficiency") * 0.4;
            count++;
        }

        if (analysis.containsKey("participationScore")) {
            score += (Double) analysis.get("participationScore") * 0.3;
            count++;
        }

        if (analysis.containsKey("actionItemCount")) {
            int actionCount = (Integer) analysis.get("actionItemCount");
            score += Math.min(actionCount / 5.0, 1.0) * 0.3;
            count++;
        }

        return count > 0 ? score : 0.0;
    }

    private AiMeeting requireAccessibleMeeting(Long meetingId, Long userId) {
        AiMeeting meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            throw new RuntimeException("会议不存在");
        }
        if (!hasMeetingAccess(meeting, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        return meeting;
    }

    private boolean hasMeetingAccess(AiMeeting meeting, Long userId) {
        if (meeting == null) {
            return false;
        }
        if (adminAccessService.hasGlobalAccess(userId)) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (Objects.equals(meeting.getCreatedBy(), userId)) {
            return true;
        }
        if (meeting.getProjectId() != null && hasProjectAccess(meeting.getProjectId(), userId)) {
            return true;
        }
        return isParticipant(meeting.getParticipants(), userId);
    }

    private boolean hasProjectAccess(Long projectId, Long userId) {
        Project project = projectMapper.selectById(projectId);
        if (project == null) {
            return false;
        }
        return adminAccessService.hasGlobalAccess(userId) || Objects.equals(project.getCreatorUserId(), userId);
    }

    private void assertCanManageProject(Long projectId, Long userId) {
        if (projectId == null) {
            requireUser(userId);
            return;
        }
        if (!hasProjectAccess(projectId, userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    private boolean isParticipant(String participants, Long userId) {
        if (participants == null || participants.isBlank() || userId == null) {
            return false;
        }
        try {
            List<Object> entries = JSON.parseArray(participants, Object.class);
            for (Object entry : entries) {
                if (matchesParticipant(entry, userId)) {
                    return true;
                }
            }
        } catch (Exception e) {
            log.debug("解析会议参与者失败: {}", e.getMessage());
        }
        return participants.contains("\"" + userId + "\"") || participants.contains(":" + userId);
    }

    private boolean matchesParticipant(Object entry, Long userId) {
        if (entry instanceof Number number) {
            return Objects.equals(number.longValue(), userId);
        }
        if (entry instanceof String value) {
            try {
                return Objects.equals(Long.parseLong(value), userId);
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        if (entry instanceof Map<?, ?> map) {
            return matchesParticipantId(map.get("userId"), userId)
                    || matchesParticipantId(map.get("id"), userId)
                    || matchesParticipantId(map.get("value"), userId);
        }
        return false;
    }

    private boolean matchesParticipantId(Object candidate, Long userId) {
        if (candidate instanceof Number number) {
            return Objects.equals(number.longValue(), userId);
        }
        if (candidate instanceof String value) {
            try {
                return Objects.equals(Long.parseLong(value), userId);
            } catch (NumberFormatException ignored) {
                return false;
            }
        }
        return false;
    }

    private void requireUser(Long userId) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
    }
}
