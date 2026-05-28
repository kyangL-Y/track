package com.projectpilot.service;

import com.projectpilot.entity.SmartTableFieldRelation;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

public interface SmartTableFieldRelationService extends IService<SmartTableFieldRelation> {

    /**
     * 创建字段关联
     */
    SmartTableFieldRelation createRelation(Long sourceTableId, Long sourceFieldId,
                                          Long targetTableId, Long targetFieldId,
                                          String relationType);

    /**
     * 获取表的所有关联关系
     */
    List<SmartTableFieldRelation> getTableRelations(Long tableId);

    /**
     * 获取字段的关联关系
     */
    SmartTableFieldRelation getFieldRelation(Long fieldId);

    /**
     * 删除关联关系
     */
    boolean deleteRelation(Long relationId);

    /**
     * 根据关联获取相关记录
     */
    List<Object> getRelatedRecords(Long tableId, Long recordId, Long relationFieldId);
}