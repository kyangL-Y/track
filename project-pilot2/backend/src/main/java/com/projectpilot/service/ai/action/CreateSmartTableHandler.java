package com.projectpilot.service.ai.action;

import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.service.SmartTableService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class CreateSmartTableHandler implements AiActionHandler {

    private final SmartTableService smartTableService;

    private static final Set<String> VALID_FIELD_TYPES = Set.of(
            "text", "textarea", "number", "select", "multi_select",
            "date", "datetime", "person", "checkbox", "url", "email",
            "phone", "currency", "percent", "rating", "progress");

    @Override
    public String action() { return "create_smart_table"; }

    @Transactional
    @SuppressWarnings("unchecked")
    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        String name = (String) args.get("name");
        if (name == null || name.isBlank()) {
            return AiExecutionResult.needInput("请提供表格名称");
        }

        // 1. Create the table (with default fields)
        SmartTable table = new SmartTable();
        table.setName(name);
        Object descObj = args.get("description");
        if (descObj instanceof String) table.setDescription((String) descObj);
        SmartTable created = smartTableService.createTable(table, ctx.getUserId());
        Long tableId = created.getId();

        // 2. Add custom fields if provided by LLM
        Object fieldsObj = args.get("fields");
        if (fieldsObj instanceof List) {
            for (Object item : (List<?>) fieldsObj) {
                if (!(item instanceof Map)) continue;
                Map<String, Object> fd = (Map<String, Object>) item;

                Object fnObj = fd.get("name");
                if (!(fnObj instanceof String) || ((String) fnObj).isBlank()) continue;
                String fieldName = (String) fnObj;

                Object ftObj = fd.get("type");
                String fieldType = (ftObj instanceof String && VALID_FIELD_TYPES.contains(ftObj))
                        ? (String) ftObj : "text";

                SmartTableField field = new SmartTableField();
                field.setTableId(tableId);
                field.setName(fieldName);
                field.setFieldType(fieldType);
                smartTableService.addField(field);
            }
        }

        // 3. Add sample records if provided
        Object recordsObj = args.get("records");
        if (recordsObj instanceof List) {
            // Build field name -> fieldKey + fieldKey -> fieldKey mapping
            List<SmartTableField> allFields = smartTableService.getFieldsByTableId(tableId);
            Map<String, String> keyLookup = new HashMap<>();
            Set<String> validKeys = new HashSet<>();
            for (SmartTableField f : allFields) {
                keyLookup.put(f.getName(), f.getFieldKey());
                validKeys.add(f.getFieldKey());
            }

            for (Object recItem : (List<?>) recordsObj) {
                if (!(recItem instanceof Map)) continue;
                Map<String, Object> rec = (Map<String, Object>) recItem;
                Map<String, Object> data = new HashMap<>();
                for (Map.Entry<String, Object> entry : rec.entrySet()) {
                    String resolved = keyLookup.get(entry.getKey());
                    if (resolved == null && validKeys.contains(entry.getKey())) {
                        resolved = entry.getKey(); // already a fieldKey
                    }
                    if (resolved != null) {
                        data.put(resolved, entry.getValue());
                    }
                    // skip unknown keys
                }
                if (!data.isEmpty()) {
                    smartTableService.createRecord(tableId, data, ctx.getUserId());
                }
            }
        }

        return AiExecutionResult.executed(
                "已创建智能表格「" + created.getName() + "」",
                "smart_table", created.getId(),
                List.of(Map.of("type", "refresh", "target", "smart_table:list"),
                        Map.of("type", "navigate", "target", "/smart-tables"))
        );
    }
}
