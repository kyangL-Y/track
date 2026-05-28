package com.projectpilot.controller;

import com.baomidou.mybatisplus.annotation.TableField;
import com.projectpilot.entity.LeadStage;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeadStageEntityTest {

    @Test
    void pipelineId_shouldMapToPersistedColumn() throws NoSuchFieldException {
        Field field = LeadStage.class.getDeclaredField("pipelineId");
        TableField annotation = field.getAnnotation(TableField.class);

        assertNotNull(annotation);
        assertEquals("pipeline_id", annotation.value());
        assertTrue(annotation.exist());
    }

    @Test
    void probability_shouldMapToPersistedColumn() throws NoSuchFieldException {
        Field field = LeadStage.class.getDeclaredField("probability");
        TableField annotation = field.getAnnotation(TableField.class);

        assertNotNull(annotation);
        assertEquals("probability", annotation.value());
        assertTrue(annotation.exist());
    }
}
