package com.projectpilot.service;

import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.mapper.SmartTableFieldMapper;
import com.projectpilot.mapper.SmartTableRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class FormulaService {

    private final FormulaEngine formulaEngine;
    private final SmartTableFieldMapper fieldMapper;
    private final SmartTableRecordMapper recordMapper;

    /**
     * Recalculate all formula fields for a single record
     */
    public void recalculateRecord(Long tableId, SmartTableRecord record) {
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        List<SmartTableField> formulaFields = getFormulaFieldsInOrder(fields);
        if (formulaFields.isEmpty()) return;

        Map<String, Object> data = record.getData();
        if (data == null) {
            data = new HashMap<>();
            record.setData(data);
        }

        for (SmartTableField ff : formulaFields) {
            String formula = getFormulaExpression(ff);
            if (formula != null) {
                try {
                    Object result = formulaEngine.evaluate(formula, data);
                    data.put(ff.getFieldKey(), result);
                } catch (Exception e) {
                    data.put(ff.getFieldKey(), "#ERROR: " + e.getMessage());
                }
            }
        }
    }

    /**
     * Batch recalculate all records for a table (e.g., when a formula field is added/changed)
     */
    public void recalculateAllRecords(Long tableId) {
        List<SmartTableRecord> records = recordMapper.selectByTableId(tableId);
        for (SmartTableRecord record : records) {
            recalculateRecord(tableId, record);
            recordMapper.updateById(record);
        }
    }

    /**
     * Validate a formula: check syntax and circular dependencies
     */
    public String validateFormula(String formula, Long tableId, String currentFieldKey) {
        if (formula == null || formula.trim().isEmpty()) {
            return "公式不能为空";
        }

        // Check for field references
        List<String> refs = formulaEngine.extractFieldReferences(formula);

        // Check self-reference
        if (currentFieldKey != null && refs.contains(currentFieldKey)) {
            return "公式不能引用自身";
        }

        // Get all fields to check references exist and detect circular dependencies
        List<SmartTableField> fields = fieldMapper.selectByTableId(tableId);
        Set<String> validKeys = new HashSet<>();
        for (SmartTableField f : fields) {
            validKeys.add(f.getFieldKey());
        }

        for (String ref : refs) {
            if (!validKeys.contains(ref)) {
                return "引用了不存在的字段: " + ref;
            }
        }

        // Check for circular dependencies
        if (currentFieldKey != null && hasCircularDependency(fields, currentFieldKey, refs)) {
            return "检测到循环依赖";
        }

        // Try to parse/evaluate with empty values to check syntax
        try {
            Map<String, Object> emptyValues = new HashMap<>();
            for (String ref : refs) emptyValues.put(ref, 0);
            formulaEngine.evaluate(formula, emptyValues);
        } catch (Exception e) {
            return "公式语法错误: " + e.getMessage();
        }

        return null; // valid
    }

    /**
     * Get formula fields sorted by dependency order (topological sort)
     */
    private List<SmartTableField> getFormulaFieldsInOrder(List<SmartTableField> allFields) {
        List<SmartTableField> formulaFields = new ArrayList<>();
        Map<String, SmartTableField> fieldMap = new HashMap<>();
        Map<String, List<String>> deps = new HashMap<>();

        for (SmartTableField f : allFields) {
            fieldMap.put(f.getFieldKey(), f);
            if ("formula".equals(f.getFieldType())) {
                formulaFields.add(f);
                String formula = getFormulaExpression(f);
                List<String> refs = formulaEngine.extractFieldReferences(formula);
                deps.put(f.getFieldKey(), refs);
            }
        }

        if (formulaFields.size() <= 1) return formulaFields;

        // Topological sort
        List<SmartTableField> sorted = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();

        for (SmartTableField ff : formulaFields) {
            topoSort(ff.getFieldKey(), deps, fieldMap, visited, visiting, sorted);
        }

        return sorted;
    }

    private void topoSort(String key, Map<String, List<String>> deps, Map<String, SmartTableField> fieldMap,
                           Set<String> visited, Set<String> visiting, List<SmartTableField> sorted) {
        if (visited.contains(key)) return;
        if (visiting.contains(key)) return; // circular, skip
        visiting.add(key);

        List<String> references = deps.getOrDefault(key, Collections.emptyList());
        for (String ref : references) {
            if (deps.containsKey(ref)) { // only recurse into formula fields
                topoSort(ref, deps, fieldMap, visited, visiting, sorted);
            }
        }

        visiting.remove(key);
        visited.add(key);
        SmartTableField field = fieldMap.get(key);
        if (field != null && "formula".equals(field.getFieldType())) {
            sorted.add(field);
        }
    }

    private boolean hasCircularDependency(List<SmartTableField> allFields, String currentKey, List<String> newRefs) {
        Map<String, List<String>> deps = new HashMap<>();
        for (SmartTableField f : allFields) {
            if ("formula".equals(f.getFieldType()) && !f.getFieldKey().equals(currentKey)) {
                String formula = getFormulaExpression(f);
                deps.put(f.getFieldKey(), formulaEngine.extractFieldReferences(formula));
            }
        }
        deps.put(currentKey, newRefs);

        // DFS to detect cycle
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();
        for (String key : deps.keySet()) {
            if (hasCycle(key, deps, visited, visiting)) return true;
        }
        return false;
    }

    private boolean hasCycle(String key, Map<String, List<String>> deps, Set<String> visited, Set<String> visiting) {
        if (visiting.contains(key)) return true;
        if (visited.contains(key)) return false;
        if (!deps.containsKey(key)) return false;

        visiting.add(key);
        for (String ref : deps.get(key)) {
            if (hasCycle(ref, deps, visited, visiting)) return true;
        }
        visiting.remove(key);
        visited.add(key);
        return false;
    }

    private String getFormulaExpression(SmartTableField field) {
        if (field.getOptions() == null) return null;
        Object formula = field.getOptions().get("formula");
        return formula != null ? formula.toString() : null;
    }
}
