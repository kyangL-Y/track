package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.CrdtOperation;
import com.projectpilot.mapper.CrdtOperationMapper;
import com.projectpilot.service.CrdtOperationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrdtOperationServiceImpl extends ServiceImpl<CrdtOperationMapper, CrdtOperation> implements CrdtOperationService {

    private final CrdtOperationMapper operationMapper;

    // 内存缓存实体状态
    private final Map<String, Map<String, Object>> entityStates = new ConcurrentHashMap<>();

    // 逻辑时钟
    private final Map<String, AtomicLong> logicalClocks = new ConcurrentHashMap<>();

    @Override
    public boolean applyOperation(CrdtOperation operation) {
        try {
            // 获取当前状态
            Map<String, Object> currentState = getEntityState(operation.getEntityType(), operation.getEntityId());

            // 应用操作
            applyOperationToState(currentState, operation);

            // 保存操作
            operationMapper.insert(operation);

            // 更新逻辑时钟
            updateLogicalClock(operation.getEntityType(), operation.getEntityId(), operation.getTimestamp());

            log.debug("CRDT操作已应用: {}", operation.getOperationId());
            return true;
        } catch (Exception e) {
            log.error("应用CRDT操作失败", e);
            return false;
        }
    }

    @Override
    public List<CrdtOperation> getEntityOperations(String entityType, Long entityId) {
        LambdaQueryWrapper<CrdtOperation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CrdtOperation::getEntityType, entityType)
               .eq(CrdtOperation::getEntityId, entityId)
               .orderByAsc(CrdtOperation::getTimestamp);

        return operationMapper.selectList(wrapper);
    }

    @Override
    public Map<String, Object> getEntityState(String entityType, Long entityId) {
        String key = buildEntityKey(entityType, entityId);

        // 尝试从缓存获取
        Map<String, Object> state = entityStates.get(key);

        if (state == null) {
            // 从数据库重建状态
            state = rebuildStateFromOperations(entityType, entityId);
            entityStates.put(key, state);
        }

        return new HashMap<>(state);
    }

    @Override
    public void syncOperations(String entityType, Long entityId, List<CrdtOperation> operations) {
        Map<String, Object> currentState = getEntityState(entityType, entityId);

        // 合并并应用操作
        for (CrdtOperation op : operations) {
            // 检查操作是否已存在
            if (!isOperationExists(op)) {
                applyOperationToState(currentState, op);
                operationMapper.insert(op);
            }
        }

        // 更新缓存
        entityStates.put(buildEntityKey(entityType, entityId), currentState);
    }

    @Override
    public CrdtOperation createOperation(String entityType, Long entityId, String operationType,
                                        Object operationData, Long authorId) {
        CrdtOperation operation = new CrdtOperation();
        operation.setEntityType(entityType);
        operation.setEntityId(entityId);
        operation.setOperationId(UUID.randomUUID().toString());
        operation.setOperationType(operationType);
        operation.setOperationData(operationData);
        operation.setAuthorId(authorId);
        operation.setTimestamp(getNextTimestamp(entityType, entityId));
        operation.setCreatedAt(LocalDateTime.now());

        return operation;
    }

    @Override
    public List<CrdtOperation> mergeOperations(List<CrdtOperation> localOps, List<CrdtOperation> remoteOps) {
        List<CrdtOperation> merged = new ArrayList<>();

        // 使用时间戳合并
        Map<Long, CrdtOperation> operationMap = new TreeMap<>();

        for (CrdtOperation op : localOps) {
            operationMap.put(op.getTimestamp(), op);
        }

        for (CrdtOperation op : remoteOps) {
            operationMap.put(op.getTimestamp(), op);
        }

        merged.addAll(operationMap.values());

        return merged;
    }

    @Override
    public void cleanupOldOperations(String entityType, Long entityId, int keepCount) {
        List<CrdtOperation> operations = getEntityOperations(entityType, entityId);

        if (operations.size() > keepCount) {
            int toDelete = operations.size() - keepCount;

            for (int i = 0; i < toDelete; i++) {
                operationMapper.deleteById(operations.get(i).getId());
            }
        }
    }

    // 私有辅助方法
    private void applyOperationToState(Map<String, Object> state, CrdtOperation operation) {
        switch (operation.getOperationType()) {
            case "insert":
                applyInsertOperation(state, operation);
                break;
            case "delete":
                applyDeleteOperation(state, operation);
                break;
            case "update":
                applyUpdateOperation(state, operation);
                break;
            case "move":
                applyMoveOperation(state, operation);
                break;
            default:
                log.warn("未知的CRDT操作类型: {}", operation.getOperationType());
        }
    }

    @SuppressWarnings("unchecked")
    private void applyInsertOperation(Map<String, Object> state, CrdtOperation operation) {
        Map<String, Object> data = (Map<String, Object>) operation.getOperationData();
        String path = (String) data.get("path");
        Object value = data.get("value");
        Integer position = (Integer) data.get("position");

        if (position != null && path.contains("[]")) {
            // 数组插入
            insertIntoArray(state, path, value, position);
        } else {
            // 对象属性设置
            setNestedValue(state, path, value);
        }
    }

    @SuppressWarnings("unchecked")
    private void applyDeleteOperation(Map<String, Object> state, CrdtOperation operation) {
        Map<String, Object> data = (Map<String, Object>) operation.getOperationData();
        String path = (String) data.get("path");

        removeNestedValue(state, path);
    }

    @SuppressWarnings("unchecked")
    private void applyUpdateOperation(Map<String, Object> state, CrdtOperation operation) {
        Map<String, Object> data = (Map<String, Object>) operation.getOperationData();
        String path = (String) data.get("path");
        Object value = data.get("value");

        setNestedValue(state, path, value);
    }

    @SuppressWarnings("unchecked")
    private void applyMoveOperation(Map<String, Object> state, CrdtOperation operation) {
        Map<String, Object> data = (Map<String, Object>) operation.getOperationData();
        String fromPath = (String) data.get("from");
        String toPath = (String) data.get("to");
        Integer toPosition = (Integer) data.get("toPosition");

        Object value = getNestedValue(state, fromPath);
        removeNestedValue(state, fromPath);

        if (toPosition != null && toPath.contains("[]")) {
            insertIntoArray(state, toPath, value, toPosition);
        } else {
            setNestedValue(state, toPath, value);
        }
    }

    private Map<String, Object> rebuildStateFromOperations(String entityType, Long entityId) {
        Map<String, Object> state = new HashMap<>();

        List<CrdtOperation> operations = getEntityOperations(entityType, entityId);

        for (CrdtOperation operation : operations) {
            applyOperationToState(state, operation);
        }

        return state;
    }

    private String buildEntityKey(String entityType, Long entityId) {
        return entityType + ":" + entityId;
    }

    private void updateLogicalClock(String entityType, Long entityId, Long timestamp) {
        String key = buildEntityKey(entityType, entityId);
        logicalClocks.computeIfAbsent(key, k -> new AtomicLong(0))
                    .set(Math.max(logicalClocks.get(key).get(), timestamp));
    }

    private Long getNextTimestamp(String entityType, Long entityId) {
        String key = buildEntityKey(entityType, entityId);
        return logicalClocks.computeIfAbsent(key, k -> new AtomicLong(0)).incrementAndGet();
    }

    private boolean isOperationExists(CrdtOperation operation) {
        LambdaQueryWrapper<CrdtOperation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CrdtOperation::getOperationId, operation.getOperationId());
        return operationMapper.selectCount(wrapper) > 0;
    }

    @SuppressWarnings("unchecked")
    private void insertIntoArray(Map<String, Object> state, String path, Object value, Integer position) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = state;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            if (part.endsWith("[]")) {
                part = part.substring(0, part.length() - 2);
            }

            if (!current.containsKey(part)) {
                current.put(part, new HashMap<>());
            }

            current = (Map<String, Object>) current.get(part);
        }

        String arrayKey = parts[parts.length - 1].replace("[]", "");
        List<Object> array = (List<Object>) current.computeIfAbsent(arrayKey, k -> new ArrayList<>());

        if (position >= array.size()) {
            array.add(value);
        } else {
            array.add(position, value);
        }
    }

    @SuppressWarnings("unchecked")
    private void setNestedValue(Map<String, Object> state, String path, Object value) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = state;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];
            if (!current.containsKey(part)) {
                current.put(part, new HashMap<>());
            }
            current = (Map<String, Object>) current.get(part);
        }

        current.put(parts[parts.length - 1], value);
    }

    @SuppressWarnings("unchecked")
    private Object getNestedValue(Map<String, Object> state, String path) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = state;

        for (int i = 0; i < parts.length - 1; i++) {
            current = (Map<String, Object>) current.get(parts[i]);
            if (current == null) return null;
        }

        return current.get(parts[parts.length - 1]);
    }

    @SuppressWarnings("unchecked")
    private void removeNestedValue(Map<String, Object> state, String path) {
        String[] parts = path.split("\\.");
        Map<String, Object> current = state;

        for (int i = 0; i < parts.length - 1; i++) {
            current = (Map<String, Object>) current.get(parts[i]);
            if (current == null) return;
        }

        String lastPart = parts[parts.length - 1];
        if (lastPart.contains("[]")) {
            // 数组元素删除
            String arrayKey = lastPart.replace("[]", "");
            List<Object> array = (List<Object>) current.get(arrayKey);
            if (array != null && !array.isEmpty()) {
                array.remove(array.size() - 1);
            }
        } else {
            // 对象属性删除
            current.remove(lastPart);
        }
    }
}