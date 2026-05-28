package com.projectpilot.service.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public class AiToolSchemas {

    private static final ObjectMapper om = new ObjectMapper();

    public static ArrayNode getAll() {
        ArrayNode tools = om.createArrayNode();
        tools.add(createTask());
        tools.add(updateTask());
        tools.add(createProject());
        tools.add(updateProject());
        tools.add(createDocument());
        tools.add(createClient());
        tools.add(createSmartTable());
        return tools;
    }

    private static ObjectNode fn(String name, String desc, ObjectNode params) {
        ObjectNode tool = om.createObjectNode();
        tool.put("type", "function");
        ObjectNode function = om.createObjectNode();
        function.put("name", name);
        function.put("description", desc);
        function.set("parameters", params);
        tool.set("function", function);
        return tool;
    }

    private static ObjectNode props() {
        ObjectNode p = om.createObjectNode();
        p.put("type", "object");
        p.set("properties", om.createObjectNode());
        p.set("required", om.createArrayNode());
        return p;
    }

    private static void addProp(ObjectNode params, String name, String type, String desc, boolean required) {
        ObjectNode prop = om.createObjectNode();
        prop.put("type", type);
        prop.put("description", desc);
        ((ObjectNode) params.get("properties")).set(name, prop);
        if (required) ((ArrayNode) params.get("required")).add(name);
    }
    private static ObjectNode createTask() {
        ObjectNode p = props();
        addProp(p, "title", "string", "任务标题", true);
        addProp(p, "description", "string", "任务描述", false);
        addProp(p, "priority", "string", "优先级: P0/P1/P2/P3", false);
        addProp(p, "assignee", "string", "负责人姓名", false);
        addProp(p, "dueDate", "string", "截止日期 yyyy-MM-dd", false);
        addProp(p, "projectId", "integer", "项目ID", false);
        addProp(p, "projectName", "string", "项目名称（模糊匹配）", false);
        return fn("create_task", "创建一个新任务。用户说\"帮我建个任务/加个待办/新增任务\"时调用此工具。可指定标题、描述、优先级、负责人、截止日期、所属项目。", p);
    }

    private static ObjectNode updateTask() {
        ObjectNode p = props();
        addProp(p, "id", "integer", "任务ID", true);
        addProp(p, "status", "string", "状态: todo/in_progress/in_review/done", false);
        addProp(p, "priority", "string", "优先级: P0/P1/P2/P3", false);
        addProp(p, "assignee", "string", "负责人姓名", false);
        addProp(p, "dueDate", "string", "截止日期 yyyy-MM-dd", false);
        return fn("update_task", "更新已有任务的状态、优先级、负责人或截止日期。用户说\"把任务改为完成/更新任务状态/任务改成P1\"时调用。", p);
    }

    private static ObjectNode createProject() {
        ObjectNode p = props();
        addProp(p, "name", "string", "项目名称", true);
        addProp(p, "type", "string", "项目类型: 大客户合作/内部活动/供应商对接/市场推广/其他", true);
        addProp(p, "clientName", "string", "客户名称", false);
        addProp(p, "startDate", "string", "开始日期 yyyy-MM-dd", false);
        addProp(p, "endDate", "string", "结束日期 yyyy-MM-dd", false);
        addProp(p, "budget", "number", "预算金额", false);
        addProp(p, "description", "string", "项目描述", false);
        return fn("create_project", "创建一个新项目。用户说\"新建项目/帮我立个项目\"时调用。", p);
    }

    private static ObjectNode updateProject() {
        ObjectNode p = props();
        addProp(p, "id", "integer", "项目ID", true);
        addProp(p, "status", "string", "状态: 进行中/已完成/延期", false);
        addProp(p, "budget", "number", "预算金额", false);
        addProp(p, "endDate", "string", "结束日期 yyyy-MM-dd", false);
        return fn("update_project", "更新已有项目的状态、预算等", p);
    }

    private static ObjectNode createDocument() {
        ObjectNode p = props();
        addProp(p, "title", "string", "文档标题", true);
        addProp(p, "spaceName", "string", "知识库空间名称", false);
        addProp(p, "spaceId", "integer", "知识库空间ID", false);
        addProp(p, "content", "string", "文档内容（Markdown）", false);
        return fn("create_document", "在知识库中创建一篇文档。用户说\"帮我写个文档/创建文档/写一份周报/起草报告\"时调用。内容支持Markdown格式。", p);
    }

    private static ObjectNode createClient() {
        ObjectNode p = props();
        addProp(p, "name", "string", "客户名称", true);
        addProp(p, "industry", "string", "行业", false);
        addProp(p, "organization", "string", "所属组织/公司", false);
        addProp(p, "strategicLevel", "string", "战略等级: S/A/B/C", false);
        return fn("create_client", "创建一个新客户。用户说\"新增客户/添加客户/录入客户\"时调用。", p);
    }

    private static ObjectNode createSmartTable() {
        ObjectNode p = props();
        addProp(p, "name", "string", "表格名称", true);
        addProp(p, "description", "string", "表格描述", false);

        // fields: array of {name, type} for custom columns
        ObjectNode fieldItems = om.createObjectNode();
        fieldItems.put("type", "object");
        ObjectNode fieldProps = om.createObjectNode();
        ObjectNode fnProp = om.createObjectNode(); fnProp.put("type", "string"); fnProp.put("description", "字段名称");
        ObjectNode ftProp = om.createObjectNode(); ftProp.put("type", "string"); ftProp.put("description", "字段类型: text/number/currency/percent/date/select/checkbox");
        fieldProps.set("name", fnProp);
        fieldProps.set("type", ftProp);
        fieldItems.set("properties", fieldProps);

        ObjectNode fieldsArr = om.createObjectNode();
        fieldsArr.put("type", "array");
        fieldsArr.put("description", "自定义字段列表，每项含 name 和 type");
        fieldsArr.set("items", fieldItems);
        ((ObjectNode) p.get("properties")).set("fields", fieldsArr);

        // records: array of {fieldName: value} for sample data rows
        ObjectNode recItems = om.createObjectNode();
        recItems.put("type", "object");
        recItems.put("description", "一行数据，key 为字段名称，value 为值");
        ObjectNode recordsArr = om.createObjectNode();
        recordsArr.put("type", "array");
        recordsArr.put("description", "预填数据行");
        recordsArr.set("items", recItems);
        ((ObjectNode) p.get("properties")).set("records", recordsArr);

        return fn("create_smart_table", "创建智能表格，可指定自定义字段和预填数据行。当用户要求做表、建表、盈亏表、统计表等，调用此工具。", p);
    }
}
