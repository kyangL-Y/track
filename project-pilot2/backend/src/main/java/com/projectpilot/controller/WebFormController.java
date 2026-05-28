package com.projectpilot.controller;

import com.projectpilot.common.Result;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/web-forms")
public class WebFormController {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AtomicLong idGenerator = new AtomicLong(2);
    private final Map<Long, Map<String, Object>> formStore = new ConcurrentHashMap<>();

    public WebFormController() {
        saveDefault(1L, "官网咨询表单", "用于收集官网潜在客户信息");
        saveDefault(2L, "活动报名表单", "用于收集线下活动报名信息");
    }

    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        List<Map<String, Object>> filtered = formStore.values().stream()
                .sorted(Comparator.comparingLong(item -> -((Number) item.get("id")).longValue()))
                .filter(item -> keyword == null
                        || keyword.isBlank()
                        || String.valueOf(item.get("title")).toLowerCase().contains(keyword.toLowerCase()))
                .collect(Collectors.toList());

        int current = Math.max(page, 1);
        int perPage = Math.max(size, 1);
        int fromIndex = Math.min((current - 1) * perPage, filtered.size());
        int toIndex = Math.min(fromIndex + perPage, filtered.size());

        Map<String, Object> data = new HashMap<>();
        data.put("records", filtered.subList(fromIndex, toIndex));
        data.put("total", filtered.size());
        data.put("current", current);
        data.put("size", perPage);
        data.put("pages", (int) Math.ceil(filtered.size() / (double) perPage));
        return Result.success(data);
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Map<String, Object> form = formStore.get(id);
        if (form == null) {
            throw new RuntimeException("表单不存在");
        }
        return Result.success(form);
    }

    @PostMapping
    public Result<?> create(@RequestBody Map<String, Object> payload) {
        Long id = idGenerator.incrementAndGet();
        Map<String, Object> form = buildForm(id, payload);
        formStore.put(id, form);
        return Result.success(form);
    }

    @PutMapping("/{id}")
    public Result<?> update(@PathVariable Long id, @RequestBody Map<String, Object> payload) {
        if (!formStore.containsKey(id)) {
            throw new RuntimeException("表单不存在");
        }
        Map<String, Object> form = buildForm(id, payload);
        formStore.put(id, form);
        return Result.success(form);
    }

    private void saveDefault(Long id, String title, String description) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("title", title);
        payload.put("description", description);
        payload.put("submit_button_label", "提交");
        payload.put("submit_success_action", "message");
        payload.put("submit_success_content", "感谢您的提交！");
        payload.put("create_lead", Boolean.TRUE);
        payload.put("background_color", "#f3f4f6");
        payload.put("form_background_color", "#ffffff");
        payload.put("form_title_color", "#1f2937");
        payload.put("form_submit_button_color", "#3b82f6");
        payload.put("attribute_label_color", "#374151");
        payload.put("attributes", defaultAttributes());

        Map<String, Object> form = buildForm(id, payload);
        formStore.put(id, form);
    }

    private Map<String, Object> buildForm(Long id, Map<String, Object> payload) {
        Map<String, Object> form = new HashMap<>();
        form.put("id", id);
        form.put("form_id", "WF-" + id);
        form.put("title", payload.getOrDefault("title", "未命名表单"));
        form.put("description", payload.getOrDefault("description", ""));
        form.put("submit_button_label", payload.getOrDefault("submit_button_label", "提交"));
        form.put("submit_success_action", payload.getOrDefault("submit_success_action", "message"));
        form.put("submit_success_content", payload.getOrDefault("submit_success_content", "感谢您的提交！"));
        form.put("create_lead", payload.getOrDefault("create_lead", Boolean.TRUE));
        form.put("background_color", payload.getOrDefault("background_color", "#f3f4f6"));
        form.put("form_background_color", payload.getOrDefault("form_background_color", "#ffffff"));
        form.put("form_title_color", payload.getOrDefault("form_title_color", "#1f2937"));
        form.put("form_submit_button_color", payload.getOrDefault("form_submit_button_color", "#3b82f6"));
        form.put("attribute_label_color", payload.getOrDefault("attribute_label_color", "#374151"));
        form.put("attributes", payload.getOrDefault("attributes", defaultAttributes()));
        form.put("createdAt", LocalDateTime.now().format(DATE_TIME_FORMATTER));
        return form;
    }

    private List<Map<String, Object>> defaultAttributes() {
        List<Map<String, Object>> attributes = new ArrayList<>();
        attributes.add(attribute("name", "姓名", "persons", "text", true));
        attributes.add(attribute("emails", "邮箱", "persons", "email", true));
        return attributes;
    }

    private Map<String, Object> attribute(String code, String name, String entityType, String type, boolean required) {
        Map<String, Object> attribute = new HashMap<>();
        attribute.put("id", code);
        attribute.put("code", code);
        attribute.put("name", name);
        attribute.put("label", name);
        attribute.put("entity_type", entityType);
        attribute.put("type", type);
        attribute.put("is_required", required);
        attribute.put("placeholder", "");
        return attribute;
    }
}
