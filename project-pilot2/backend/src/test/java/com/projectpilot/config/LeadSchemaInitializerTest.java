package com.projectpilot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeadSchemaInitializerTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void initialize_skipsGracefullyWhenDatabaseUnavailable() {
        doThrow(new CannotGetJdbcConnectionException("db unavailable", new SQLException("Access denied")))
                .when(jdbcTemplate)
                .queryForObject(anyString(), eq(Integer.class), any());

        LeadSchemaInitializer initializer = new LeadSchemaInitializer(jdbcTemplate);

        assertDoesNotThrow(initializer::initialize);
    }

    @Test
    void initialize_addsMissingColumnsAndBackfillsLegacyStages() {
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                Integer.class,
                "lead_stages"
        )).thenReturn(1);
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                "lead_stages",
                "pipeline_id"
        )).thenReturn(0);
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                "lead_stages",
                "probability"
        )).thenReturn(0);
        when(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                Integer.class,
                "lead_pipelines"
        )).thenReturn(1);
        when(jdbcTemplate.query(
                eq("SELECT id FROM lead_pipelines WHERE deleted = 0 ORDER BY is_default DESC, id ASC LIMIT 1"),
                any(org.springframework.jdbc.core.ResultSetExtractor.class)
        )).thenReturn(1L);

        LeadSchemaInitializer initializer = new LeadSchemaInitializer(jdbcTemplate);

        initializer.initialize();

        verify(jdbcTemplate).execute("ALTER TABLE lead_stages ADD COLUMN pipeline_id BIGINT NULL COMMENT '所属管道ID' AFTER name");
        verify(jdbcTemplate).execute("ALTER TABLE lead_stages ADD COLUMN probability INT DEFAULT 50 COMMENT '赢单概率(%)' AFTER pipeline_id");
        verify(jdbcTemplate).update("UPDATE lead_stages SET pipeline_id = ? WHERE pipeline_id IS NULL", 1L);
        verify(jdbcTemplate, times(1)).update(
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
}
