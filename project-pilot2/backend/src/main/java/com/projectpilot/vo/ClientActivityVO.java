package com.projectpilot.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 客户活动记录 VO
 * 用于显示客户的活动历史
 */
@Data
public class ClientActivityVO {

    /**
     * 活动ID
     */
    private Long id;

    /**
     * 活动类型 (email, meeting, call, note, etc.)
     */
    private String type;

    /**
     * 活动标题
     */
    private String title;

    /**
     * 活动内容/描述
     */
    private String content;

    /**
     * 操作人ID
     */
    private Long userId;

    /**
     * 操作人姓名
     */
    private String userName;

    /**
     * 活动时间
     */
    private LocalDateTime activityTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
