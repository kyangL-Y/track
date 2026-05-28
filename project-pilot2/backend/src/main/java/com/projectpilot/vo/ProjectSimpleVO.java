package com.projectpilot.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 项目简单信息 VO
 * 用于在客户详情等页面显示项目列表
 */
@Data
public class ProjectSimpleVO {

    /**
     * 项目ID
     */
    private Long id;

    /**
     * 项目名称
     */
    private String name;

    /**
     * 项目状态
     */
    private String status;

    /**
     * 项目进度 (0-100)
     */
    private Integer progress;

    /**
     * 开始日期
     */
    private LocalDateTime startDate;

    /**
     * 结束日期
     */
    private LocalDateTime endDate;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
}
