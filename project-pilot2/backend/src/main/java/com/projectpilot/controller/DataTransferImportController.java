package com.projectpilot.controller;

import com.projectpilot.common.Result;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/data-transfer/imports")
public class DataTransferImportController {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AtomicLong idGenerator = new AtomicLong(1);
    private final Map<Long, Map<String, Object>> importStore = new ConcurrentHashMap<>();

    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String keyword) {
        List<Map<String, Object>> filtered = importStore.values().stream()
                .sorted(Comparator.comparingLong(item -> -((Number) item.get("id")).longValue()))
                .filter(item -> keyword == null
                        || keyword.isBlank()
                        || String.valueOf(item.get("type")).toLowerCase().contains(keyword.toLowerCase())
                        || String.valueOf(item.get("file_name")).toLowerCase().contains(keyword.toLowerCase()))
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

    @PostMapping
    public Result<?> create(
            @RequestParam String type,
            @RequestParam(required = false) MultipartFile file,
            @RequestParam(defaultValue = "append") String action,
            @RequestParam(name = "validation_strategy", defaultValue = "stop-on-errors") String validationStrategy,
            @RequestParam(name = "allowed_errors", defaultValue = "10") Integer allowedErrors,
            @RequestParam(name = "field_separator", defaultValue = ",") String fieldSeparator,
            @RequestParam(name = "process_in_queue", defaultValue = "0") Integer processInQueue) {
        long id = idGenerator.incrementAndGet();
        Map<String, Object> task = createTask(
                id,
                type,
                file,
                action,
                validationStrategy,
                allowedErrors,
                fieldSeparator,
                processInQueue == 1
        );
        importStore.put(id, task);
        return Result.success(task);
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id) {
        Map<String, Object> task = importStore.get(id);
        if (task == null) {
            throw new RuntimeException("导入任务不存在");
        }
        return Result.success(task);
    }

    @PostMapping("/{id}")
    public Result<?> update(
            @PathVariable Long id,
            @RequestParam String type,
            @RequestParam(required = false) MultipartFile file,
            @RequestParam(defaultValue = "append") String action,
            @RequestParam(name = "validation_strategy", defaultValue = "stop-on-errors") String validationStrategy,
            @RequestParam(name = "allowed_errors", defaultValue = "10") Integer allowedErrors,
            @RequestParam(name = "field_separator", defaultValue = ",") String fieldSeparator,
            @RequestParam(name = "process_in_queue", defaultValue = "0") Integer processInQueue) {
        if (!importStore.containsKey(id)) {
            throw new RuntimeException("导入任务不存在");
        }
        Map<String, Object> task = createTask(
                id,
                type,
                file,
                action,
                validationStrategy,
                allowedErrors,
                fieldSeparator,
                processInQueue == 1
        );
        importStore.put(id, task);
        return Result.success(task);
    }

    @GetMapping("/{id}/status")
    public Result<?> status(@PathVariable Long id) {
        Map<String, Object> task = importStore.get(id);
        if (task == null) {
            throw new RuntimeException("导入任务不存在");
        }
        return Result.success(task);
    }

    @PostMapping("/{id}/start")
    public Result<?> start(@PathVariable Long id) {
        Map<String, Object> task = importStore.get(id);
        if (task == null) {
            throw new RuntimeException("导入任务不存在");
        }

        int totalRows = 50;
        int errors = "skip-errors".equals(task.get("validation_strategy")) ? 2 : 0;
        int processedRows = totalRows;

        task.put("state", "completed");
        task.put("total_rows", totalRows);
        task.put("processed_rows", processedRows);
        task.put("stats", buildStats(processedRows - errors, errors));
        task.put("errors", buildErrors(errors));

        return Result.success(task);
    }

    private Map<String, Object> createTask(
            Long id,
            String type,
            MultipartFile file,
            String action,
            String validationStrategy,
            Integer allowedErrors,
            String fieldSeparator,
            boolean processInQueue) {
        Map<String, Object> existing = importStore.get(id);
        Map<String, Object> task = new HashMap<>();

        task.put("id", id);
        task.put("type", type);
        task.put("file_name", file != null ? file.getOriginalFilename() : existingFileName(existing));
        task.put("action", action);
        task.put("validation_strategy", validationStrategy);
        task.put("allowed_errors", allowedErrors);
        task.put("field_separator", fieldSeparator);
        task.put("process_in_queue", processInQueue);
        task.put("state", "pending");
        task.put("processed_rows", 0);
        task.put("total_rows", 0);
        task.put("stats", buildStats(0, 0));
        task.put("errors", new ArrayList<>());
        task.put("created_at", existing != null ? existing.get("created_at") : LocalDateTime.now().format(DATE_TIME_FORMATTER));
        return task;
    }

    private String existingFileName(Map<String, Object> existing) {
        if (existing == null) {
            return "sample.csv";
        }
        return String.valueOf(existing.getOrDefault("file_name", "sample.csv"));
    }

    private Map<String, Object> buildStats(int processedWithoutErrors, int errors) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("created", processedWithoutErrors);
        stats.put("updated", 0);
        stats.put("deleted", 0);
        stats.put("errors", errors);
        return stats;
    }

    private List<Map<String, Object>> buildErrors(int errors) {
        if (errors <= 0) {
            return new ArrayList<>();
        }

        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 1; i <= errors; i++) {
            Map<String, Object> item = new HashMap<>();
            item.put("row", i * 3);
            item.put("message", "示例校验错误（演示数据）");
            list.add(item);
        }
        return list;
    }
}
