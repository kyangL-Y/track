package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.Activity;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Lead;
import com.projectpilot.entity.Product;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Quote;
import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableDataSyncConfig;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.mapper.ActivityMapper;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.LeadMapper;
import com.projectpilot.mapper.ProductMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.mapper.QuoteMapper;
import com.projectpilot.mapper.SmartTableDataSyncConfigMapper;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import com.projectpilot.service.SmartTableDataSyncService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartTableDataSyncServiceImpl implements SmartTableDataSyncService {

    private static final String SOURCE_ACTIVITIES = "activities";
    private static final String SOURCE_PROJECTS = "projects";
    private static final String SOURCE_LEADS = "leads";
    private static final String SOURCE_CLIENTS = "clients";
    private static final String SOURCE_PRODUCTS = "products";
    private static final String SOURCE_QUOTES = "quotes";

    private static final Set<String> ALLOWED_SOURCES = Set.of(
            SOURCE_ACTIVITIES, SOURCE_PROJECTS, SOURCE_LEADS,
            SOURCE_CLIENTS, SOURCE_PRODUCTS, SOURCE_QUOTES
    );

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final SmartTableDataSyncConfigMapper configMapper;
    private final SmartTableMapper tableMapper;
    private final SmartTableFieldMapper fieldMapper;
    private final SmartTableRecordMapper recordMapper;

    private final ActivityMapper activityMapper;
    private final ProjectMapper projectMapper;
    private final LeadMapper leadMapper;
    private final ClientMapper clientMapper;
    private final ProductMapper productMapper;
    private final QuoteMapper quoteMapper;

    @Override
    public Map<String, Object> getConfig(Long tableId) {
        SmartTableDataSyncConfig config = configMapper.selectByTableId(tableId);
        List<String> enabledSources = normalizeSources(config == null ? null : config.getEnabledSources());
        boolean autoUpdate = config != null && Objects.equals(config.getAutoUpdate(), 1);
        return buildConfigResponse(tableId, enabledSources, autoUpdate);
    }

    @Override
    @Transactional
    public Map<String, Object> updateConfig(Long tableId, Map<String, Object> payload) {
        SmartTableDataSyncConfig config = configMapper.selectByTableId(tableId);
        if (config == null) {
            config = new SmartTableDataSyncConfig();
            config.setTableId(tableId);
        }

        List<String> enabledSources = extractEnabledSources(payload, config.getEnabledSources());
        boolean autoUpdate = extractAutoUpdate(payload, config.getAutoUpdate());

        config.setEnabledSources(enabledSources);
        config.setAutoUpdate(autoUpdate ? 1 : 0);

        if (config.getId() == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }

        return buildConfigResponse(tableId, enabledSources, autoUpdate);
    }

    @Override
    @Transactional
    public Map<String, Object> runFullSync(Long tableId) {
        SmartTable table = tableMapper.selectById(tableId);
        if (table == null) {
            throw new RuntimeException("表格不存在");
        }

        SmartTableDataSyncConfig config = configMapper.selectByTableId(tableId);
        List<String> sources = normalizeSources(config == null ? null : config.getEnabledSources());
        if (sources.isEmpty()) {
            return Map.of(
                    "tableId", tableId,
                    "synced", 0,
                    "bySource", Map.of(),
                    "message", "未选择任何汇总来源"
            );
        }

        SyncContext context = buildSyncContext(table);
        Map<String, Integer> bySource = new LinkedHashMap<>();
        int total = 0;

        for (String source : sources) {
            int count = switch (source) {
                case SOURCE_ACTIVITIES -> syncAllActivities(context, table.getCreatedBy());
                case SOURCE_PROJECTS -> syncAllProjects(context, table.getCreatedBy());
                case SOURCE_LEADS -> syncAllLeads(context, table.getCreatedBy());
                case SOURCE_CLIENTS -> syncAllClients(context, table.getCreatedBy());
                case SOURCE_PRODUCTS -> syncAllProducts(context);
                case SOURCE_QUOTES -> syncAllQuotes(context, table.getCreatedBy());
                default -> 0;
            };
            bySource.put(source, count);
            total += count;
        }

        return Map.of(
                "tableId", tableId,
                "synced", total,
                "bySource", bySource,
                "message", "历史数据已同步"
        );
    }

    @Override
    public void syncActivity(Activity activity) {
        syncSingle(SOURCE_ACTIVITIES, activity == null ? null : activity.getId(), buildActivityData(activity));
    }

    @Override
    public void syncProject(Project project) {
        syncSingle(SOURCE_PROJECTS, project == null ? null : project.getId(), buildProjectData(project));
    }

    @Override
    public void syncLead(Lead lead) {
        syncSingle(SOURCE_LEADS, lead == null ? null : lead.getId(), buildLeadData(lead));
    }

    @Override
    public void syncClient(Client client) {
        syncSingle(SOURCE_CLIENTS, client == null ? null : client.getId(), buildClientData(client));
    }

    @Override
    public void syncProduct(Product product) {
        syncSingle(SOURCE_PRODUCTS, product == null ? null : product.getId(), buildProductData(product));
    }

    @Override
    public void syncQuote(Quote quote) {
        syncSingle(SOURCE_QUOTES, quote == null ? null : quote.getId(), buildQuoteData(quote));
    }

    @Override
    @Transactional
    public void removeSourceRecord(String sourceType, Long sourceId) {
        String normalizedSource = normalizeSource(sourceType);
        if (!StringUtils.hasText(normalizedSource) || sourceId == null) {
            return;
        }

        List<SmartTableDataSyncConfig> configs = configMapper.selectList(new LambdaQueryWrapper<>());
        String sourceKey = buildSourceKey(normalizedSource, sourceId);
        for (SmartTableDataSyncConfig config : configs) {
            List<String> enabledSources = normalizeSources(config.getEnabledSources());
            if (!enabledSources.contains(normalizedSource)) {
                continue;
            }
            SmartTable table = tableMapper.selectById(config.getTableId());
            if (table == null) {
                continue;
            }
            SyncContext context = buildSyncContext(table);
            SmartTableRecord existing = context.sourceRecordIndex.get(sourceKey);
            if (existing != null && existing.getId() != null) {
                recordMapper.deleteById(existing.getId());
            }
        }
    }

    private void syncSingle(String sourceType, Long sourceId, Map<String, Object> sourceData) {
        String normalizedSource = normalizeSource(sourceType);
        if (!StringUtils.hasText(normalizedSource) || sourceId == null || sourceData.isEmpty()) {
            return;
        }

        List<SmartTableDataSyncConfig> configs = configMapper.selectList(
                new LambdaQueryWrapper<SmartTableDataSyncConfig>()
                        .eq(SmartTableDataSyncConfig::getAutoUpdate, 1)
        );

        for (SmartTableDataSyncConfig config : configs) {
            List<String> enabledSources = normalizeSources(config.getEnabledSources());
            if (!enabledSources.contains(normalizedSource)) {
                continue;
            }

            SmartTable table = tableMapper.selectById(config.getTableId());
            if (table == null) {
                continue;
            }

            try {
                SyncContext context = buildSyncContext(table);
                upsertSourceRecord(context, normalizedSource, sourceId, sourceData);
            } catch (Exception ex) {
                log.warn("自动汇总失败: tableId={}, source={}, sourceId={}, error={}",
                        config.getTableId(), normalizedSource, sourceId, ex.getMessage());
            }
        }
    }

    private int syncAllActivities(SyncContext context, Long ownerUserId) {
        LambdaQueryWrapper<Activity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Activity::getUserId, ownerUserId).orderByDesc(Activity::getUpdatedAt);
        List<Activity> activities = activityMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Activity activity : activities) {
            if (activity == null || activity.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_ACTIVITIES, activity.getId(), buildActivityData(activity));
            seenKeys.add(buildSourceKey(SOURCE_ACTIVITIES, activity.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_ACTIVITIES, seenKeys);
        return count;
    }

    private int syncAllProjects(SyncContext context, Long ownerUserId) {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getCreatorUserId, ownerUserId).orderByDesc(Project::getUpdatedAt);
        List<Project> projects = projectMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Project project : projects) {
            if (project == null || project.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_PROJECTS, project.getId(), buildProjectData(project));
            seenKeys.add(buildSourceKey(SOURCE_PROJECTS, project.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_PROJECTS, seenKeys);
        return count;
    }

    private int syncAllLeads(SyncContext context, Long ownerUserId) {
        LambdaQueryWrapper<Lead> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Lead::getUserId, ownerUserId).orderByDesc(Lead::getUpdatedAt);
        List<Lead> leads = leadMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Lead lead : leads) {
            if (lead == null || lead.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_LEADS, lead.getId(), buildLeadData(lead));
            seenKeys.add(buildSourceKey(SOURCE_LEADS, lead.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_LEADS, seenKeys);
        return count;
    }

    private int syncAllClients(SyncContext context, Long ownerUserId) {
        LambdaQueryWrapper<Client> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(Client::getUserId, ownerUserId).or().eq(Client::getCreatorId, ownerUserId))
                .orderByDesc(Client::getUpdatedAt);
        List<Client> clients = clientMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Client client : clients) {
            if (client == null || client.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_CLIENTS, client.getId(), buildClientData(client));
            seenKeys.add(buildSourceKey(SOURCE_CLIENTS, client.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_CLIENTS, seenKeys);
        return count;
    }

    private int syncAllProducts(SyncContext context) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(Product::getUpdatedAt);
        List<Product> products = productMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Product product : products) {
            if (product == null || product.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_PRODUCTS, product.getId(), buildProductData(product));
            seenKeys.add(buildSourceKey(SOURCE_PRODUCTS, product.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_PRODUCTS, seenKeys);
        return count;
    }

    private int syncAllQuotes(SyncContext context, Long ownerUserId) {
        LambdaQueryWrapper<Quote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Quote::getUserId, ownerUserId).orderByDesc(Quote::getUpdatedAt);
        List<Quote> quotes = quoteMapper.selectList(wrapper);
        Set<String> seenKeys = new LinkedHashSet<>();
        int count = 0;

        for (Quote quote : quotes) {
            if (quote == null || quote.getId() == null) {
                continue;
            }
            upsertSourceRecord(context, SOURCE_QUOTES, quote.getId(), buildQuoteData(quote));
            seenKeys.add(buildSourceKey(SOURCE_QUOTES, quote.getId()));
            count++;
        }
        cleanupStaleRecords(context, SOURCE_QUOTES, seenKeys);
        return count;
    }

    private void cleanupStaleRecords(SyncContext context, String sourceType, Set<String> seenKeys) {
        List<String> toDelete = new ArrayList<>();
        for (String key : context.sourceRecordIndex.keySet()) {
            if (key.startsWith(sourceType + ":") && !seenKeys.contains(key)) {
                toDelete.add(key);
            }
        }

        for (String key : toDelete) {
            SmartTableRecord stale = context.sourceRecordIndex.remove(key);
            if (stale != null && stale.getId() != null) {
                recordMapper.deleteById(stale.getId());
            }
        }
    }

    private void upsertSourceRecord(SyncContext context, String sourceType, Long sourceId, Map<String, Object> sourceData) {
        if (context == null || sourceId == null || sourceData == null || sourceData.isEmpty()) {
            return;
        }

        String sourceKey = buildSourceKey(sourceType, sourceId);
        SmartTableRecord existing = context.sourceRecordIndex.get(sourceKey);
        Map<String, Object> nextData = buildTableData(context.fields, sourceType, sourceId, sourceData);

        if (existing != null) {
            Map<String, Object> merged = new HashMap<>();
            if (existing.getData() != null) {
                merged.putAll(existing.getData());
            }
            merged.putAll(nextData);
            existing.setData(merged);
            recordMapper.updateById(existing);
            return;
        }

        SmartTableRecord record = new SmartTableRecord();
        record.setTableId(context.tableId);
        record.setCreatedBy(context.createdBy);
        record.setData(nextData);
        recordMapper.insert(record);
        context.sourceRecordIndex.put(sourceKey, record);
    }

    private SyncContext buildSyncContext(SmartTable table) {
        List<SmartTableField> fields = fieldMapper.selectByTableId(table.getId());
        List<SmartTableRecord> records = recordMapper.selectByTableId(table.getId());
        Map<String, SmartTableRecord> sourceRecordIndex = new HashMap<>();

        for (SmartTableRecord record : records) {
            if (record == null || record.getData() == null) {
                continue;
            }
            String sourceType = asString(record.getData().get("_sourceType"));
            String sourceId = asString(record.getData().get("_sourceId"));
            if (StringUtils.hasText(sourceType) && StringUtils.hasText(sourceId)) {
                sourceRecordIndex.put(buildSourceKey(sourceType, sourceId), record);
            }
        }

        Long createdBy = table.getCreatedBy();
        return new SyncContext(table.getId(), createdBy, fields, sourceRecordIndex);
    }

    private Map<String, Object> buildTableData(List<SmartTableField> fields, String sourceType, Long sourceId, Map<String, Object> sourceData) {
        Map<String, Object> data = new HashMap<>(sourceData);
        data.put("_sourceType", sourceType);
        data.put("_sourceId", String.valueOf(sourceId));
        data.put("_sourceKey", buildSourceKey(sourceType, sourceId));
        data.put("_syncedAt", formatDateTime(LocalDateTime.now()));
        applyFieldAliases(fields, data);
        return data;
    }

    private void applyFieldAliases(List<SmartTableField> fields, Map<String, Object> data) {
        if (fields == null || fields.isEmpty()) {
            return;
        }

        String title = asString(data.get("field_title"));
        String status = asString(data.get("field_status"));
        String type = asString(data.get("field_type"));
        Object amount = data.get("field_amount");
        String date = asString(data.get("field_date"));
        String description = asString(data.get("field_description"));

        for (SmartTableField field : fields) {
            if (field == null || !StringUtils.hasText(field.getFieldKey())) {
                continue;
            }
            String fieldKey = field.getFieldKey();
            if (data.containsKey(fieldKey)) {
                continue;
            }

            String fieldName = field.getName() == null ? "" : field.getName().toLowerCase(Locale.ROOT);
            if (matchesAny(fieldName, "标题", "名称", "name")) {
                putIfHasText(data, fieldKey, title);
                continue;
            }
            if (matchesAny(fieldName, "状态", "进度", "status")) {
                putIfHasText(data, fieldKey, status);
                continue;
            }
            if (matchesAny(fieldName, "类型", "来源", "分类", "type")) {
                putIfHasText(data, fieldKey, type);
                continue;
            }
            if (matchesAny(fieldName, "金额", "预算", "总价", "价格", "报价", "value", "amount", "price")) {
                putIfNotNull(data, fieldKey, amount);
                continue;
            }
            if (matchesAny(fieldName, "日期", "时间", "截止", "date", "time")) {
                putIfHasText(data, fieldKey, date);
                continue;
            }
            if (matchesAny(fieldName, "备注", "说明", "描述", "desc", "remark")) {
                putIfHasText(data, fieldKey, description);
            }
        }
    }

    private Map<String, Object> buildActivityData(Activity activity) {
        if (activity == null || activity.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("活动", activity.getTitle(), resolveActivityStatus(activity));
        data.put("field_date", formatDateTime(firstNonNull(activity.getScheduleFrom(), activity.getScheduleTo())));
        data.put("field_description", firstNonBlank(activity.getComment(), activity.getLocation()));
        data.put("field_owner", activity.getUserId());
        data.put("source_updated_at", formatDateTime(activity.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> buildProjectData(Project project) {
        if (project == null || project.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("项目", project.getName(), resolveProjectStatus(project.getStatus()));
        data.put("field_amount", project.getBudget());
        data.put("field_date", formatDate(project.getEndDate()));
        data.put("field_description", project.getDescription());
        data.put("field_status_text", project.getStatus());
        data.put("field_owner", project.getCreatorUserId());
        data.put("source_updated_at", formatDateTime(project.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> buildLeadData(Lead lead) {
        if (lead == null || lead.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("线索", lead.getTitle(), resolveLeadStatus(lead.getStatus()));
        data.put("field_amount", lead.getLeadValue());
        data.put("field_date", formatDate(lead.getExpectedCloseDate()));
        data.put("field_description", firstNonBlank(lead.getDescription(), lead.getLostReason()));
        data.put("field_owner", lead.getUserId());
        data.put("source_updated_at", formatDateTime(lead.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> buildClientData(Client client) {
        if (client == null || client.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("客户", client.getName(), resolveClientStatus(client.getHealthScore()));
        data.put("field_description", firstNonBlank(client.getOrganization(), client.getIndustry(), client.getRemark()));
        data.put("field_status_text", "战略等级 " + nullToDash(client.getStrategicLevel()));
        data.put("field_owner", firstNonNull(client.getUserId(), client.getCreatorId()));
        data.put("source_updated_at", formatDateTime(client.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> buildProductData(Product product) {
        if (product == null || product.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("产品", product.getName(), resolveProductStatus(product.getQuantity()));
        data.put("field_amount", product.getPrice());
        data.put("field_description", firstNonBlank(product.getSku(), product.getDescription()));
        data.put("field_stock", product.getQuantity());
        data.put("source_updated_at", formatDateTime(product.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> buildQuoteData(Quote quote) {
        if (quote == null || quote.getId() == null) {
            return Map.of();
        }
        Map<String, Object> data = baseData("报价", quote.getSubject(), resolveQuoteStatus(quote.getExpiredAt()));
        data.put("field_amount", firstNonNull(quote.getGrandTotal(), quote.getSubTotal(), BigDecimal.ZERO));
        data.put("field_date", formatDateTime(quote.getExpiredAt()));
        data.put("field_description", quote.getDescription());
        data.put("field_owner", quote.getUserId());
        data.put("source_updated_at", formatDateTime(quote.getUpdatedAt()));
        return data;
    }

    private Map<String, Object> baseData(String typeLabel, String title, String status) {
        Map<String, Object> data = new HashMap<>();
        data.put("field_title", StringUtils.hasText(title) ? title : typeLabel);
        data.put("field_type", typeLabel);
        data.put("field_status", status);
        return data;
    }

    private Map<String, Object> buildConfigResponse(Long tableId, List<String> enabledSources, boolean autoUpdate) {
        List<Map<String, String>> sourceOptions = List.of(
                sourceOption(SOURCE_ACTIVITIES, "活动"),
                sourceOption(SOURCE_PROJECTS, "项目"),
                sourceOption(SOURCE_LEADS, "线索"),
                sourceOption(SOURCE_CLIENTS, "客户"),
                sourceOption(SOURCE_PRODUCTS, "产品"),
                sourceOption(SOURCE_QUOTES, "报价")
        );
        return Map.of(
                "tableId", tableId,
                "enabledSources", enabledSources,
                "autoUpdate", autoUpdate,
                "sourceOptions", sourceOptions
        );
    }

    private Map<String, String> sourceOption(String key, String label) {
        return Map.of("key", key, "label", label);
    }

    private List<String> extractEnabledSources(Map<String, Object> payload, List<String> currentSources) {
        if (payload == null || !payload.containsKey("enabledSources")) {
            return normalizeSources(currentSources);
        }
        return normalizeSources(payload.get("enabledSources"));
    }

    private boolean extractAutoUpdate(Map<String, Object> payload, Integer currentValue) {
        if (payload == null || !payload.containsKey("autoUpdate")) {
            return Objects.equals(currentValue, 1);
        }
        Object raw = payload.get("autoUpdate");
        if (raw instanceof Boolean bool) {
            return bool;
        }
        if (raw instanceof Number number) {
            return number.intValue() == 1;
        }
        if (raw instanceof String text) {
            String normalized = text.trim().toLowerCase(Locale.ROOT);
            return "1".equals(normalized) || "true".equals(normalized) || "yes".equals(normalized);
        }
        return false;
    }

    private List<String> normalizeSources(Object rawSources) {
        if (rawSources == null) {
            return List.of();
        }
        Collection<?> collection;
        if (rawSources instanceof Collection<?> c) {
            collection = c;
        } else {
            collection = List.of(rawSources);
        }

        LinkedHashSet<String> result = new LinkedHashSet<>();
        for (Object item : collection) {
            String normalized = normalizeSource(item == null ? null : item.toString());
            if (StringUtils.hasText(normalized)) {
                result.add(normalized);
            }
        }
        return new ArrayList<>(result);
    }

    private String normalizeSource(String raw) {
        if (!StringUtils.hasText(raw)) {
            return null;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        return ALLOWED_SOURCES.contains(normalized) ? normalized : null;
    }

    private String buildSourceKey(String sourceType, Object sourceId) {
        return sourceType + ":" + sourceId;
    }

    private String resolveActivityStatus(Activity activity) {
        return Boolean.TRUE.equals(activity.getIsDone()) ? "done" : "todo";
    }

    private String resolveProjectStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return "todo";
        }
        return switch (status.trim()) {
            case "已完成" -> "done";
            case "进行中" -> "in_progress";
            default -> "todo";
        };
    }

    private String resolveLeadStatus(Integer status) {
        if (status == null) {
            return "in_progress";
        }
        return switch (status) {
            case 1 -> "done";
            case 0 -> "in_progress";
            default -> "todo";
        };
    }

    private String resolveClientStatus(Integer healthScore) {
        if (healthScore == null) {
            return "in_progress";
        }
        if (healthScore >= 80) return "done";
        if (healthScore >= 60) return "in_progress";
        return "todo";
    }

    private String resolveProductStatus(Integer quantity) {
        if (quantity == null) {
            return "todo";
        }
        return quantity > 0 ? "in_progress" : "todo";
    }

    private String resolveQuoteStatus(LocalDateTime expiredAt) {
        if (expiredAt == null) {
            return "in_progress";
        }
        return expiredAt.isBefore(LocalDateTime.now()) ? "todo" : "in_progress";
    }

    private boolean matchesAny(String text, String... tokens) {
        if (!StringUtils.hasText(text)) {
            return false;
        }
        for (String token : tokens) {
            if (StringUtils.hasText(token) && text.contains(token.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private void putIfHasText(Map<String, Object> data, String key, String value) {
        if (StringUtils.hasText(value)) {
            data.put(key, value);
        }
    }

    private void putIfNotNull(Map<String, Object> data, String key, Object value) {
        if (value != null) {
            data.put(key, value);
        }
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String formatDate(LocalDate value) {
        return value == null ? null : DATE_FORMATTER.format(value);
    }

    private String formatDateTime(LocalDateTime value) {
        return value == null ? null : DATETIME_FORMATTER.format(value);
    }

    @SafeVarargs
    private final <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private String nullToDash(String value) {
        return StringUtils.hasText(value) ? value : "-";
    }

    private record SyncContext(
            Long tableId,
            Long createdBy,
            List<SmartTableField> fields,
            Map<String, SmartTableRecord> sourceRecordIndex
    ) {
    }
}
