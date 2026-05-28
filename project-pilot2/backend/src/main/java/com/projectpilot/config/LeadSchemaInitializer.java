package com.projectpilot.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeadSchemaInitializer {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void initialize() {
        try {
            if (!tableExists("lead_stages")) {
                log.warn("线索阶段兼容初始化跳过：lead_stages 表不存在");
                return;
            }

            boolean pipelineColumnAdded = ensureColumn(
                    "lead_stages",
                    "pipeline_id",
                    "ALTER TABLE lead_stages ADD COLUMN pipeline_id BIGINT NULL COMMENT '所属管道ID' AFTER name"
            );
            boolean probabilityColumnAdded = ensureColumn(
                    "lead_stages",
                    "probability",
                    "ALTER TABLE lead_stages ADD COLUMN probability INT DEFAULT 50 COMMENT '赢单概率(%)' AFTER pipeline_id"
            );

            backfillLegacyStages();

            if (pipelineColumnAdded || probabilityColumnAdded) {
                log.info("线索阶段旧版 schema 兼容初始化完成: pipeline_idAdded={}, probabilityAdded={}",
                        pipelineColumnAdded, probabilityColumnAdded);
            }
        } catch (Exception exception) {
            if (isDatabaseConnectionFailure(exception)) {
                log.warn("线索阶段兼容初始化跳过：数据库连接不可用（{}）", getRootCauseMessage(exception));
                return;
            }
            log.warn("线索阶段兼容初始化跳过: {}", getRootCauseMessage(exception));
        }
    }

    private boolean ensureColumn(String tableName, String columnName, String alterSql) {
        if (columnExists(tableName, columnName)) {
            return false;
        }
        jdbcTemplate.execute(alterSql);
        return true;
    }

    private void backfillLegacyStages() {
        if (!tableExists("lead_pipelines")) {
            log.warn("线索阶段兼容初始化跳过回填：lead_pipelines 表不存在");
            return;
        }

        Long defaultPipelineId = findDefaultPipelineId();
        if (defaultPipelineId != null) {
            jdbcTemplate.update(
                    "UPDATE lead_stages SET pipeline_id = ? WHERE pipeline_id IS NULL",
                    defaultPipelineId
            );
        }

        jdbcTemplate.update(
                """
                UPDATE lead_stages
                SET probability = CASE
                    WHEN name LIKE '%赢单%' THEN 100
                    WHEN sort_order <= 1 THEN 10
                    WHEN sort_order = 2 THEN 25
                    WHEN sort_order = 3 THEN 50
                    WHEN sort_order = 4 THEN 75
                    ELSE 90
                END
                WHERE probability IS NULL
                """
        );
    }

    private Long findDefaultPipelineId() {
        return jdbcTemplate.query(
                "SELECT id FROM lead_pipelines WHERE deleted = 0 ORDER BY is_default DESC, id ASC LIMIT 1",
                rs -> rs.next() ? rs.getLong(1) : null
        );
    }

    private boolean tableExists(String tableName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                Integer.class,
                tableName
        );
        return count != null && count > 0;
    }

    private boolean columnExists(String tableName, String columnName) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                tableName,
                columnName
        );
        return count != null && count > 0;
    }

    private boolean isDatabaseConnectionFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof CannotGetJdbcConnectionException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String getRootCauseMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage();
    }
}
