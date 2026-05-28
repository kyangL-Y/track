package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.SmartTableFieldRelation;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.SmartTableFieldRelationService;
import com.projectpilot.service.SmartTablePermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables/relations")
@RequiredArgsConstructor
public class SmartTableFieldRelationController {

    private final SmartTableFieldRelationService relationService;
    private final SmartTablePermissionService permissionService;

    /**
     * 创建字段关联
     */
    @PostMapping
    public Result<SmartTableFieldRelation> createRelation(@RequestBody Map<String, Object> request,
                                                          @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Long sourceTableId = Long.valueOf(request.get("sourceTableId").toString());
        Long sourceFieldId = Long.valueOf(request.get("sourceFieldId").toString());
        Long targetTableId = Long.valueOf(request.get("targetTableId").toString());
        Long targetFieldId = Long.valueOf(request.get("targetFieldId").toString());
        String relationType = (String) request.get("relationType");

        permissionService.assertCanManageTable(sourceTableId, userId);
        permissionService.assertCanManageTable(targetTableId, userId);

        SmartTableFieldRelation relation = relationService.createRelation(
                sourceTableId, sourceFieldId, targetTableId, targetFieldId, relationType);

        return Result.success(relation);
    }

    /**
     * 获取表的所有关联关系
     */
    @GetMapping("/table/{tableId}")
    public Result<List<SmartTableFieldRelation>> getTableRelations(@PathVariable Long tableId,
                                                                   @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        List<SmartTableFieldRelation> relations = relationService.getTableRelations(tableId);
        return Result.success(relations);
    }

    /**
     * 获取字段的关联关系
     */
    @GetMapping("/field/{fieldId}")
    public Result<SmartTableFieldRelation> getFieldRelation(@PathVariable Long fieldId,
                                                            @AuthenticationPrincipal UserDetails userDetails) {
        SmartTableFieldRelation relation = relationService.getFieldRelation(fieldId);
        if (relation != null) {
            Long userId = getUserId(userDetails);
            if (!permissionService.canViewTable(relation.getSourceTableId(), userId)
                    && !permissionService.canViewTable(relation.getTargetTableId(), userId)) {
                permissionService.assertCanViewTable(relation.getSourceTableId(), userId);
            }
        }
        return Result.success(relation);
    }

    /**
     * 删除关联关系
     */
    @DeleteMapping("/{relationId}")
    public Result<?> deleteRelation(@PathVariable Long relationId,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        SmartTableFieldRelation relation = relationService.getById(relationId);
        if (relation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        Long userId = getUserId(userDetails);
        permissionService.assertCanManageTable(relation.getSourceTableId(), userId);
        permissionService.assertCanManageTable(relation.getTargetTableId(), userId);
        boolean success = relationService.deleteRelation(relationId);
        return success ? Result.success() : Result.error("删除失败");
    }

    /**
     * 获取关联记录
     */
    @GetMapping("/related/{tableId}/{recordId}/{relationFieldId}")
    public Result<List<Object>> getRelatedRecords(
            @PathVariable Long tableId,
            @PathVariable Long recordId,
            @PathVariable Long relationFieldId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        permissionService.assertCanViewTable(tableId, userId);
        List<Object> records = relationService.getRelatedRecords(tableId, recordId, relationFieldId);
        for (Object item : records) {
            if (item instanceof Map<?, ?> map && map.get("targetTableId") instanceof Number targetTableId) {
                permissionService.assertCanViewTable(targetTableId.longValue(), userId);
            }
        }
        return Result.success(records);
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
