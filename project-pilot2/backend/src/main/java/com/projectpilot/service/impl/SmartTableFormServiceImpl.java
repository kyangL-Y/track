package com.projectpilot.service.impl;

import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableForm;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableFormMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import com.projectpilot.mapper.SmartTableMapper;
import com.projectpilot.service.SmartTableFormService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SmartTableFormServiceImpl implements SmartTableFormService {

    private final SmartTableFormMapper formMapper;
    private final SmartTableRecordMapper recordMapper;
    private final SmartTableMapper tableMapper;
    private final SmartTableFieldMapper fieldMapper;

    @Override
    public List<SmartTableForm> getFormsByTableId(Long tableId, Long userId) {
        validateTableOwner(tableId, userId);
        return formMapper.selectByTableId(tableId);
    }

    @Override
    public SmartTableForm getFormById(Long id) {
        return formMapper.selectById(id);
    }

    @Override
    public SmartTableForm getFormByToken(String token) {
        return formMapper.selectByToken(token);
    }

    @Override
    public SmartTableForm createForm(Long tableId, SmartTableForm form, Long userId) {
        validateTableOwner(tableId, userId);
        Map<String, Object> normalizedSettings = normalizeAndValidateSettings(tableId, userId, form.getSettings());
        form.setTableId(tableId);
        form.setToken(UUID.randomUUID().toString());
        form.setEnabled(form.getEnabled() == null ? 1 : form.getEnabled());
        form.setResponseCount(0);
        form.setSettings(normalizedSettings);
        formMapper.insert(form);
        return form;
    }

    @Override
    public SmartTableForm updateForm(Long tableId, Long formId, SmartTableForm form, Long userId) {
        validateTableOwner(tableId, userId);

        SmartTableForm existing = formMapper.selectById(formId);
        if (existing == null || existing.getDeleted() != null && existing.getDeleted() == 1) {
            throw new RuntimeException("表单不存在");
        }
        if (!Objects.equals(existing.getTableId(), tableId)) {
            throw new RuntimeException("表单不属于当前表格");
        }

        LambdaUpdateWrapper<SmartTableForm> updateWrapper = new LambdaUpdateWrapper<>();
        Map<String, Object> normalizedSettings = normalizeAndValidateSettings(tableId, userId, form.getSettings());
        updateWrapper.eq(SmartTableForm::getId, formId)
                .set(SmartTableForm::getName, form.getName())
                .set(SmartTableForm::getFields, form.getFields())
                .set(SmartTableForm::getSettings, normalizedSettings)
                .set(SmartTableForm::getEnabled, form.getEnabled())
                .set(SmartTableForm::getExpiresAt, form.getExpiresAt())
                .set(SmartTableForm::getMaxResponses, form.getMaxResponses());
        formMapper.update(null, updateWrapper);

        return formMapper.selectById(formId);
    }

    @Override
    public void deleteForm(Long tableId, Long formId, Long userId) {
        validateTableOwner(tableId, userId);

        SmartTableForm existing = formMapper.selectById(formId);
        if (existing == null || existing.getDeleted() != null && existing.getDeleted() == 1) {
            throw new RuntimeException("表单不存在");
        }
        if (!Objects.equals(existing.getTableId(), tableId)) {
            throw new RuntimeException("表单不属于当前表格");
        }

        formMapper.deleteById(formId);
    }

    @Override
    @Transactional
    public SmartTableRecord submitForm(String token, Map<String, Object> data) {
        SmartTableForm form = formMapper.selectByTokenForUpdate(token);
        if (form == null) {
            throw new RuntimeException("表单不存在");
        }
        if (form.getEnabled() == null || form.getEnabled() != 1) {
            throw new RuntimeException("表单已禁用");
        }
        if (form.getExpiresAt() != null && LocalDateTime.now().isAfter(form.getExpiresAt())) {
            throw new RuntimeException("表单已过期");
        }
        if (form.getMaxResponses() != null && form.getMaxResponses() > 0
                && form.getResponseCount() != null && form.getResponseCount() >= form.getMaxResponses()) {
            throw new RuntimeException("表单已达到最大回复数");
        }

        Map<String, Object> requestData = data == null ? Collections.emptyMap() : data;

        // Filter data to only allowed fields
        Set<String> allowedKeys = new HashSet<>();
        if (form.getFields() != null) {
            for (Map<String, Object> f : form.getFields()) {
                String key = (String) f.get("fieldKey");
                if (key != null) allowedKeys.add(key);
            }
        }

        Map<String, Object> cleanData = new HashMap<>();
        for (Map.Entry<String, Object> entry : requestData.entrySet()) {
            if (allowedKeys.isEmpty() || allowedKeys.contains(entry.getKey())) {
                Object val = entry.getValue();
                if (val instanceof String) {
                    // Sanitize HTML to prevent XSS attacks
                    val = StringEscapeUtils.escapeHtml4((String) val);
                }
                cleanData.put(entry.getKey(), val);
            }
        }

        SmartTableRecord record = new SmartTableRecord();
        record.setTableId(form.getTableId());
        record.setData(cleanData);
        cleanData.put("_source", "form");
        cleanData.put("_formId", form.getId());
        recordMapper.insert(record);
        routeSubmissionToTargetTables(form, cleanData, record);

        form.setResponseCount((form.getResponseCount() != null ? form.getResponseCount() : 0) + 1);
        formMapper.updateById(form);

        return record;
    }

    @Override
    public List<SmartTableRecord> getFormResponses(Long tableId, Long formId, Long userId) {
        validateTableOwner(tableId, userId);

        SmartTableForm form = formMapper.selectById(formId);
        if (form == null || form.getDeleted() != null && form.getDeleted() == 1) {
            throw new RuntimeException("表单不存在");
        }
        if (!Objects.equals(form.getTableId(), tableId)) {
            throw new RuntimeException("表单不存在");
        }

        return recordMapper.selectByFormId(tableId, formId);
    }

    private void validateTableOwner(Long tableId, Long userId) {
        SmartTable table = tableMapper.selectById(tableId);
        if (table == null || table.getDeleted() != null && table.getDeleted() == 1) {
            throw new RuntimeException("表格不存在");
        }
        if (!Objects.equals(table.getCreatedBy(), userId)) {
            throw new RuntimeException("无权限访问该表格");
        }
    }

    private Map<String, Object> normalizeAndValidateSettings(Long sourceTableId, Long userId, Map<String, Object> rawSettings) {
        String routeMode = normalizeRouteMode(readString(rawSettings, "routeMode"));
        String syncStrategy = normalizeSyncStrategy(readString(rawSettings, "syncStrategy"));
        List<Long> targetTableIds = normalizeTargetTableIds(readLongList(rawSettings, "targetTableIds"));

        if (!"multi_table".equals(routeMode)) {
            targetTableIds = new ArrayList<>();
        }

        validateRouteTargets(sourceTableId, userId, targetTableIds);

        Map<String, Object> settings = new HashMap<>();
        settings.put("routeMode", routeMode);
        settings.put("targetTableIds", targetTableIds);
        settings.put("syncStrategy", syncStrategy);
        return settings;
    }

    private String normalizeRouteMode(String routeMode) {
        return "multi_table".equals(routeMode) ? "multi_table" : "current_only";
    }

    private String normalizeSyncStrategy(String syncStrategy) {
        return "upsert_title".equals(syncStrategy) ? "upsert_title" : "append";
    }

    private void validateRouteTargets(Long sourceTableId, Long userId, List<Long> targetTableIds) {
        if (targetTableIds == null || targetTableIds.isEmpty()) return;

        for (Long targetTableId : targetTableIds) {
            if (targetTableId == null || Objects.equals(targetTableId, sourceTableId)) continue;
            SmartTable targetTable = tableMapper.selectById(targetTableId);
            if (targetTable == null || (targetTable.getDeleted() != null && targetTable.getDeleted() == 1)) {
                throw new RuntimeException("目标表不存在: " + targetTableId);
            }
            if (!Objects.equals(targetTable.getCreatedBy(), userId)) {
                throw new RuntimeException("目标表无权限: " + targetTableId);
            }
        }
    }

    private void routeSubmissionToTargetTables(SmartTableForm form, Map<String, Object> sourceData, SmartTableRecord sourceRecord) {
        Map<String, Object> settings = form.getSettings();
        if (!"multi_table".equals(normalizeRouteMode(readString(settings, "routeMode")))) return;

        List<Long> targetTableIds = normalizeTargetTableIds(readLongList(settings, "targetTableIds"));
        String syncStrategy = normalizeSyncStrategy(readString(settings, "syncStrategy"));

        if (targetTableIds.isEmpty()) return;

        for (Long targetTableId : targetTableIds) {
            if (targetTableId == null || Objects.equals(targetTableId, form.getTableId())) continue;
            syncSubmissionToSingleTable(targetTableId, sourceData, form, sourceRecord, syncStrategy);
        }
    }

    private void syncSubmissionToSingleTable(Long targetTableId,
                                             Map<String, Object> sourceData,
                                             SmartTableForm form,
                                             SmartTableRecord sourceRecord,
                                             String syncStrategy) {
        List<SmartTableField> targetFields = fieldMapper.selectByTableId(targetTableId);
        if (targetFields == null || targetFields.isEmpty()) return;

        Set<String> targetFieldKeys = targetFields.stream()
                .map(SmartTableField::getFieldKey)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, Object> mappedData = new HashMap<>();
        for (Map.Entry<String, Object> entry : sourceData.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.startsWith("_")) continue;
            if (!targetFieldKeys.contains(key)) continue;
            mappedData.put(key, entry.getValue());
        }

        if (mappedData.isEmpty()) return;

        mappedData.put("_source", "form_sync");
        mappedData.put("_formId", form.getId());
        mappedData.put("_sourceTableId", form.getTableId());
        mappedData.put("_sourceRecordId", sourceRecord.getId());

        if ("upsert_title".equals(syncStrategy)) {
            String sourceTitle = asTrimmedString(mappedData.get("field_title"));
            if (sourceTitle != null) {
                SmartTableRecord matchedRecord = findRecordByTitle(targetTableId, sourceTitle);
                if (matchedRecord != null) {
                    Map<String, Object> mergedData = matchedRecord.getData() == null
                            ? new HashMap<>()
                            : new HashMap<>(matchedRecord.getData());
                    mergedData.putAll(mappedData);
                    matchedRecord.setData(mergedData);
                    recordMapper.updateById(matchedRecord);
                    return;
                }
            }
        }

        SmartTableRecord syncedRecord = new SmartTableRecord();
        syncedRecord.setTableId(targetTableId);
        syncedRecord.setData(mappedData);
        recordMapper.insert(syncedRecord);
    }

    private SmartTableRecord findRecordByTitle(Long tableId, String title) {
        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);
        if (records == null || records.isEmpty()) return null;
        for (SmartTableRecord record : records) {
            String recordTitle = asTrimmedString(record.getData() == null ? null : record.getData().get("field_title"));
            if (recordTitle != null && Objects.equals(recordTitle, title)) {
                return record;
            }
        }
        return null;
    }

    private List<Long> normalizeTargetTableIds(List<Long> targetTableIds) {
        if (targetTableIds == null || targetTableIds.isEmpty()) return new ArrayList<>();
        return targetTableIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @SuppressWarnings("unchecked")
    private List<Long> readLongList(Map<String, Object> settings, String key) {
        if (settings == null || key == null) return new ArrayList<>();
        Object rawValue = settings.get(key);
        if (!(rawValue instanceof List<?> rawList)) return new ArrayList<>();

        List<Long> result = new ArrayList<>();
        for (Object item : rawList) {
            Long parsed = asLong(item);
            if (parsed != null) result.add(parsed);
        }
        return result;
    }

    private String readString(Map<String, Object> settings, String key) {
        if (settings == null || key == null) return null;
        Object rawValue = settings.get(key);
        return rawValue == null ? null : String.valueOf(rawValue).trim();
    }

    private Long asLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            String raw = String.valueOf(value).trim();
            if (raw.isEmpty()) return null;
            return Long.parseLong(raw);
        } catch (Exception ignored) {
            return null;
        }
    }

    private String asTrimmedString(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
