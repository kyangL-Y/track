package com.projectpilot.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 项目追踪总览
 */
@Data
public class ProjectTrackingOverviewVO {

    private Integer totalTasks;

    private Integer doneTasks;

    private Integer openTasks;

    private Double completionRate;

    /**
     * 按时间线推算的目标进度（0-100）
     */
    private Double expectedRate;

    /**
     * 进度偏差 = completionRate - expectedRate
     */
    private Double progressGap;

    private Integer overdueTasks;

    private Integer dueIn7DaysTasks;

    private Integer highPriorityOpenTasks;

    private List<Milestone> milestones;

    private List<RiskItem> riskItems;

    @Data
    public static class Milestone {
        private String name;
        private Integer targetRate;
        private Integer currentRate;
        private LocalDate plannedDate;
        /**
         * todo/in_progress/done/delayed
         */
        private String status;
    }

    @Data
    public static class RiskItem {
        /**
         * risk/issue
         */
        private String kind;
        /**
         * high/medium/low
         */
        private String severity;
        private String title;
        private String description;
        private String action;
    }
}
