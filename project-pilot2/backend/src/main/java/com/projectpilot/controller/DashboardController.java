package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.service.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 仪表盘控制器
 */
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Tag(name = "仪表盘", description = "总览统计数据")
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * 获取整体统计数据
     */
    @GetMapping("/overall-stats")
    public Result<?> getOverallStats(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        Map<String, Object> stats = dashboardService.getOverallStats(startDate, endDate);
        return Result.success(stats);
    }

    /**
     * 获取营收统计
     */
    @GetMapping("/revenue-stats")
    public Result<?> getRevenueStats(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        Map<String, Object> data = dashboardService.getRevenueStats(startDate, endDate);
        return Result.success(data);
    }

    /**
     * 获取线索统计（按月）
     */
    @GetMapping("/total-leads-stats")
    public Result<?> getTotalLeadsStats(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        Map<String, Object> data = dashboardService.getTotalLeadsStats(startDate, endDate);
        return Result.success(data);
    }

    /**
     * 获取热门产品
     */
    @GetMapping("/top-products")
    public Result<?> getTopProducts(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(defaultValue = "5") Integer limit) {
        List<Map<String, Object>> data = dashboardService.getTopProducts(startDate, endDate, limit);
        return Result.success(data);
    }

    /**
     * 获取热门客户
     */
    @GetMapping("/top-persons")
    public Result<?> getTopPersons(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(defaultValue = "5") Integer limit) {
        List<Map<String, Object>> data = dashboardService.getTopPersons(startDate, endDate, limit);
        return Result.success(data);
    }

    /**
     * 获取各阶段线索数
     */
    @GetMapping("/leads-by-stages")
    public Result<?> getLeadsByStages(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        List<Map<String, Object>> data = dashboardService.getLeadsByStages(startDate, endDate);
        return Result.success(data);
    }

    /**
     * 获取各来源营收
     */
    @GetMapping("/revenue-by-sources")
    public Result<?> getRevenueBySources(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        List<Map<String, Object>> data = dashboardService.getRevenueBySources(startDate, endDate);
        return Result.success(data);
    }

    /**
     * 获取各类型营收
     */
    @GetMapping("/revenue-by-types")
    public Result<?> getRevenueByTypes(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        List<Map<String, Object>> data = dashboardService.getRevenueByTypes(startDate, endDate);
        return Result.success(data);
    }
}
