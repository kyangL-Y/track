package com.projectpilot.controller;

import com.projectpilot.common.Result;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/configuration")
public class ConfigurationController {

    private final Map<String, Map<String, Object>> valueStore = new ConcurrentHashMap<>();

    @GetMapping("/search")
    public Result<?> search(@RequestParam String query) {
        String keyword = query == null ? "" : query.trim().toLowerCase();
        List<Map<String, Object>> results = allTemplates().stream()
                .filter(template -> keyword.isEmpty() || String.valueOf(template.get("title")).toLowerCase().contains(keyword))
                .map(template -> {
                    Map<String, Object> item = new HashMap<>();
                    String category = String.valueOf(template.get("category"));
                    String key = String.valueOf(template.get("key"));
                    item.put("key", category + "_" + key);
                    item.put("title", template.get("title"));
                    item.put("url", "/settings/configuration/" + category + "/" + key);
                    return item;
                })
                .collect(Collectors.toList());
        return Result.success(results);
    }

    @GetMapping("/{category}/{key}")
    public Result<?> detail(@PathVariable String category, @PathVariable String key) {
        Map<String, Object> template = findTemplate(category, key);
        if (template == null) {
            throw new RuntimeException("配置项不存在");
        }

        Map<String, Object> data = new HashMap<>(template);
        String storeKey = storeKey(category, key);
        data.put("values", valueStore.getOrDefault(storeKey, defaultValues(category, key)));
        return Result.success(data);
    }

    @PostMapping("/{category}/{key}")
    public Result<?> save(@PathVariable String category, @PathVariable String key, @RequestBody Map<String, Object> values) {
        Map<String, Object> template = findTemplate(category, key);
        if (template == null) {
            throw new RuntimeException("配置项不存在");
        }

        valueStore.put(storeKey(category, key), new HashMap<>(values));
        return Result.success();
    }

    @GetMapping("/implementation-status")
    public Result<?> implementationStatus() {
        List<Map<String, Object>> templates = allTemplates();

        Set<String> implementedCategories = templates.stream()
                .map(item -> String.valueOf(item.get("category")))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<String> implementedKeys = templates.stream()
                .map(item -> String.valueOf(item.get("category")) + "." + String.valueOf(item.get("key")))
                .collect(Collectors.toList());

        Map<String, Object> implementation = new HashMap<>();
        implementation.put("implementedCategories", new ArrayList<>(implementedCategories));
        implementation.put("implementedKeys", implementedKeys);
        implementation.put("inProgressCategories", Collections.emptyList());
        implementation.put("inProgressKeys", Collections.emptyList());
        implementation.put("note", "当前配置中心入口模块均已实现，模板定义的配置项均支持可读写。");

        Map<String, Object> persistence = new HashMap<>();
        persistence.put("mode", "memory");
        persistence.put("durable", false);
        persistence.put("note", "当前采用进程内内存存储，服务重启后配置值会重置为默认值。");

        Map<String, Object> data = new HashMap<>();
        data.put("implementation", implementation);
        data.put("persistence", persistence);
        data.put("note", "该接口用于前端展示配置实现状态与持久化模式。");
        return Result.success(data);
    }

    private String storeKey(String category, String key) {
        return category + "/" + key;
    }

    private List<Map<String, Object>> allTemplates() {
        List<Map<String, Object>> templates = new ArrayList<>();
        templates.add(template("general", "general", "常规设置", generalSections()));
        templates.add(template("general", "locales", "语言设置", localeSections()));
        templates.add(template("general", "currencies", "货币设置", currencySections()));
        templates.add(template("general", "security-policy", "安全策略", securityPolicySections()));
        templates.add(template("sales", "quotes", "报价设置", quoteSections()));
        templates.add(template("sales", "invoices", "发票设置", invoiceSections()));
        templates.add(template("sales", "discount-rules", "折扣规则", discountRuleSections()));
        templates.add(template("sales", "approval-flow", "审批流程", approvalFlowSections()));
        templates.add(template("integration", "integration-webhook", "Webhook 集成", integrationWebhookSections()));
        templates.add(template("integration", "integration-openapi", "OpenAPI 集成", integrationOpenApiSections()));
        return templates;
    }

    private Map<String, Object> findTemplate(String category, String key) {
        return allTemplates().stream()
                .filter(item -> category.equals(item.get("category")) && key.equals(item.get("key")))
                .findFirst()
                .orElse(null);
    }

    private Map<String, Object> template(String category, String key, String title, List<Map<String, Object>> sections) {
        Map<String, Object> template = new HashMap<>();
        template.put("category", category);
        template.put("key", key);
        template.put("title", title);
        template.put("sections", sections);
        return template;
    }

    private Map<String, Object> defaultValues(String category, String key) {
        Map<String, Object> values = new HashMap<>();
        if ("general".equals(category) && "general".equals(key)) {
            values.put("companyName", "Project Pilot");
            values.put("timezone", "Asia/Shanghai");
            values.put("supportEmail", "support@projectpilot.local");
        } else if ("general".equals(category) && "locales".equals(key)) {
            values.put("defaultLocale", "zh-CN");
            values.put("fallbackLocale", "en-US");
            values.put("enableMultiLanguage", true);
        } else if ("general".equals(category) && "currencies".equals(key)) {
            values.put("defaultCurrency", "CNY");
            values.put("currencyPosition", "prefix");
            values.put("decimalPlaces", 2);
        } else if ("sales".equals(category) && "quotes".equals(key)) {
            values.put("quotePrefix", "QT");
            values.put("quoteExpireDays", 30);
            values.put("autoSend", false);
        } else if ("sales".equals(category) && "invoices".equals(key)) {
            values.put("invoicePrefix", "INV");
            values.put("taxRate", 13);
            values.put("autoGenerateNumber", true);
        } else if ("general".equals(category) && "security-policy".equals(key)) {
            values.put("passwordMinLength", 12);
            values.put("passwordComplexity", "strong");
            values.put("sessionTimeoutMinutes", 30);
            values.put("enableIpWhitelist", false);
        } else if ("sales".equals(category) && "discount-rules".equals(key)) {
            values.put("maxDiscountPercent", 20);
            values.put("allowManualDiscount", true);
            values.put("requireReasonWhenOverThreshold", true);
            values.put("discountThresholdPercent", 10);
        } else if ("sales".equals(category) && "approval-flow".equals(key)) {
            values.put("autoApproveThreshold", 5000);
            values.put("approvalLevels", "manager,finance");
            values.put("parallelApproval", false);
            values.put("approvalTimeoutHours", 48);
        } else if ("integration".equals(category) && "integration-webhook".equals(key)) {
            values.put("enabled", false);
            values.put("endpointUrl", "https://api.example.com/webhook/project-pilot");
            values.put("secretToken", "");
            values.put("retryTimes", 3);
        } else if ("integration".equals(category) && "integration-openapi".equals(key)) {
            values.put("enabled", true);
            values.put("baseUrl", "https://api.projectpilot.local");
            values.put("authMode", "apiKey");
            values.put("requestTimeoutSeconds", 30);
        }
        return values;
    }

    private List<Map<String, Object>> generalSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("companyName", "公司名称", "text", true, "输入公司名称"));
        fields.add(field("timezone", "时区", "select", true, null, options(
                option("Asia/Shanghai", "Asia/Shanghai"),
                option("UTC", "UTC"),
                option("America/Los_Angeles", "America/Los_Angeles")
        )));
        fields.add(field("supportEmail", "支持邮箱", "text", true, "support@example.com"));
        return List.of(section("base", "基础信息", "配置系统常规信息", fields));
    }

    private List<Map<String, Object>> localeSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("defaultLocale", "默认语言", "select", true, null, options(
                option("zh-CN", "简体中文"),
                option("en-US", "English")
        )));
        fields.add(field("fallbackLocale", "回退语言", "select", true, null, options(
                option("zh-CN", "简体中文"),
                option("en-US", "English")
        )));
        fields.add(field("enableMultiLanguage", "启用多语言", "boolean", false, null));
        return List.of(section("locale", "语言配置", "配置语言选项", fields));
    }

    private List<Map<String, Object>> currencySections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("defaultCurrency", "默认货币", "select", true, null, options(
                option("CNY", "人民币 CNY"),
                option("USD", "美元 USD"),
                option("EUR", "欧元 EUR")
        )));
        fields.add(field("currencyPosition", "货币符号位置", "select", true, null, options(
                option("prefix", "前置"),
                option("suffix", "后置")
        )));
        fields.add(field("decimalPlaces", "小数位数", "number", true, null));
        return List.of(section("currency", "货币配置", "配置货币显示规则", fields));
    }

    private List<Map<String, Object>> quoteSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("quotePrefix", "报价前缀", "text", true, "QT"));
        fields.add(field("quoteExpireDays", "默认有效天数", "number", true, null));
        fields.add(field("autoSend", "自动发送报价", "boolean", false, null));
        return List.of(section("quote", "报价规则", "配置报价相关参数", fields));
    }

    private List<Map<String, Object>> invoiceSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("invoicePrefix", "发票前缀", "text", true, "INV"));
        fields.add(field("taxRate", "默认税率(%)", "number", true, null));
        fields.add(field("autoGenerateNumber", "自动生成单号", "boolean", false, null));
        return List.of(section("invoice", "发票规则", "配置发票相关参数", fields));
    }

    private List<Map<String, Object>> securityPolicySections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("passwordMinLength", "密码最小长度", "number", true, null));
        fields.add(field("passwordComplexity", "密码复杂度", "select", true, null, options(
                option("basic", "基础"),
                option("medium", "中等"),
                option("strong", "高强度")
        )));
        fields.add(field("sessionTimeoutMinutes", "会话超时(分钟)", "number", true, null));
        fields.add(field("enableIpWhitelist", "启用 IP 白名单", "boolean", false, null));
        return List.of(section("security", "安全策略", "配置认证和访问安全规则", fields));
    }

    private List<Map<String, Object>> discountRuleSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("maxDiscountPercent", "最大折扣(%)", "number", true, null));
        fields.add(field("allowManualDiscount", "允许手动折扣", "boolean", false, null));
        fields.add(field("requireReasonWhenOverThreshold", "超阈值需填写原因", "boolean", false, null));
        fields.add(field("discountThresholdPercent", "折扣阈值(%)", "number", true, null));
        return List.of(section("discount", "折扣规则", "配置销售折扣策略与限制", fields));
    }

    private List<Map<String, Object>> approvalFlowSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("autoApproveThreshold", "自动通过阈值", "number", true, null));
        fields.add(field("approvalLevels", "审批层级", "text", true, "manager,finance"));
        fields.add(field("parallelApproval", "并行审批", "boolean", false, null));
        fields.add(field("approvalTimeoutHours", "审批超时(小时)", "number", true, null));
        return List.of(section("approval", "审批流程", "配置销售单据审批流转规则", fields));
    }

    private List<Map<String, Object>> integrationWebhookSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("enabled", "启用 Webhook", "boolean", false, null));
        fields.add(field("endpointUrl", "回调地址", "text", true, "https://api.example.com/webhook/project-pilot"));
        fields.add(field("secretToken", "签名密钥", "text", false, "请输入签名密钥"));
        fields.add(field("retryTimes", "重试次数", "number", true, null));
        return List.of(section("webhook", "Webhook 配置", "配置事件回调集成参数", fields));
    }

    private List<Map<String, Object>> integrationOpenApiSections() {
        List<Map<String, Object>> fields = new ArrayList<>();
        fields.add(field("enabled", "启用 OpenAPI", "boolean", false, null));
        fields.add(field("baseUrl", "API 基础地址", "text", true, "https://api.projectpilot.local"));
        fields.add(field("authMode", "鉴权方式", "select", true, null, options(
                option("apiKey", "API Key"),
                option("oauth2", "OAuth 2.0"),
                option("basic", "Basic Auth")
        )));
        fields.add(field("requestTimeoutSeconds", "请求超时(秒)", "number", true, null));
        return List.of(section("openapi", "OpenAPI 配置", "配置开放接口访问参数", fields));
    }

    private Map<String, Object> section(String key, String name, String info, List<Map<String, Object>> fields) {
        Map<String, Object> section = new HashMap<>();
        section.put("key", key);
        section.put("name", name);
        section.put("info", info);
        section.put("fields", fields);
        return section;
    }

    private Map<String, Object> field(String key, String label, String type, boolean required, String placeholder) {
        return field(key, label, type, required, placeholder, null);
    }

    private Map<String, Object> field(String key, String label, String type, boolean required, String placeholder, List<Map<String, Object>> options) {
        Map<String, Object> field = new HashMap<>();
        field.put("key", key);
        field.put("label", label);
        field.put("type", type);
        field.put("required", required);
        field.put("placeholder", placeholder);
        if (options != null) {
            field.put("options", options);
        }
        return field;
    }

    private Map<String, Object> option(String value, String label) {
        Map<String, Object> option = new HashMap<>();
        option.put("value", value);
        option.put("label", label);
        return option;
    }

    @SafeVarargs
    private final List<Map<String, Object>> options(Map<String, Object>... items) {
        return Arrays.asList(items);
    }
}
