package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.CrdtOperation;
import com.projectpilot.service.CrdtOperationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/collaboration/crdt")
@RequiredArgsConstructor
public class CrdtOperationController {

    private final CrdtOperationService crdtService;

    /**
     * 应用CRDT操作
     */
    @PostMapping("/apply")
    public Result<?> applyOperation(@RequestBody CrdtOperation operation) {
        boolean success = crdtService.applyOperation(operation);
        return success ? Result.success() : Result.error("应用操作失败");
    }

    /**
     * 获取实体的所有操作
     */
    @GetMapping("/operations/{entityType}/{entityId}")
    public Result<List<CrdtOperation>> getEntityOperations(
            @PathVariable String entityType,
            @PathVariable Long entityId) {
        List<CrdtOperation> operations = crdtService.getEntityOperations(entityType, entityId);
        return Result.success(operations);
    }

    /**
     * 获取实体状态
     */
    @GetMapping("/state/{entityType}/{entityId}")
    public Result<Map<String, Object>> getEntityState(
            @PathVariable String entityType,
            @PathVariable Long entityId) {
        Map<String, Object> state = crdtService.getEntityState(entityType, entityId);
        return Result.success(state);
    }

    /**
     * 同步操作
     */
    @PostMapping("/sync/{entityType}/{entityId}")
    public Result<?> syncOperations(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestBody List<CrdtOperation> operations) {
        crdtService.syncOperations(entityType, entityId, operations);
        return Result.success();
    }

    /**
     * 创建操作
     */
    @PostMapping("/create")
    public Result<CrdtOperation> createOperation(@RequestBody Map<String, Object> request) {
        String entityType = (String) request.get("entityType");
        Long entityId = Long.valueOf(request.get("entityId").toString());
        String operationType = (String) request.get("operationType");
        Object operationData = request.get("operationData");
        Long authorId = Long.valueOf(request.get("authorId").toString());

        CrdtOperation operation = crdtService.createOperation(
                entityType, entityId, operationType, operationData, authorId);

        return Result.success(operation);
    }

    /**
     * 合并操作
     */
    @PostMapping("/merge")
    public Result<List<CrdtOperation>> mergeOperations(@RequestBody Map<String, Object> request) {
        @SuppressWarnings("unchecked")
        List<CrdtOperation> localOps = (List<CrdtOperation>) request.get("localOps");
        @SuppressWarnings("unchecked")
        List<CrdtOperation> remoteOps = (List<CrdtOperation>) request.get("remoteOps");

        List<CrdtOperation> merged = crdtService.mergeOperations(localOps, remoteOps);
        return Result.success(merged);
    }

    /**
     * 清理旧操作
     */
    @PostMapping("/cleanup/{entityType}/{entityId}")
    public Result<?> cleanupOldOperations(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestParam(defaultValue = "100") int keepCount) {
        crdtService.cleanupOldOperations(entityType, entityId, keepCount);
        return Result.success();
    }
}