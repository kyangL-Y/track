package com.projectpilot.service.impl;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubField;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.entity.BaseHubRecord;
import com.projectpilot.entity.BaseHubRecordComment;
import com.projectpilot.entity.BaseHubRecordCommentRead;
import com.projectpilot.entity.BaseHubRecordCell;
import com.projectpilot.entity.BaseHubTable;
import com.projectpilot.entity.BaseHubView;
import com.projectpilot.mapper.BaseHubBaseMapper;
import com.projectpilot.mapper.BaseHubFieldMapper;
import com.projectpilot.mapper.BaseHubRecordCellMapper;
import com.projectpilot.mapper.BaseHubRecordCommentMapper;
import com.projectpilot.mapper.BaseHubRecordCommentReadMapper;
import com.projectpilot.mapper.BaseHubRecordMapper;
import com.projectpilot.mapper.BaseHubTableMapper;
import com.projectpilot.mapper.BaseHubViewMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.BaseHubPermissionService;
import com.projectpilot.service.BaseHubService;
import com.projectpilot.service.SmartNotificationService;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;
import com.projectpilot.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * BaseHub 平台服务实现。
 */
@Service
@RequiredArgsConstructor
public class BaseHubServiceImpl implements BaseHubService {

    private final BaseHubBaseMapper baseMapper;
    private final BaseHubTableMapper tableMapper;
    private final BaseHubViewMapper viewMapper;
    private final BaseHubFieldMapper fieldMapper;
    private final BaseHubRecordMapper recordMapper;
    private final BaseHubRecordCellMapper recordCellMapper;
    private final BaseHubRecordCommentMapper recordCommentMapper;
    private final BaseHubRecordCommentReadMapper recordCommentReadMapper;
    private final UserMapper userMapper;
    private final BaseHubPermissionService permissionService;
    private final SmartNotificationService notificationService;

    @Override
    public List<BaseHubBase> listBases(Long userId) {
        return permissionService.getVisibleBases(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubBase createBase(BaseHubBase payload, Long userId) {
        BaseHubBase base = new BaseHubBase();
        base.setName(defaultText(payload.getName(), "未命名 Base"));
        base.setDescription(payload.getDescription());
        base.setIcon(defaultText(payload.getIcon(), "icon-table"));
        base.setVisibility(defaultText(payload.getVisibility(), "private"));
        base.setOwnerId(userId);
        base.setArchived(0);
        baseMapper.insert(base);

        BaseHubTable table = createTableInternal(base.getId(), "主表", "grid");
        BaseHubField primaryField = createPrimaryField(base.getId(), table.getId());
        BaseHubView defaultView = createDefaultView(base.getId(), table.getId(), Collections.singletonList(primaryField));
        table.setDefaultViewId(defaultView.getId());
        tableMapper.updateById(table);

        BaseHubBase created = baseMapper.selectById(base.getId());
        permissionService.attachPermissionInfo(created, userId);
        return created;
    }

    @Override
    public Map<String, Object> getBaseWorkspace(Long baseId, Long userId) {
        BaseHubBase base = assertViewableBase(baseId, userId);
        List<BaseHubTable> tables = listTables(baseId, userId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("base", base);
        payload.put("tables", tables);
        payload.put("capabilities", buildCapabilities());
        payload.put("fieldCatalog", buildFieldCatalog());
        payload.put("permissions", permissionService.buildPermissionSummary(baseId, userId));

        if (!tables.isEmpty()) {
            payload.putAll(loadTableWorkspace(base, tables.get(0)));
        } else {
            payload.put("table", null);
            payload.put("activeView", null);
            payload.put("fields", Collections.emptyList());
            payload.put("views", Collections.emptyList());
            payload.put("records", Collections.emptyList());
        }
        return payload;
    }

    @Override
    public List<BaseHubTable> listTables(Long baseId, Long userId) {
        assertViewableBase(baseId, userId);
        return tableMapper.selectList(new LambdaQueryWrapper<BaseHubTable>()
                .eq(BaseHubTable::getBaseId, baseId)
                .orderByAsc(BaseHubTable::getOrderIndex)
                .orderByAsc(BaseHubTable::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubTable createTable(Long baseId, BaseHubTable payload, Long userId) {
        BaseHubBase base = assertEditableBase(baseId, userId);
        BaseHubTable table = createTableInternal(baseId, payload.getName(), payload.getKind());
        BaseHubField primaryField = createPrimaryField(baseId, table.getId());
        BaseHubView defaultView = createDefaultView(baseId, table.getId(), Collections.singletonList(primaryField));
        table.setDefaultViewId(defaultView.getId());
        tableMapper.updateById(table);
        return tableMapper.selectById(table.getId());
    }

    @Override
    public Map<String, Object> getTableWorkspace(Long tableId, Long userId) {
        BaseHubTable table = assertViewableTable(tableId, userId);
        BaseHubBase base = assertViewableBase(table.getBaseId(), userId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("base", base);
        payload.put("tables", listTables(base.getId(), userId));
        payload.put("capabilities", buildCapabilities());
        payload.put("fieldCatalog", buildFieldCatalog());
        payload.put("permissions", permissionService.buildPermissionSummary(base.getId(), userId));
        payload.putAll(loadTableWorkspace(base, table));
        return payload;
    }

    @Override
    public List<BaseHubField> listFields(Long tableId, Long userId) {
        BaseHubTable table = assertViewableTable(tableId, userId);
        return listFieldsInternal(table.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubField createField(Long tableId, BaseHubField payload, Long userId) {
        BaseHubTable table = assertEditableTable(tableId, userId);

        BaseHubField field = new BaseHubField();
        field.setBaseId(table.getBaseId());
        field.setTableId(tableId);
        field.setName(defaultText(payload.getName(), "未命名字段"));
        field.setFieldKey(buildFieldKey(payload.getFieldKey(), field.getName()));
        field.setFieldType(defaultText(payload.getFieldType(), "text"));
        field.setConfigJson(normalizeFieldConfig(field.getFieldType(), payload.getConfigJson()));
        field.setRequired(isReadonlyField(field) ? 0 : flag(payload.getRequired()));
        field.setDescription(payload.getDescription());
        field.setIsPrimaryField(hasPrimaryField(tableId) ? 0 : 1);
        field.setOrderIndex(nextFieldOrder(tableId));
        fieldMapper.insert(field);
        appendFieldToViews(tableId, field.getId());
        return fieldMapper.selectById(field.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubField updateField(Long tableId, Long fieldId, BaseHubField payload, Long userId) {
        assertEditableTable(tableId, userId);
        BaseHubField field = requireField(tableId, fieldId);

        String nextName = StringUtils.hasText(payload.getName()) ? payload.getName().trim() : field.getName();
        String nextType = StringUtils.hasText(payload.getFieldType()) ? payload.getFieldType().trim() : field.getFieldType();
        String nextConfigJson = StringUtils.hasText(payload.getConfigJson()) ? payload.getConfigJson() : field.getConfigJson();
        String nextFieldKey = StringUtils.hasText(payload.getFieldKey())
                ? buildFieldKey(payload.getFieldKey(), nextName)
                : field.getFieldKey();

        field.setName(defaultText(nextName, "未命名字段"));
        field.setFieldKey(defaultText(nextFieldKey, buildFieldKey(field.getFieldKey(), field.getName())));
        field.setFieldType(defaultText(nextType, field.getFieldType()));
        field.setConfigJson(normalizeFieldConfig(field.getFieldType(), nextConfigJson));
        field.setRequired(isReadonlyField(field)
                ? 0
                : (payload.getRequired() == null ? flag(field.getRequired()) : flag(payload.getRequired())));
        field.setDescription(payload.getDescription());
        fieldMapper.updateById(field);

        normalizeAllViewsForTable(tableId);
        return fieldMapper.selectById(fieldId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteField(Long tableId, Long fieldId, Long userId) {
        assertEditableTable(tableId, userId);
        BaseHubField field = requireField(tableId, fieldId);
        if (flag(field.getIsPrimaryField()) == 1) {
            throw new IllegalArgumentException("主字段不允许删除");
        }

        recordCellMapper.delete(new LambdaQueryWrapper<BaseHubRecordCell>()
                .eq(BaseHubRecordCell::getTableId, tableId)
                .eq(BaseHubRecordCell::getFieldId, fieldId));
        fieldMapper.deleteById(fieldId);

        normalizeAllViewsForTable(tableId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BaseHubField> reorderFields(Long tableId, List<Long> fieldIds, Long userId) {
        assertEditableTable(tableId, userId);
        List<BaseHubField> fields = listFieldsInternal(tableId);
        if (fields.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> currentIds = fields.stream().map(BaseHubField::getId).toList();
        Set<Long> currentIdSet = new HashSet<>(currentIds);
        Set<Long> requestIdSet = fieldIds == null ? Collections.emptySet() : new HashSet<>(fieldIds);
        if (fieldIds == null || fieldIds.size() != currentIds.size() || requestIdSet.size() != currentIdSet.size() || !requestIdSet.equals(currentIdSet)) {
            throw new IllegalArgumentException("字段排序参数无效");
        }

        for (int index = 0; index < fieldIds.size(); index++) {
            BaseHubField field = new BaseHubField();
            field.setId(fieldIds.get(index));
            field.setOrderIndex(index + 1);
            fieldMapper.updateById(field);
        }
        return listFieldsInternal(tableId);
    }

    @Override
    public List<BaseHubRecord> listRecords(Long tableId, Long userId) {
        assertViewableTable(tableId, userId);
        List<BaseHubRecord> records = listRecordsInternal(tableId);
        attachCells(records);
        return records;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubRecord createRecord(Long tableId, Map<String, Object> payload, Long userId) {
        BaseHubTable table = assertEditableTable(tableId, userId);
        List<BaseHubField> fields = listFieldsInternal(tableId);

        BaseHubRecord record = new BaseHubRecord();
        record.setBaseId(table.getBaseId());
        record.setTableId(tableId);
        record.setDisplayValue("未命名记录");
        record.setSortOrder(nextRecordOrder(tableId));
        record.setCreatedBy(userId);
        record.setUpdatedBy(userId);
        recordMapper.insert(record);

        BaseHubField primaryField = fields.stream()
                .filter(field -> flag(field.getIsPrimaryField()) == 1)
                .findFirst()
                .orElse(fields.isEmpty() ? null : fields.get(0));

        for (BaseHubField field : fields) {
            if (isReadonlyField(field)) {
                continue;
            }
            Object rawValue = extractValue(payload, field);
            if (rawValue == null) {
                continue;
            }
            BaseHubRecordCell cell = new BaseHubRecordCell();
            cell.setBaseId(table.getBaseId());
            cell.setTableId(tableId);
            cell.setRecordId(record.getId());
            cell.setFieldId(field.getId());
            if (isStructuredValue(rawValue)) {
                cell.setValueJson(JSON.toJSONString(rawValue));
            } else {
                cell.setValueText(String.valueOf(rawValue));
            }
            recordCellMapper.insert(cell);

            if (primaryField != null && Objects.equals(primaryField.getId(), field.getId())) {
                record.setDisplayValue(String.valueOf(rawValue));
            }
        }

        recordMapper.updateById(record);
        BaseHubRecord created = recordMapper.selectById(record.getId());
        attachCells(Collections.singletonList(created));
        return created;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubRecord updateRecord(Long tableId, Long recordId, Map<String, Object> payload, Long userId) {
        BaseHubTable table = assertEditableTable(tableId, userId);
        BaseHubRecord record = recordMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getTableId(), tableId)) {
            throw new IllegalArgumentException("记录不存在");
        }

        List<BaseHubField> fields = listFieldsInternal(tableId);
        Map<Long, BaseHubRecordCell> existingCellMap = recordCellMapper.selectList(new LambdaQueryWrapper<BaseHubRecordCell>()
                        .eq(BaseHubRecordCell::getRecordId, recordId))
                .stream()
                .collect(Collectors.toMap(BaseHubRecordCell::getFieldId, value -> value, (left, right) -> left));

        BaseHubField primaryField = fields.stream()
                .filter(field -> flag(field.getIsPrimaryField()) == 1)
                .findFirst()
                .orElse(fields.isEmpty() ? null : fields.get(0));

        boolean primaryFieldUpdated = false;
        for (BaseHubField field : fields) {
            if (isReadonlyField(field)) {
                continue;
            }
            if (!containsFieldValue(payload, field)) {
                continue;
            }
            Object rawValue = extractValue(payload, field);
            upsertRecordCell(table, record, field, rawValue, existingCellMap.get(field.getId()));

            if (primaryField != null && Objects.equals(primaryField.getId(), field.getId())) {
                record.setDisplayValue(resolveRecordDisplayValue(rawValue));
                primaryFieldUpdated = true;
            }
        }

        if (!primaryFieldUpdated && !StringUtils.hasText(record.getDisplayValue())) {
            record.setDisplayValue("未命名记录");
        }
        record.setUpdatedBy(userId);
        recordMapper.updateById(record);

        BaseHubRecord updated = recordMapper.selectById(recordId);
        attachCells(Collections.singletonList(updated));
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<BaseHubRecord> batchUpdateRecords(Long tableId, Map<String, Object> payload, Long userId) {
        assertEditableTable(tableId, userId);
        List<Long> recordIds = normalizeIdList(payload == null ? null : payload.get("recordIds"));
        if (recordIds.isEmpty()) {
            throw new IllegalArgumentException("缺少待更新记录");
        }
        Map<String, Object> values = asObjectMap(payload == null ? null : payload.get("values"));
        if (values.isEmpty()) {
            throw new IllegalArgumentException("缺少批量更新内容");
        }

        List<BaseHubRecord> records = requireRecords(tableId, recordIds);
        List<BaseHubRecord> updatedRecords = new ArrayList<>();
        for (BaseHubRecord record : records) {
            updatedRecords.add(updateRecord(tableId, record.getId(), values, userId));
        }
        return updatedRecords;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDeleteRecords(Long tableId, List<Long> recordIds, Long userId) {
        assertEditableTable(tableId, userId);
        List<BaseHubRecord> records = requireRecords(tableId, recordIds);
        List<Long> validRecordIds = records.stream().map(BaseHubRecord::getId).distinct().toList();

        List<Long> commentIds = recordCommentMapper.selectList(new LambdaQueryWrapper<BaseHubRecordComment>()
                        .eq(BaseHubRecordComment::getTableId, tableId)
                        .in(BaseHubRecordComment::getRecordId, validRecordIds))
                .stream()
                .map(BaseHubRecordComment::getId)
                .filter(Objects::nonNull)
                .toList();
        if (!commentIds.isEmpty()) {
            recordCommentReadMapper.delete(new LambdaQueryWrapper<BaseHubRecordCommentRead>()
                    .in(BaseHubRecordCommentRead::getCommentId, commentIds));
        }
        recordCommentMapper.delete(new LambdaQueryWrapper<BaseHubRecordComment>()
                .eq(BaseHubRecordComment::getTableId, tableId)
                .in(BaseHubRecordComment::getRecordId, validRecordIds));
        recordCellMapper.delete(new LambdaQueryWrapper<BaseHubRecordCell>()
                .eq(BaseHubRecordCell::getTableId, tableId)
                .in(BaseHubRecordCell::getRecordId, validRecordIds));
        recordMapper.deleteBatchIds(validRecordIds);
    }

    @Override
    public List<BaseHubRecordComment> listRecordComments(Long tableId, Long recordId, Long userId) {
        BaseHubRecord record = assertViewableRecord(tableId, recordId, userId);
        List<BaseHubRecordComment> comments = recordCommentMapper.selectList(new LambdaQueryWrapper<BaseHubRecordComment>()
                .eq(BaseHubRecordComment::getRecordId, record.getId())
                .orderByAsc(BaseHubRecordComment::getCreatedAt)
                .orderByAsc(BaseHubRecordComment::getId));
        Map<Long, BaseHubRecordCommentRead> readMap = loadCommentReadMap(comments, userId);
        annotateCommentState(comments, userId, readMap);
        markCommentsAsRead(comments, userId, readMap);
        attachCommentUsers(comments);
        return comments;
    }

    @Override
    public Map<Long, Map<String, Object>> getCommentSummary(Long tableId, Long userId) {
        assertViewableTable(tableId, userId);
        List<BaseHubRecordComment> comments = recordCommentMapper.selectList(new LambdaQueryWrapper<BaseHubRecordComment>()
                .eq(BaseHubRecordComment::getTableId, tableId)
                .orderByAsc(BaseHubRecordComment::getId));
        Map<Long, BaseHubRecordCommentRead> readMap = loadCommentReadMap(comments, userId);
        Map<Long, Map<String, Object>> summary = new LinkedHashMap<>();
        for (BaseHubRecordComment comment : comments) {
            Map<String, Object> current = summary.computeIfAbsent(comment.getRecordId(), key -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("recordId", key);
                value.put("totalCount", 0);
                value.put("unreadCount", 0);
                value.put("mentionCount", 0);
                return value;
            });
            current.put("totalCount", ((Integer) current.get("totalCount")) + 1);
            boolean authoredByCurrentUser = Objects.equals(comment.getUserId(), userId);
            boolean read = authoredByCurrentUser || readMap.containsKey(comment.getId());
            boolean mentioned = containsMention(comment, userId);
            if (!read && !authoredByCurrentUser) {
                current.put("unreadCount", ((Integer) current.get("unreadCount")) + 1);
                if (mentioned) {
                    current.put("mentionCount", ((Integer) current.get("mentionCount")) + 1);
                }
            }
        }
        return summary;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubRecordComment addRecordComment(Long tableId, Long recordId, Map<String, Object> payload, Long userId) {
        BaseHubRecord record = assertViewableRecord(tableId, recordId, userId);
        String content = requireCommentContent(payload);
        List<Long> mentions = normalizeMentions(payload, record.getBaseId(), userId);

        BaseHubRecordComment comment = new BaseHubRecordComment();
        comment.setBaseId(record.getBaseId());
        comment.setTableId(record.getTableId());
        comment.setRecordId(record.getId());
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setMentions(mentions);
        recordCommentMapper.insert(comment);
        BaseHubRecordComment created = hydrateComment(recordCommentMapper.selectById(comment.getId()));
        sendMentionNotifications(record, created, userId);
        return created;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubRecordComment replyRecordComment(Long commentId, Map<String, Object> payload, Long userId) {
        BaseHubRecordComment parent = requireComment(commentId);
        permissionService.assertCanViewBase(parent.getBaseId(), userId);
        List<Long> mentions = normalizeMentions(payload, parent.getBaseId(), userId);

        BaseHubRecordComment reply = new BaseHubRecordComment();
        reply.setBaseId(parent.getBaseId());
        reply.setTableId(parent.getTableId());
        reply.setRecordId(parent.getRecordId());
        reply.setParentId(parent.getId());
        reply.setUserId(userId);
        reply.setContent(requireCommentContent(payload));
        reply.setMentions(mentions);
        recordCommentMapper.insert(reply);
        BaseHubRecord record = recordMapper.selectById(parent.getRecordId());
        BaseHubRecordComment created = hydrateComment(recordCommentMapper.selectById(reply.getId()));
        sendMentionNotifications(record, created, userId);
        return created;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecordComment(Long commentId, Long userId) {
        BaseHubRecordComment comment = requireComment(commentId);
        permissionService.assertCanViewBase(comment.getBaseId(), userId);
        if (!Objects.equals(comment.getUserId(), userId) && !permissionService.canManageMembers(comment.getBaseId(), userId)) {
            throw new IllegalArgumentException("无权删除该评论");
        }
        recordCommentMapper.deleteById(commentId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubView createView(Long tableId, BaseHubView payload, Long userId) {
        BaseHubTable table = assertEditableTable(tableId, userId);
        List<BaseHubField> fields = listFieldsInternal(tableId);

        BaseHubView view = new BaseHubView();
        view.setBaseId(table.getBaseId());
        view.setTableId(tableId);
        view.setName(defaultText(payload.getName(), defaultViewName(payload.getViewType())));
        view.setViewType(defaultText(payload.getViewType(), "grid"));
        view.setIsDefaultView(0);
        view.setConfigJson(normalizeViewConfig(payload.getConfigJson(), fields, view.getViewType()));
        view.setOrderIndex(nextViewOrder(tableId));
        viewMapper.insert(view);
        return viewMapper.selectById(view.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubView updateViewConfig(Long viewId, Map<String, Object> payload, Long userId) {
        BaseHubView view = viewMapper.selectById(viewId);
        if (view == null) {
            throw new IllegalArgumentException("视图不存在");
        }
        BaseHubTable table = assertEditableTable(view.getTableId(), userId);

        if (StringUtils.hasText(asString(payload.get("name")))) {
            view.setName(asString(payload.get("name")));
        }
        if (StringUtils.hasText(asString(payload.get("viewType")))) {
            view.setViewType(asString(payload.get("viewType")));
        }
        view.setConfigJson(normalizeViewConfig(asString(payload.get("configJson")), listFieldsInternal(table.getId()), view.getViewType()));
        viewMapper.updateById(view);
        return viewMapper.selectById(viewId);
    }

    @Override
    public List<BaseHubMemberVO> listMembers(Long baseId, Long userId) {
        return permissionService.getMembers(baseId, userId);
    }

    @Override
    public List<BaseHubInviteCandidateVO> searchInviteCandidates(Long baseId, String keyword, Long userId) {
        return permissionService.searchInviteCandidates(baseId, keyword, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubMember addMember(Long baseId, Map<String, Object> payload, Long userId) {
        Long targetUserId = asLong(payload.get("userId"));
        if (targetUserId == null) {
            throw new IllegalArgumentException("缺少 userId");
        }
        return permissionService.addMember(baseId, targetUserId, asString(payload.get("role")), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseHubMember updateMemberRole(Long baseId, Long memberId, Map<String, Object> payload, Long userId) {
        return permissionService.updateMemberRole(baseId, memberId, asString(payload.get("role")), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long baseId, Long memberId, Long userId) {
        permissionService.removeMember(baseId, memberId, userId);
    }

    private Map<String, Object> loadTableWorkspace(BaseHubBase base, BaseHubTable table) {
        List<BaseHubField> fields = listFieldsInternal(table.getId());
        List<BaseHubView> views = listViewsInternal(table.getId());
        List<BaseHubRecord> records = listRecordsInternal(table.getId());
        attachCells(records);
        BaseHubView activeView = resolveActiveView(table, views);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("base", base);
        payload.put("table", table);
        payload.put("activeView", activeView);
        payload.put("fields", fields);
        payload.put("views", views);
        payload.put("records", records);
        return payload;
    }

    private BaseHubRecord assertViewableRecord(Long tableId, Long recordId, Long userId) {
        BaseHubTable table = assertViewableTable(tableId, userId);
        BaseHubRecord record = recordMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getTableId(), table.getId())) {
            throw new IllegalArgumentException("记录不存在");
        }
        return record;
    }

    private void upsertRecordCell(BaseHubTable table,
                                  BaseHubRecord record,
                                  BaseHubField field,
                                  Object rawValue,
                                  BaseHubRecordCell existingCell) {
        if (rawValue == null || (rawValue instanceof String text && !StringUtils.hasText(text))) {
            if (existingCell != null) {
                recordCellMapper.deleteById(existingCell.getId());
            }
            return;
        }

        BaseHubRecordCell cell = existingCell != null ? existingCell : new BaseHubRecordCell();
        if (existingCell == null) {
            cell.setBaseId(table.getBaseId());
            cell.setTableId(table.getId());
            cell.setRecordId(record.getId());
            cell.setFieldId(field.getId());
        }

        if (isStructuredValue(rawValue)) {
            cell.setValueText(null);
            cell.setValueJson(JSON.toJSONString(rawValue));
        } else {
            cell.setValueText(String.valueOf(rawValue));
            cell.setValueJson(null);
        }

        if (existingCell == null) {
            recordCellMapper.insert(cell);
        } else {
            recordCellMapper.updateById(cell);
        }
    }

    private BaseHubTable createTableInternal(Long baseId, String name, String kind) {
        BaseHubTable table = new BaseHubTable();
        table.setBaseId(baseId);
        table.setName(defaultText(name, "主表"));
        table.setKind(defaultText(kind, "grid"));
        table.setOrderIndex(nextTableOrder(baseId));
        tableMapper.insert(table);
        return table;
    }

    private BaseHubField createPrimaryField(Long baseId, Long tableId) {
        BaseHubField field = new BaseHubField();
        field.setBaseId(baseId);
        field.setTableId(tableId);
        field.setName("名称");
        field.setFieldKey("name");
        field.setFieldType("text");
        field.setConfigJson(normalizeFieldConfig("text", "{}"));
        field.setRequired(1);
        field.setIsPrimaryField(1);
        field.setDescription("主显示字段");
        field.setOrderIndex(1);
        fieldMapper.insert(field);
        return field;
    }

    private BaseHubView createDefaultView(Long baseId, Long tableId, List<BaseHubField> fields) {
        BaseHubView view = new BaseHubView();
        view.setBaseId(baseId);
        view.setTableId(tableId);
        view.setName("Grid");
        view.setViewType("grid");
        view.setIsDefaultView(1);
        view.setConfigJson(buildDefaultViewConfig(fields));
        view.setOrderIndex(1);
        viewMapper.insert(view);
        return view;
    }

    private BaseHubBase assertViewableBase(Long baseId, Long userId) {
        BaseHubBase base = baseMapper.selectById(baseId);
        if (base == null) {
            throw new IllegalArgumentException("Base 不存在");
        }
        permissionService.assertCanViewBase(baseId, userId);
        permissionService.attachPermissionInfo(base, userId);
        return base;
    }

    private BaseHubBase assertEditableBase(Long baseId, Long userId) {
        BaseHubBase base = baseMapper.selectById(baseId);
        if (base == null) {
            throw new IllegalArgumentException("Base 不存在");
        }
        permissionService.assertCanEditBase(baseId, userId);
        permissionService.attachPermissionInfo(base, userId);
        return base;
    }

    private BaseHubTable assertViewableTable(Long tableId, Long userId) {
        BaseHubTable table = tableMapper.selectById(tableId);
        if (table == null) {
            throw new IllegalArgumentException("数据表不存在");
        }
        permissionService.assertCanViewBase(table.getBaseId(), userId);
        return table;
    }

    private BaseHubTable assertEditableTable(Long tableId, Long userId) {
        BaseHubTable table = tableMapper.selectById(tableId);
        if (table == null) {
            throw new IllegalArgumentException("数据表不存在");
        }
        permissionService.assertCanEditBase(table.getBaseId(), userId);
        return table;
    }

    private BaseHubField requireField(Long tableId, Long fieldId) {
        BaseHubField field = fieldMapper.selectById(fieldId);
        if (field == null || !Objects.equals(field.getTableId(), tableId)) {
            throw new IllegalArgumentException("字段不存在");
        }
        return field;
    }

    private List<BaseHubRecord> requireRecords(Long tableId, List<Long> recordIds) {
        List<Long> normalizedIds = recordIds == null ? Collections.emptyList() : recordIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (normalizedIds.isEmpty()) {
            throw new IllegalArgumentException("记录不存在");
        }
        List<BaseHubRecord> records = recordMapper.selectBatchIds(normalizedIds).stream()
                .filter(record -> Objects.equals(record.getTableId(), tableId))
                .toList();
        if (records.size() != normalizedIds.size()) {
            throw new IllegalArgumentException("部分记录不存在或不属于当前数据表");
        }
        return normalizedIds.stream()
                .map(id -> records.stream().filter(record -> Objects.equals(record.getId(), id)).findFirst().orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    private List<BaseHubField> listFieldsInternal(Long tableId) {
        return fieldMapper.selectList(new LambdaQueryWrapper<BaseHubField>()
                .eq(BaseHubField::getTableId, tableId)
                .orderByAsc(BaseHubField::getOrderIndex)
                .orderByAsc(BaseHubField::getId));
    }

    private List<BaseHubView> listViewsInternal(Long tableId) {
        return viewMapper.selectList(new LambdaQueryWrapper<BaseHubView>()
                .eq(BaseHubView::getTableId, tableId)
                .orderByAsc(BaseHubView::getOrderIndex)
                .orderByAsc(BaseHubView::getId));
    }

    private List<BaseHubRecord> listRecordsInternal(Long tableId) {
        return recordMapper.selectList(new LambdaQueryWrapper<BaseHubRecord>()
                .eq(BaseHubRecord::getTableId, tableId)
                .orderByAsc(BaseHubRecord::getSortOrder)
                .orderByAsc(BaseHubRecord::getId));
    }

    private void attachCells(List<BaseHubRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> recordIds = records.stream().map(BaseHubRecord::getId).toList();
        List<BaseHubRecordCell> cells = recordCellMapper.selectList(new LambdaQueryWrapper<BaseHubRecordCell>()
                .in(BaseHubRecordCell::getRecordId, recordIds)
                .orderByAsc(BaseHubRecordCell::getId));
        Map<Long, List<BaseHubRecordCell>> grouped = cells.stream()
                .collect(Collectors.groupingBy(BaseHubRecordCell::getRecordId));
        for (BaseHubRecord record : records) {
            record.setCells(new ArrayList<>(grouped.getOrDefault(record.getId(), Collections.emptyList())));
        }
    }

    private Map<String, Object> buildCapabilities() {
        Map<String, Object> capabilities = new LinkedHashMap<>();
        capabilities.put("formula", Map.of("status", "beta", "label", "基础模板公式"));
        capabilities.put("relation", Map.of("status", "beta", "label", "关联记录"));
        capabilities.put("views", Map.of("status", "available", "label", "视图配置持久化"));
        capabilities.put("gallery", Map.of("status", "available", "label", "画廊展示"));
        capabilities.put("chart", Map.of("status", "available", "label", "图表分析"));
        capabilities.put("dashboard", Map.of("status", "available", "label", "经营仪表盘"));
        capabilities.put("collaboration", Map.of("status", "beta", "label", "成员与角色协作"));
        capabilities.put("comments", Map.of("status", "beta", "label", "评论"));
        capabilities.put("revision", Map.of("status", "planned", "label", "历史版本"));
        capabilities.put("realtime", Map.of("status", "planned", "label", "实时协作"));
        return capabilities;
    }

    private List<Map<String, Object>> buildFieldCatalog() {
        List<Map<String, Object>> catalog = new ArrayList<>();
        catalog.add(buildFieldCatalogItem("text", "文本", "单行或多行文本"));
        catalog.add(buildFieldCatalogItem("number", "数字", "用于金额、数量和评分"));
        catalog.add(buildFieldCatalogItem("date", "日期", "用于时间节点和日历"));
        catalog.add(buildFieldCatalogItem("checkbox", "复选框", "用于勾选完成、启用和布尔状态"));
        catalog.add(buildFieldCatalogItem("attachment", "附件", "用于上传图片、文档和其他文件"));
        catalog.add(buildFieldCatalogItem("select", "单选", "从固定选项中选择"));
        catalog.add(buildFieldCatalogItem("multi_select", "多选", "从固定选项中选择多个值"));
        catalog.add(buildFieldCatalogItem("relation", "关联", "关联到另一张表的记录"));
        catalog.add(buildFieldCatalogItem("formula", "公式", "通过模板表达式生成结果"));
        catalog.add(buildFieldCatalogItem("created_at", "创建时间", "系统记录创建时间，只读"));
        catalog.add(buildFieldCatalogItem("updated_at", "更新时间", "系统记录最后更新时间，只读"));
        catalog.add(buildFieldCatalogItem("created_by", "创建人", "系统记录创建人，只读"));
        catalog.add(buildFieldCatalogItem("updated_by", "更新人", "系统记录最后更新人，只读"));
        return catalog;
    }

    private Map<String, Object> buildFieldCatalogItem(String type, String label, String description) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("type", type);
        item.put("label", label);
        item.put("description", description);
        return item;
    }

    private int nextTableOrder(Long baseId) {
        List<BaseHubTable> tables = tableMapper.selectList(new LambdaQueryWrapper<BaseHubTable>()
                .eq(BaseHubTable::getBaseId, baseId)
                .orderByDesc(BaseHubTable::getOrderIndex)
                .last("LIMIT 1"));
        return tables.isEmpty() ? 1 : tables.get(0).getOrderIndex() + 1;
    }

    private int nextFieldOrder(Long tableId) {
        List<BaseHubField> fields = fieldMapper.selectList(new LambdaQueryWrapper<BaseHubField>()
                .eq(BaseHubField::getTableId, tableId)
                .orderByDesc(BaseHubField::getOrderIndex)
                .last("LIMIT 1"));
        return fields.isEmpty() ? 1 : fields.get(0).getOrderIndex() + 1;
    }

    private int nextViewOrder(Long tableId) {
        List<BaseHubView> views = viewMapper.selectList(new LambdaQueryWrapper<BaseHubView>()
                .eq(BaseHubView::getTableId, tableId)
                .orderByDesc(BaseHubView::getOrderIndex)
                .last("LIMIT 1"));
        return views.isEmpty() ? 1 : views.get(0).getOrderIndex() + 1;
    }

    private int nextRecordOrder(Long tableId) {
        List<BaseHubRecord> records = recordMapper.selectList(new LambdaQueryWrapper<BaseHubRecord>()
                .eq(BaseHubRecord::getTableId, tableId)
                .orderByDesc(BaseHubRecord::getSortOrder)
                .last("LIMIT 1"));
        return records.isEmpty() ? 1 : records.get(0).getSortOrder() + 1;
    }

    private boolean hasPrimaryField(Long tableId) {
        return fieldMapper.selectCount(new LambdaQueryWrapper<BaseHubField>()
                .eq(BaseHubField::getTableId, tableId)
                .eq(BaseHubField::getIsPrimaryField, 1)) > 0;
    }

    private String buildFieldKey(String incomingKey, String fieldName) {
        String source = StringUtils.hasText(incomingKey) ? incomingKey : fieldName;
        String normalized = source.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        normalized = normalized.replaceAll("^_+|_+$", "");
        return StringUtils.hasText(normalized) ? normalized : "field_" + System.currentTimeMillis();
    }

    private String normalizeFieldConfig(String fieldType, String json) {
        String normalizedType = defaultText(fieldType, "text");
        Map<String, Object> raw = parseJsonObject(json);
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("type", normalizedType);

        switch (normalizedType) {
            case "number" -> config.put("number", Map.of(
                    "precision", asInt(readConfigValue(raw, "number", "precision"), 0),
                    "format", defaultText(asString(readConfigValue(raw, "number", "format")), "decimal")
            ));
            case "date" -> config.put("date", Map.of(
                    "format", defaultText(asString(readConfigValue(raw, "date", "format")), "YYYY-MM-DD"),
                    "includeTime", asBoolean(readConfigValue(raw, "date", "includeTime"), false)
            ));
            case "select", "multi_select" -> config.put("select", Map.of(
                    "options", normalizeSelectOptions(raw)
            ));
            case "checkbox" -> config.put("checkbox", Map.of(
                    "checkedLabel", defaultText(asString(readConfigValue(raw, "checkbox", "checkedLabel")), "已勾选"),
                    "uncheckedLabel", defaultText(asString(readConfigValue(raw, "checkbox", "uncheckedLabel")), "未勾选")
            ));
            case "attachment" -> config.put("attachment", Map.of(
                    "multiple", asBoolean(readConfigValue(raw, "attachment", "multiple"), true),
                    "maxCount", asInt(readConfigValue(raw, "attachment", "maxCount"), 5),
                    "accept", defaultText(asString(readConfigValue(raw, "attachment", "accept")), "")
            ));
            case "relation" -> {
                Map<String, Object> relation = new LinkedHashMap<>();
                relation.put("targetTableId", asLong(readConfigValue(raw, "relation", "targetTableId")));
                relation.put("displayFieldId", asLong(readConfigValue(raw, "relation", "displayFieldId")));
                relation.put("multiple", asBoolean(readConfigValue(raw, "relation", "multiple"), true));
                relation.put("syncMode", defaultText(asString(readConfigValue(raw, "relation", "syncMode")), "manual"));
                config.put("relation", relation);
            }
            case "formula" -> {
                Map<String, Object> formula = new LinkedHashMap<>();
                formula.put("expression", defaultText(asString(readConfigValue(raw, "formula", "expression")), ""));
                formula.put("resultType", defaultText(asString(readConfigValue(raw, "formula", "resultType")), "text"));
                config.put("formula", formula);
            }
            case "created_at", "updated_at", "created_by", "updated_by" -> config.put("system", Map.of(
                    "source", normalizedType,
                    "readonly", true
            ));
            default -> config.put("text", Map.of(
                    "multiline", asBoolean(readConfigValue(raw, "text", "multiline"), false)
            ));
        }
        return JSON.toJSONString(config);
    }

    private List<Map<String, Object>> normalizeSelectOptions(Map<String, Object> raw) {
        Object optionsValue = readConfigValue(raw, "select", "options");
        if (optionsValue instanceof List<?> options && !options.isEmpty()) {
            List<Map<String, Object>> normalized = new ArrayList<>();
            for (Object option : options) {
                if (option instanceof Map<?, ?> optionMap) {
                    String label = defaultText(asString(optionMap.get("label")), asString(optionMap.get("value")));
                    normalized.add(Map.of(
                            "label", label,
                            "value", defaultText(asString(optionMap.get("value")), label)
                    ));
                } else if (option != null) {
                    String label = String.valueOf(option).trim();
                    if (!label.isEmpty()) {
                        normalized.add(Map.of("label", label, "value", label));
                    }
                }
            }
            if (!normalized.isEmpty()) {
                return normalized;
            }
        }
        return Collections.emptyList();
    }

    private String normalizeViewConfig(String json, List<BaseHubField> fields, String viewType) {
        Map<String, Object> raw = parseJsonObject(json);
        String normalizedViewType = defaultText(viewType, "grid");
        List<Long> visibleFieldIds = normalizeVisibleFieldIds(raw.get("visibleFieldIds"), fields);
        Long frozenFieldId = asLong(raw.get("frozenFieldId"));
        boolean frozenFieldVisible = frozenFieldId != null && visibleFieldIds.contains(frozenFieldId);
        if (!frozenFieldVisible) {
            frozenFieldId = visibleFieldIds.isEmpty() ? null : visibleFieldIds.get(0);
        }

        Map<String, Object> config = new LinkedHashMap<>();
        config.put("layout", defaultText(asString(raw.get("layout")), "comfortable"));
        config.put("visibleFieldIds", visibleFieldIds);
        config.put("frozenFieldId", frozenFieldId);
        config.put("showFieldDescription", asBoolean(raw.get("showFieldDescription"), false));
        config.put("groupFieldId", "grid".equals(normalizedViewType) ? normalizeGroupFieldId(raw.get("groupFieldId"), fields) : null);
        config.put("kanbanFieldId", "kanban".equals(normalizedViewType) ? normalizeKanbanFieldId(raw.get("kanbanFieldId"), fields) : null);
        config.put("calendarFieldId", "calendar".equals(normalizedViewType) ? normalizeCalendarFieldId(raw.get("calendarFieldId"), fields) : null);
        config.put("galleryTitleFieldId", "gallery".equals(normalizedViewType) ? normalizeFieldId(raw.get("galleryTitleFieldId"), fields) : null);
        config.put("gallerySubtitleFieldId", "gallery".equals(normalizedViewType) ? normalizeFieldId(raw.get("gallerySubtitleFieldId"), fields) : null);
        config.put("galleryCoverFieldId", "gallery".equals(normalizedViewType) ? normalizeGalleryCoverFieldId(raw.get("galleryCoverFieldId"), fields) : null);
        config.put("chartType", "chart".equals(normalizedViewType) ? normalizeChartType(raw.get("chartType")) : "");
        config.put("chartDimensionFieldId", "chart".equals(normalizedViewType) ? normalizeFieldId(raw.get("chartDimensionFieldId"), fields) : null);
        config.put("chartMetricFieldId", "chart".equals(normalizedViewType) ? normalizeMetricFieldId(raw.get("chartMetricFieldId"), fields) : null);
        config.put("chartAggregation", "chart".equals(normalizedViewType) ? normalizeAggregation(raw.get("chartAggregation")) : "");
        config.put("dashboardChartType", "dashboard".equals(normalizedViewType) ? normalizeChartType(raw.get("dashboardChartType")) : "");
        config.put("dashboardDimensionFieldId", "dashboard".equals(normalizedViewType) ? normalizeFieldId(raw.get("dashboardDimensionFieldId"), fields) : null);
        config.put("dashboardMetricFieldId", "dashboard".equals(normalizedViewType) ? normalizeMetricFieldId(raw.get("dashboardMetricFieldId"), fields) : null);
        config.put("dashboardAggregation", "dashboard".equals(normalizedViewType) ? normalizeAggregation(raw.get("dashboardAggregation")) : "");
        config.put("formFieldIds", "form".equals(normalizedViewType) ? normalizeFormFieldIds(raw.get("formFieldIds"), visibleFieldIds, fields) : Collections.emptyList());
        config.put("formTitle", "form".equals(normalizedViewType) ? normalizeViewText(raw.get("formTitle"), "") : "");
        config.put("formDescription", "form".equals(normalizedViewType) ? normalizeViewText(raw.get("formDescription"), "") : "");
        config.put("formSubmitLabel", "form".equals(normalizedViewType) ? normalizeViewText(raw.get("formSubmitLabel"), "提交记录") : "");
        config.put("filters", normalizeViewFilters(raw.get("filters"), fields));
        config.put("sorts", normalizeViewSorts(raw.get("sorts"), fields));
        return JSON.toJSONString(config);
    }

    private String buildDefaultViewConfig(List<BaseHubField> fields) {
        return normalizeViewConfig("{}", fields, "grid");
    }

    private List<Long> normalizeVisibleFieldIds(Object value, List<BaseHubField> fields) {
        List<Long> allFieldIds = fields.stream().map(BaseHubField::getId).toList();
        if (value instanceof List<?> entries && !entries.isEmpty()) {
            List<Long> ids = entries.stream()
                    .map(this::asLong)
                    .filter(Objects::nonNull)
                    .filter(allFieldIds::contains)
                    .distinct()
                    .collect(Collectors.toCollection(ArrayList::new));
            if (!ids.isEmpty()) {
                return ids;
            }
        }
        return new ArrayList<>(allFieldIds);
    }

    private void appendFieldToViews(Long tableId, Long fieldId) {
        List<BaseHubField> fields = listFieldsInternal(tableId);
        for (BaseHubView view : listViewsInternal(tableId)) {
            Map<String, Object> raw = parseJsonObject(view.getConfigJson());
            List<Long> visibleFieldIds = normalizeVisibleFieldIds(raw.get("visibleFieldIds"), fields);
            if (!visibleFieldIds.contains(fieldId)) {
                visibleFieldIds.add(fieldId);
                raw.put("visibleFieldIds", visibleFieldIds);
                if (raw.get("frozenFieldId") == null) {
                    raw.put("frozenFieldId", visibleFieldIds.get(0));
                }
                view.setConfigJson(normalizeViewConfig(JSON.toJSONString(raw), fields, view.getViewType()));
                viewMapper.updateById(view);
            }
        }
    }

    private void normalizeAllViewsForTable(Long tableId) {
        List<BaseHubField> fields = listFieldsInternal(tableId);
        for (BaseHubView view : listViewsInternal(tableId)) {
            String normalizedConfig = normalizeViewConfig(view.getConfigJson(), fields, view.getViewType());
            if (!Objects.equals(normalizedConfig, view.getConfigJson())) {
                view.setConfigJson(normalizedConfig);
                viewMapper.updateById(view);
            }
        }
    }

    private Long normalizeGroupFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream().anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private Long normalizeFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream().anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private Long normalizeKanbanFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream()
                .filter(field -> "select".equals(field.getFieldType()))
                .anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private Long normalizeCalendarFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream()
                .filter(field -> "date".equals(field.getFieldType()))
                .anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private Long normalizeGalleryCoverFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream()
                .filter(field -> "attachment".equals(field.getFieldType()))
                .anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private Long normalizeMetricFieldId(Object value, List<BaseHubField> fields) {
        Long fieldId = asLong(value);
        if (fieldId == null) {
            return null;
        }
        return fields.stream()
                .filter(field -> "number".equals(field.getFieldType()))
                .anyMatch(field -> Objects.equals(field.getId(), fieldId)) ? fieldId : null;
    }

    private String normalizeChartType(Object value) {
        String chartType = defaultText(asString(value), "bar").toLowerCase(Locale.ROOT);
        return List.of("bar", "line", "pie", "doughnut").contains(chartType) ? chartType : "bar";
    }

    private String normalizeAggregation(Object value) {
        String aggregation = defaultText(asString(value), "count").toLowerCase(Locale.ROOT);
        return List.of("count", "sum", "avg", "max", "min").contains(aggregation) ? aggregation : "count";
    }

    private List<Long> normalizeFormFieldIds(Object value, List<Long> visibleFieldIds, List<BaseHubField> fields) {
        Set<Long> supportedFieldIds = fields.stream()
                .filter(field -> !isReadonlyField(field) && !"formula".equals(field.getFieldType()))
                .map(BaseHubField::getId)
                .collect(Collectors.toCollection(HashSet::new));
        if (value instanceof List<?> entries && !entries.isEmpty()) {
            List<Long> ids = entries.stream()
                    .map(this::asLong)
                    .filter(Objects::nonNull)
                    .filter(supportedFieldIds::contains)
                    .distinct()
                    .collect(Collectors.toCollection(ArrayList::new));
            if (!ids.isEmpty()) {
                return ids;
            }
        }
        return visibleFieldIds.stream()
                .filter(supportedFieldIds::contains)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private String normalizeViewText(Object value, String fallback) {
        String text = asString(value);
        return StringUtils.hasText(text) ? text.trim() : fallback;
    }

    private boolean isReadonlyField(BaseHubField field) {
        return field != null && isReadonlyFieldType(field.getFieldType());
    }

    private boolean isReadonlyFieldType(String fieldType) {
        return List.of("created_at", "updated_at", "created_by", "updated_by").contains(defaultText(fieldType, ""));
    }

    private List<Map<String, Object>> normalizeViewFilters(Object value, List<BaseHubField> fields) {
        if (!(value instanceof List<?> entries) || entries.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> fieldIds = fields.stream().map(BaseHubField::getId).toList();
        List<Map<String, Object>> filters = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> rule)) {
                continue;
            }
            Long fieldId = asLong(rule.get("fieldId"));
            String operator = defaultText(asString(rule.get("operator")), "contains");
            if (fieldId == null || !fieldIds.contains(fieldId)) {
                continue;
            }
            if (!List.of("contains", "equals", "not_equals", "empty", "not_empty").contains(operator)) {
                continue;
            }
            Map<String, Object> normalized = new LinkedHashMap<>();
            normalized.put("fieldId", fieldId);
            normalized.put("operator", operator);
            normalized.put("value", operator.equals("empty") || operator.equals("not_empty") ? "" : defaultText(asString(rule.get("value")), ""));
            filters.add(normalized);
        }
        return filters;
    }

    private List<Map<String, Object>> normalizeViewSorts(Object value, List<BaseHubField> fields) {
        if (!(value instanceof List<?> entries) || entries.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> fieldIds = fields.stream().map(BaseHubField::getId).toList();
        List<Map<String, Object>> sorts = new ArrayList<>();
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> rule)) {
                continue;
            }
            Long fieldId = asLong(rule.get("fieldId"));
            if (fieldId == null || !fieldIds.contains(fieldId)) {
                continue;
            }
            String direction = "desc".equalsIgnoreCase(asString(rule.get("direction"))) ? "desc" : "asc";
            Map<String, Object> normalized = new LinkedHashMap<>();
            normalized.put("fieldId", fieldId);
            normalized.put("direction", direction);
            sorts.add(normalized);
        }
        return sorts;
    }

    private BaseHubView resolveActiveView(BaseHubTable table, List<BaseHubView> views) {
        if (views.isEmpty()) {
            return null;
        }
        if (table.getDefaultViewId() != null) {
            for (BaseHubView view : views) {
                if (Objects.equals(view.getId(), table.getDefaultViewId())) {
                    return view;
                }
            }
        }
        return views.get(0);
    }

    private BaseHubRecordComment requireComment(Long commentId) {
        BaseHubRecordComment comment = recordCommentMapper.selectById(commentId);
        if (comment == null) {
            throw new IllegalArgumentException("评论不存在");
        }
        return comment;
    }

    private BaseHubRecordComment hydrateComment(BaseHubRecordComment comment) {
        if (comment == null) {
            return null;
        }
        attachCommentUsers(Collections.singletonList(comment));
        comment.setRead(Boolean.TRUE);
        comment.setMentioned(Boolean.FALSE);
        return comment;
    }

    private Map<Long, BaseHubRecordCommentRead> loadCommentReadMap(List<BaseHubRecordComment> comments, Long userId) {
        if (comments == null || comments.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> commentIds = comments.stream()
                .map(BaseHubRecordComment::getId)
                .filter(Objects::nonNull)
                .toList();
        if (commentIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return recordCommentReadMapper.selectList(new LambdaQueryWrapper<BaseHubRecordCommentRead>()
                        .eq(BaseHubRecordCommentRead::getUserId, userId)
                        .in(BaseHubRecordCommentRead::getCommentId, commentIds))
                .stream()
                .collect(Collectors.toMap(BaseHubRecordCommentRead::getCommentId, value -> value, (left, right) -> left));
    }

    private void annotateCommentState(List<BaseHubRecordComment> comments,
                                      Long userId,
                                      Map<Long, BaseHubRecordCommentRead> readMap) {
        for (BaseHubRecordComment comment : comments) {
            boolean authoredByCurrentUser = Objects.equals(comment.getUserId(), userId);
            comment.setRead(authoredByCurrentUser || readMap.containsKey(comment.getId()));
            comment.setMentioned(containsMention(comment, userId));
        }
    }

    private void markCommentsAsRead(List<BaseHubRecordComment> comments,
                                    Long userId,
                                    Map<Long, BaseHubRecordCommentRead> readMap) {
        for (BaseHubRecordComment comment : comments) {
            if (Objects.equals(comment.getUserId(), userId) || readMap.containsKey(comment.getId())) {
                continue;
            }
            BaseHubRecordCommentRead read = new BaseHubRecordCommentRead();
            read.setCommentId(comment.getId());
            read.setUserId(userId);
            recordCommentReadMapper.insert(read);
        }
    }

    private boolean containsMention(BaseHubRecordComment comment, Long userId) {
        return comment.getMentions() != null && comment.getMentions().stream().anyMatch(id -> Objects.equals(id, userId));
    }

    private List<Long> normalizeMentions(Map<String, Object> payload, Long baseId, Long currentUserId) {
        Object rawMentions = payload == null ? null : payload.get("mentions");
        if (!(rawMentions instanceof Collection<?> collection) || collection.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> mentions = new ArrayList<>();
        for (Object entry : collection) {
            Long candidate = asLong(entry);
            if (candidate == null || Objects.equals(candidate, currentUserId)) {
                continue;
            }
            try {
                permissionService.assertCanViewBase(baseId, candidate);
                if (!mentions.contains(candidate)) {
                    mentions.add(candidate);
                }
            } catch (Exception ignored) {
                // Ignore users outside the current Base visibility scope.
            }
        }
        return mentions;
    }

    private void sendMentionNotifications(BaseHubRecord record, BaseHubRecordComment comment, Long currentUserId) {
        if (record == null || comment == null || comment.getMentions() == null || comment.getMentions().isEmpty()) {
            return;
        }
        User author = userMapper.selectById(currentUserId);
        String authorName = author == null ? ("用户#" + currentUserId) : defaultText(author.getNickname(), author.getUsername());
        String recordName = defaultText(record.getDisplayValue(), "未命名记录");
        for (Long mentionedUserId : comment.getMentions()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("source", "BaseHub");
            data.put("actionUrl", "/basehub");
            data.put("baseId", record.getBaseId());
            data.put("tableId", record.getTableId());
            data.put("recordId", record.getId());
            data.put("commentId", comment.getId());
            String title = "BaseHub 评论提及";
            String content = authorName + " 在记录「" + recordName + "」的评论中提及了你";
            notificationService.sendNotification(mentionedUserId, "mention", title, content, data);
        }
    }

    private void attachCommentUsers(List<BaseHubRecordComment> comments) {
        if (comments == null || comments.isEmpty()) {
            return;
        }
        List<Long> userIds = comments.stream()
                .map(BaseHubRecordComment::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return;
        }
        Map<Long, User> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user, (left, right) -> left));
        for (BaseHubRecordComment comment : comments) {
            User user = userMap.get(comment.getUserId());
            if (user == null) {
                continue;
            }
            comment.setUsername(user.getUsername());
            comment.setNickname(user.getNickname());
            comment.setAvatar(user.getAvatar());
        }
    }

    private String defaultViewName(String viewType) {
        return switch (defaultText(viewType, "grid")) {
            case "kanban" -> "Kanban";
            case "calendar" -> "Calendar";
            case "form" -> "Form";
            case "gallery" -> "Gallery";
            case "chart" -> "Chart";
            case "dashboard" -> "Dashboard";
            default -> "Grid";
        };
    }

    private Map<String, Object> parseJsonObject(String json) {
        if (!StringUtils.hasText(json)) {
            return new LinkedHashMap<>();
        }
        try {
            return JSON.parseObject(json, LinkedHashMap.class);
        } catch (Exception ignored) {
            return new LinkedHashMap<>();
        }
    }

    private Object readConfigValue(Map<String, Object> raw, String sectionKey, String fieldKey) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        Object section = raw.get(sectionKey);
        if (section instanceof Map<?, ?> sectionMap && sectionMap.containsKey(fieldKey)) {
            return sectionMap.get(fieldKey);
        }
        return raw.get(fieldKey);
    }

    private String defaultText(String value, String fallback) {
        return StringUtils.hasText(value) ? value : fallback;
    }

    private String requireCommentContent(Map<String, Object> payload) {
        String content = asString(payload == null ? null : payload.get("content"));
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("评论内容不能为空");
        }
        return content.trim();
    }

    private int flag(Integer value) {
        return value != null && value == 1 ? 1 : 0;
    }

    private Object extractValue(Map<String, Object> payload, BaseHubField field) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        if (payload.containsKey(field.getFieldKey())) {
            return payload.get(field.getFieldKey());
        }
        if (payload.containsKey(field.getName())) {
            return payload.get(field.getName());
        }
        return payload.get(String.valueOf(field.getId()));
    }

    private boolean containsFieldValue(Map<String, Object> payload, BaseHubField field) {
        if (payload == null || payload.isEmpty()) {
            return false;
        }
        return payload.containsKey(field.getFieldKey())
                || payload.containsKey(field.getName())
                || payload.containsKey(String.valueOf(field.getId()));
    }

    private String resolveRecordDisplayValue(Object rawValue) {
        if (rawValue == null) {
            return "未命名记录";
        }
        String value = isStructuredValue(rawValue) ? stringifyStructuredValue(rawValue) : String.valueOf(rawValue);
        return StringUtils.hasText(value) ? value : "未命名记录";
    }

    private String stringifyStructuredValue(Object value) {
        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .map(this::stringifyStructuredValue)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining(", "));
        }
        if (value instanceof Map<?, ?> mapValue) {
            Object label = mapValue.get("label");
            if (label != null) {
                return String.valueOf(label);
            }
            return mapValue.values().stream()
                    .map(this::stringifyStructuredValue)
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining(" / "));
        }
        return value == null ? "" : String.valueOf(value);
    }

    private boolean isStructuredValue(Object value) {
        return value instanceof Map<?, ?> || value instanceof Collection<?> || value.getClass().isArray();
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Map<String, Object> asObjectMap(Object value) {
        if (!(value instanceof Map<?, ?> rawMap) || rawMap.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
            String key = asString(entry.getKey());
            if (StringUtils.hasText(key)) {
                result.put(key, entry.getValue());
            }
        }
        return result;
    }

    private List<Long> normalizeIdList(Object value) {
        if (!(value instanceof Collection<?> collection) || collection.isEmpty()) {
            return Collections.emptyList();
        }
        return collection.stream()
                .map(this::asLong)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private Integer asInt(Object value, int fallback) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean asBoolean(Object value, boolean fallback) {
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean boolValue) {
            return boolValue;
        }
        return "true".equalsIgnoreCase(String.valueOf(value)) || "1".equals(String.valueOf(value));
    }
}
