package com.projectpilot.vo;

import lombok.Data;

/**
 * 任务统计 VO
 */
@Data
public class TaskStatsVO {

    private Integer total;

    private Integer todoCount;

    private Integer inProgressCount;

    private Integer inReviewCount;

    private Integer doneCount;

    /**
     * 完成率
     */
    public Double getCompletionRate() {
        if (total == null || total == 0) return 0.0;
        return (double) (doneCount != null ? doneCount : 0) / total * 100;
    }
}
