package com.projectpilot.service;

import com.projectpilot.entity.CrdtOperation;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface CrdtOperationService extends IService<CrdtOperation> {

    /**
     * 应用CRDT操作
     */
    boolean applyOperation(CrdtOperation operation);

    /**
     * 获取实体的所有操作
     */
    List<CrdtOperation> getEntityOperations(String entityType, Long entityId);

    /**
     * 获取实体的最新状态
     */
    Map<String, Object> getEntityState(String entityType, Long entityId);

    /**
     * 同步操作
     */
    void syncOperations(String entityType, Long entityId, List<CrdtOperation> operations);

    /**
     * 创建操作
     */
    CrdtOperation createOperation(String entityType, Long entityId, String operationType,
                                 Object operationData, Long authorId);

    /**
     * 合并操作
     */
    List<CrdtOperation> mergeOperations(List<CrdtOperation> localOps, List<CrdtOperation> remoteOps);

    /**
     * 清理旧操作
     */
    void cleanupOldOperations(String entityType, Long entityId, int keepCount);
}