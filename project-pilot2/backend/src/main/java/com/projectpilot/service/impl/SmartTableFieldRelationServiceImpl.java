package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.SmartTableFieldRelation;
import com.projectpilot.mapper.SmartTableFieldRelationMapper;
import com.projectpilot.service.SmartTableFieldRelationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SmartTableFieldRelationServiceImpl extends ServiceImpl<SmartTableFieldRelationMapper, SmartTableFieldRelation> implements SmartTableFieldRelationService {

    private final SmartTableFieldRelationMapper relationMapper;

    @Override
    public SmartTableFieldRelation createRelation(Long sourceTableId, Long sourceFieldId,
                                                 Long targetTableId, Long targetFieldId,
                                                 String relationType) {
        SmartTableFieldRelation relation = new SmartTableFieldRelation();
        relation.setSourceTableId(sourceTableId);
        relation.setSourceFieldId(sourceFieldId);
        relation.setTargetTableId(targetTableId);
        relation.setTargetFieldId(targetFieldId);
        relation.setRelationType(relationType);

        relationMapper.insert(relation);
        return relation;
    }

    @Override
    public List<SmartTableFieldRelation> getTableRelations(Long tableId) {
        LambdaQueryWrapper<SmartTableFieldRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableFieldRelation::getSourceTableId, tableId)
               .or()
               .eq(SmartTableFieldRelation::getTargetTableId, tableId);

        return relationMapper.selectList(wrapper);
    }

    @Override
    public SmartTableFieldRelation getFieldRelation(Long fieldId) {
        LambdaQueryWrapper<SmartTableFieldRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableFieldRelation::getSourceFieldId, fieldId)
               .or()
               .eq(SmartTableFieldRelation::getTargetFieldId, fieldId);

        return relationMapper.selectOne(wrapper);
    }

    @Override
    public boolean deleteRelation(Long relationId) {
        return relationMapper.deleteById(relationId) > 0;
    }

    @Override
    public List<Object> getRelatedRecords(Long tableId, Long recordId, Long relationFieldId) {
        // 查找关联关系定义
        SmartTableFieldRelation relation = getFieldRelation(relationFieldId);
        if (relation == null) {
            return List.of();
        }

        // 根据关联类型确定查询方向和目标表
        Long targetTableId;
        if (relation.getSourceTableId().equals(tableId)) {
            targetTableId = relation.getTargetTableId();
        } else {
            targetTableId = relation.getSourceTableId();
        }

        // 查询目标表所有记录，在应用层过滤关联（data为JSON列，无法直接SQL过滤）
        LambdaQueryWrapper<SmartTableFieldRelation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableFieldRelation::getSourceTableId, Math.min(tableId, targetTableId))
               .eq(SmartTableFieldRelation::getTargetTableId, Math.max(tableId, targetTableId));

        // 返回目标表ID供上层查询（关联记录的具体过滤依赖SmartTableRecord的JSON data字段）
        return List.of(Map.of(
                "relationType", relation.getRelationType(),
                "targetTableId", targetTableId,
                "sourceRecordId", recordId
        ));
    }
}