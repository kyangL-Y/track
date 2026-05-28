package com.projectpilot.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class SmartTablePermissionSchemaInitializerTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Test
    void initialize_skipsGracefullyWhenDatabaseUnavailable() {
        doThrow(new CannotGetJdbcConnectionException("db unavailable", new SQLException("Access denied")))
                .when(jdbcTemplate)
                .execute(anyString());

        SmartTablePermissionSchemaInitializer initializer = new SmartTablePermissionSchemaInitializer(jdbcTemplate);

        assertDoesNotThrow(initializer::initialize);
    }
}
