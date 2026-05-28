package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.entity.SmartTableView;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import com.projectpilot.mapper.SmartTableViewMapper;
import com.projectpilot.service.SmartTableViewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartTableViewServiceImpl extends ServiceImpl<SmartTableViewMapper, SmartTableView> implements SmartTableViewService {

    private final SmartTableViewMapper viewMapper;
    private final SmartTableRecordMapper recordMapper;
    private final SmartTableFieldMapper fieldMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public SmartTableView createView(Long tableId, String name, String type, Map<String, Object> config, Long createdBy) {
        SmartTableView view = new SmartTableView();
        view.setTableId(tableId);
        view.setName(name);
        view.setViewType(type);
        view.setConfig(config);

        viewMapper.insert(view);
        return view;
    }

    @Override
    public boolean updateView(Long viewId, Map<String, Object> updates) {
        LambdaUpdateWrapper<SmartTableView> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(SmartTableView::getId, viewId);

        if (updates.containsKey("name")) {
            wrapper.set(SmartTableView::getName, (String) updates.get("name"));
        }
        if (updates.containsKey("type")) {
            wrapper.set(SmartTableView::getViewType, (String) updates.get("type"));
        }
        if (updates.containsKey("config")) {
            wrapper.set(SmartTableView::getConfig, updates.get("config"));
        }

        return viewMapper.update(null, wrapper) > 0;
    }

    @Override
    public boolean deleteView(Long viewId) {
        return viewMapper.deleteById(viewId) > 0;
    }

    @Override
    public List<SmartTableView> getTableViews(Long tableId) {
        LambdaQueryWrapper<SmartTableView> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableView::getTableId, tableId)
               .orderByAsc(SmartTableView::getCreatedAt);

        return viewMapper.selectList(wrapper);
    }

    @Override
    public Map<String, Object> getViewData(Long viewId, Map<String, Object> params) {
        SmartTableView view = viewMapper.selectById(viewId);
        if (view == null) return new HashMap<>();

        Map<String, Object> result = new HashMap<>();
        result.put("view", view);

        // 根据视图类型处理数据
        switch (view.getViewType()) {
            case "kanban":
                result.put("data", getKanbanData(view, params));
                break;
            case "calendar":
                result.put("data", getCalendarData(view, params));
                break;
            case "gallery":
                result.put("data", getGalleryData(view, params));
                break;
            case "timeline":
                result.put("data", getTimelineData(view, params));
                break;
            case "gantt":
                result.put("data", getGanttData(view, params));
                break;
            case "chart":
                result.put("data", getChartData(view, params));
                break;
            default:
                result.put("data", getTableData(view, params));
        }

        return result;
    }

    @Override
    public SmartTableView duplicateView(Long viewId, String newName) {
        SmartTableView sourceView = viewMapper.selectById(viewId);
        if (sourceView == null) return null;

        SmartTableView newView = new SmartTableView();
        newView.setTableId(sourceView.getTableId());
        newView.setName(newName);
        newView.setViewType(sourceView.getViewType());
        newView.setConfig(sourceView.getConfig());

        viewMapper.insert(newView);
        return newView;
    }

    @Override
    public List<Map<String, Object>> applyFilters(Long viewId, String filters) {
        SmartTableView view = viewMapper.selectById(viewId);
        if (view == null) return new ArrayList<>();

        List<Map<String, Object>> records = fetchRecords(view.getTableId());

        // 解析 filters JSON 字符串
        if (filters != null && !filters.isBlank()) {
            try {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> filterList = objectMapper.readValue(filters, List.class);
                if (!filterList.isEmpty()) {
                    records = applyFilterList(records, filterList);
                }
            } catch (Exception e) {
                log.warn("过滤条件解析失败: {}", e.getMessage());
            }
        }

        return records;
    }

    @Override
    public SmartTableView convertViewType(Long viewId, String newType, Map<String, Object> newConfig) {
        SmartTableView view = viewMapper.selectById(viewId);
        if (view == null) return null;

        view.setViewType(newType);
        if (newConfig != null) {
            view.setConfig(newConfig);
        }

        viewMapper.updateById(view);
        return view;
    }

    // ==================== 基础数据查询 ====================

    /**
     * 获取表的所有记录，转为 Map 列表（包含 id、createdBy、createdAt 元数据）
     */
    private List<Map<String, Object>> fetchRecords(Long tableId) {
        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (SmartTableRecord record : records) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("_id", record.getId());
            row.put("_createdBy", record.getCreatedBy());
            row.put("_createdAt", record.getCreatedAt());
            row.put("_updatedAt", record.getUpdatedAt());
            if (record.getData() != null) {
                row.putAll(record.getData());
            }
            result.add(row);
        }
        return result;
    }

    /**
     * 构建 fieldKey -> SmartTableField 的映射
     */
    private Map<String, SmartTableField> getFieldMap(Long tableId) {
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        Map<String, SmartTableField> map = new LinkedHashMap<>();
        for (SmartTableField f : fields) {
            map.put(f.getFieldKey(), f);
        }
        return map;
    }

    // ==================== 过滤 / 排序 / 隐藏字段 ====================

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> applyViewConfig(List<Map<String, Object>> records, Map<String, Object> config) {
        if (config == null) return records;

        // 1. 过滤
        List<Map<String, Object>> filters = (List<Map<String, Object>>) config.get("filters");
        if (filters != null && !filters.isEmpty()) {
            records = applyFilterList(records, filters);
        }

        // 2. 排序
        List<Map<String, Object>> sorts = (List<Map<String, Object>>) config.get("sorts");
        if (sorts != null && !sorts.isEmpty()) {
            records = applySortList(records, sorts);
        }

        // 3. 隐藏字段
        List<String> hiddenFields = (List<String>) config.get("hiddenFields");
        if (hiddenFields != null && !hiddenFields.isEmpty()) {
            records = removeHiddenFields(records, hiddenFields);
        }

        return records;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> applyFilterList(List<Map<String, Object>> records, List<Map<String, Object>> filters) {
        return records.stream().filter(row -> {
            for (Map<String, Object> filter : filters) {
                String field = (String) filter.get("field");
                String operator = (String) filter.get("operator");
                Object expected = filter.get("value");
                Object actual = row.get(field);
                if (!matchesFilter(actual, operator, expected)) return false;
            }
            return true;
        }).collect(Collectors.toList());
    }

    private boolean matchesFilter(Object actual, String operator, Object expected) {
        if (operator == null) return true;
        String actualStr = actual != null ? actual.toString() : "";
        String expectedStr = expected != null ? expected.toString() : "";

        switch (operator) {
            case "eq":
                return Objects.equals(actualStr, expectedStr);
            case "neq":
                return !Objects.equals(actualStr, expectedStr);
            case "contains":
                return actualStr.contains(expectedStr);
            case "not_contains":
                return !actualStr.contains(expectedStr);
            case "empty":
                return actual == null || actualStr.isEmpty();
            case "not_empty":
                return actual != null && !actualStr.isEmpty();
            case "gt":
                return compareNumeric(actualStr, expectedStr) > 0;
            case "gte":
                return compareNumeric(actualStr, expectedStr) >= 0;
            case "lt":
                return compareNumeric(actualStr, expectedStr) < 0;
            case "lte":
                return compareNumeric(actualStr, expectedStr) <= 0;
            default:
                return true;
        }
    }

    private int compareNumeric(String a, String b) {
        try {
            return Double.compare(Double.parseDouble(a), Double.parseDouble(b));
        } catch (NumberFormatException e) {
            return a.compareTo(b);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> applySortList(List<Map<String, Object>> records, List<Map<String, Object>> sorts) {
        List<Map<String, Object>> sorted = new ArrayList<>(records);
        sorted.sort((a, b) -> {
            for (Map<String, Object> sort : sorts) {
                String field = (String) sort.get("field");
                String order = (String) sort.get("order");
                boolean asc = !"desc".equalsIgnoreCase(order);

                Object va = a.get(field);
                Object vb = b.get(field);
                int cmp = compareValues(va, vb);
                if (cmp != 0) return asc ? cmp : -cmp;
            }
            return 0;
        });
        return sorted;
    }

    private int compareValues(Object a, Object b) {
        if (a == null && b == null) return 0;
        if (a == null) return -1;
        if (b == null) return 1;
        try {
            double da = Double.parseDouble(a.toString());
            double db = Double.parseDouble(b.toString());
            return Double.compare(da, db);
        } catch (NumberFormatException e) {
            return a.toString().compareTo(b.toString());
        }
    }

    private List<Map<String, Object>> removeHiddenFields(List<Map<String, Object>> records, List<String> hiddenFields) {
        return records.stream().map(row -> {
            Map<String, Object> filtered = new LinkedHashMap<>(row);
            hiddenFields.forEach(filtered::remove);
            return filtered;
        }).collect(Collectors.toList());
    }

    /**
     * 根据字段类型查找匹配的 fieldKey 列表
     */
    private List<String> findFieldKeysByType(Map<String, SmartTableField> fieldMap, String... types) {
        Set<String> typeSet = new HashSet<>(Arrays.asList(types));
        return fieldMap.entrySet().stream()
                .filter(e -> typeSet.contains(e.getValue().getFieldType()))
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    // ==================== 七大视图数据方法 ====================

    /**
     * 表格视图：查询记录，应用 filters / sorts / hiddenFields
     */
    private List<Map<String, Object>> getTableData(SmartTableView view, Map<String, Object> params) {
        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        return applyViewConfig(records, view.getConfig());
    }

    /**
     * 看板视图：按 groupBy 字段分组，每组内应用 filters/sorts
     * 返回结构：[{group: "分组值", items: [...]}, ...]
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getKanbanData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String groupByField = (String) config.get("groupBy");

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        // 如果没有配置 groupBy，尝试找第一个 select 类型字段
        if (groupByField == null || groupByField.isEmpty()) {
            Map<String, SmartTableField> fieldMap = getFieldMap(view.getTableId());
            List<String> selectFields = findFieldKeysByType(fieldMap, "select");
            groupByField = selectFields.isEmpty() ? null : selectFields.get(0);
        }

        // 按 groupBy 字段分组
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        final String groupField = groupByField;
        for (Map<String, Object> row : records) {
            String groupValue;
            if (groupField != null) {
                Object val = row.get(groupField);
                groupValue = val != null ? val.toString() : "未分组";
            } else {
                groupValue = "全部";
            }
            grouped.computeIfAbsent(groupValue, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        grouped.forEach((group, items) -> {
            Map<String, Object> column = new LinkedHashMap<>();
            column.put("group", group);
            column.put("items", items);
            column.put("count", items.size());
            result.add(column);
        });
        return result;
    }

    /**
     * 日历视图：筛选含日期字段的记录，按日期组织
     * config 可指定 dateField；未指定则自动查找第一个 date/datetime 字段
     * 返回结构：[{date: "2024-01-15", events: [...]}, ...]
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getCalendarData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String dateField = (String) config.get("dateField");

        Map<String, SmartTableField> fieldMap = getFieldMap(view.getTableId());
        if (dateField == null || dateField.isEmpty()) {
            List<String> dateFields = findFieldKeysByType(fieldMap, "date", "datetime");
            dateField = dateFields.isEmpty() ? null : dateFields.get(0);
        }

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        if (dateField == null) return new ArrayList<>();

        // 按日期分组
        Map<String, List<Map<String, Object>>> byDate = new LinkedHashMap<>();
        final String df = dateField;
        for (Map<String, Object> row : records) {
            Object dateVal = row.get(df);
            if (dateVal == null) continue;
            String dateStr = dateVal.toString();
            if (dateStr.contains("T")) dateStr = dateStr.substring(0, dateStr.indexOf("T"));
            if (dateStr.length() > 10) dateStr = dateStr.substring(0, 10);
            byDate.computeIfAbsent(dateStr, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        byDate.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    Map<String, Object> day = new LinkedHashMap<>();
                    day.put("date", entry.getKey());
                    day.put("events", entry.getValue());
                    day.put("count", entry.getValue().size());
                    result.add(day);
                });
        return result;
    }

    /**
     * 画廊视图：筛选含图片/附件字段的记录
     * config 可指定 coverField（封面图字段）和 titleField
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getGalleryData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String coverField = (String) config.get("coverField");
        String titleField = (String) config.get("titleField");

        Map<String, SmartTableField> fieldMap = getFieldMap(view.getTableId());
        if (coverField == null || coverField.isEmpty()) {
            List<String> imageFields = findFieldKeysByType(fieldMap, "image", "attachment");
            coverField = imageFields.isEmpty() ? null : imageFields.get(0);
        }
        if (titleField == null || titleField.isEmpty()) {
            List<String> textFields = findFieldKeysByType(fieldMap, "text");
            titleField = textFields.isEmpty() ? null : textFields.get(0);
        }

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        final String cf = coverField;
        final String tf = titleField;
        return records.stream().map(row -> {
            Map<String, Object> card = new LinkedHashMap<>(row);
            card.put("_cover", cf != null ? row.get(cf) : null);
            card.put("_title", tf != null ? row.get(tf) : null);
            return card;
        }).collect(Collectors.toList());
    }

    /**
     * 时间线视图：按配置的时间字段排序
     * config 可指定 timeField；未指定则自动查找第一个 date/datetime 字段
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getTimelineData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String timeField = (String) config.get("timeField");

        Map<String, SmartTableField> fieldMap = getFieldMap(view.getTableId());
        if (timeField == null || timeField.isEmpty()) {
            List<String> dateFields = findFieldKeysByType(fieldMap, "date", "datetime");
            timeField = dateFields.isEmpty() ? null : dateFields.get(0);
        }

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        if (timeField == null) return records;

        final String tf2 = timeField;
        records.sort((a, b) -> {
            Object va = a.get(tf2);
            Object vb = b.get(tf2);
            if (va == null && vb == null) return 0;
            if (va == null) return -1;
            if (vb == null) return 1;
            return va.toString().compareTo(vb.toString());
        });
        return records;
    }

    /**
     * 甘特图视图：返回含 start_date、end_date、progress 字段的记录
     * config 可指定 startField、endField、progressField
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getGanttData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String startField = (String) config.get("startField");
        String endField = (String) config.get("endField");
        String progressField = (String) config.get("progressField");

        Map<String, SmartTableField> fieldMap = getFieldMap(view.getTableId());

        if (startField == null || startField.isEmpty()) {
            List<String> dateFields = findFieldKeysByType(fieldMap, "date", "datetime");
            startField = dateFields.size() > 0 ? dateFields.get(0) : null;
            endField = (endField == null && dateFields.size() > 1) ? dateFields.get(1) : endField;
        }
        if (progressField == null || progressField.isEmpty()) {
            List<String> progressFields = findFieldKeysByType(fieldMap, "progress", "percent");
            progressField = progressFields.isEmpty() ? null : progressFields.get(0);
        }

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        final String sf = startField;
        final String ef = endField;
        final String pf = progressField;

        return records.stream().map(row -> {
            Map<String, Object> ganttRow = new LinkedHashMap<>(row);
            ganttRow.put("_startDate", sf != null ? row.get(sf) : null);
            ganttRow.put("_endDate", ef != null ? row.get(ef) : null);
            ganttRow.put("_progress", pf != null ? row.get(pf) : 0);
            return ganttRow;
        }).collect(Collectors.toList());
    }

    /**
     * 图表视图：根据 chart config 聚合数据
     * config 需包含 xField（分类轴）、yField（数值轴）、aggregation（sum/count/avg/min/max）
     */
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getChartData(SmartTableView view, Map<String, Object> params) {
        Map<String, Object> config = view.getConfig() != null ? view.getConfig() : Collections.emptyMap();
        String xField = (String) config.get("xField");
        String yField = (String) config.get("yField");
        String aggregation = (String) config.get("aggregation");
        if (aggregation == null) aggregation = "count";

        List<Map<String, Object>> records = fetchRecords(view.getTableId());
        records = applyViewConfig(records, config);

        if (xField == null || xField.isEmpty()) return new ArrayList<>();

        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : records) {
            Object xVal = row.get(xField);
            String key = xVal != null ? xVal.toString() : "N/A";
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        final String agg = aggregation;
        final String yf = yField;
        List<Map<String, Object>> result = new ArrayList<>();
        grouped.forEach((label, items) -> {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("label", label);
            point.put("value", aggregate(items, yf, agg));
            point.put("count", items.size());
            result.add(point);
        });
        return result;
    }

    private double aggregate(List<Map<String, Object>> items, String field, String aggregation) {
        if ("count".equals(aggregation) || field == null) {
            return items.size();
        }

        List<Double> values = items.stream()
                .map(row -> row.get(field))
                .filter(Objects::nonNull)
                .map(v -> {
                    try { return Double.parseDouble(v.toString()); }
                    catch (NumberFormatException e) { return null; }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        if (values.isEmpty()) return 0;

        switch (aggregation) {
            case "sum":
                return values.stream().mapToDouble(Double::doubleValue).sum();
            case "avg":
                return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            case "min":
                return values.stream().mapToDouble(Double::doubleValue).min().orElse(0);
            case "max":
                return values.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            default:
                return values.size();
        }
    }
}