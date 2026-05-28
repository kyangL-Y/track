package com.projectpilot.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName(value = "smart_table_fields", autoResultMap = true)
public class SmartTableField {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tableId;

    private String name;

    private String fieldKey;

    /**
     * 字段类型：
     * - text: 单行文本
     * - textarea: 多行文本
     * - number: 数字
     * - select: 单选
     * - multi_select: 多选
     * - date: 日期
     * - datetime: 日期时间
     * - person: 人员
     * - checkbox: 复选框
     * - url: 链接
     * - email: 邮箱
     * - phone: 电话
     * - currency: 货币
     * - percent: 百分比
     * - rating: 评分
     * - progress: 进度
     * - formula: 公式（计算字段）
     * - relation: 关联字段
     * - rollup: 汇总字段
     * - ai_autofill: AI自动填充（支持 classify/summarize/extract/translate 模式）
     * - attachment: 附件
     * - image: 图片
     * - video: 视频
     * - signature: 签名
     * - created_time: 创建时间（系统自动）
     * - modified_time: 修改时间（系统自动）
     * - auto_number: 自动编号（系统自动）
     */
    private String fieldType;

    /**
     * 字段配置，JSON格式
     * 示例：
     * - select/multi_select: {"options": [{"id": "1", "name": "选项1", "color": "#ff0000"}]}
     * - number: {"precision": 2, "prefix": "¥"}
     * - date: {"format": "YYYY-MM-DD"}
     * - rating: {"max": 5}
     * - progress: {"max": 100}
     * - relation: {"relatedTableId": 123, "relatedFieldId": 456}
     * - rollup: {"relationId": 789, "aggregation": "sum", "field": "amount"}
     * - ai_autofill: {"prompt": "根据项目名称生成描述", "model": "qwen"}
     * - attachment: {"maxSize": "10MB", "types": ["pdf", "doc", "image"]}
     * - image: {"maxSize": "5MB", "types": ["jpg", "png", "gif"]}
     * - video: {"maxSize": "100MB", "types": ["mp4", "avi"]}
     * - signature: {"width": 300, "height": 100}
     */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private Map<String, Object> options;

    private Integer width;

    private Integer sortOrder;

    private Integer required;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    private Integer deleted;
}
