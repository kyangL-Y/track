package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTableView;
import com.projectpilot.service.SmartTablePermissionService;
import com.projectpilot.service.SmartTableViewService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables/views")
@RequiredArgsConstructor
@Tag(name = "智能表格-视图", description = "表格视图管理")
public class SmartTableViewController {

    private final SmartTableViewService viewService;
    private final SmartTablePermissionService permissionService;

    /**
     * 创建视图
     */
    @PostMapping
    public Result<SmartTableView> createView(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long tableId = Long.valueOf(request.get("tableId").toString());
        Long userId = getUserId(userDetails);
        permissionService.assertCanManageTable(tableId, userId);
        String name = (String) request.get("name");
        String type = (String) request.get("type");
        @SuppressWarnings("unchecked")
        Map<String, Object> config = (Map<String, Object>) request.get("config");
        Long createdBy = userId;

        SmartTableView view = viewService.createView(tableId, name, type, config, createdBy);
        return Result.success(view);
    }

    /**
     * 更新视图
     */
    @PutMapping("/{viewId}")
    public Result<?> updateView(@PathVariable Long viewId,
                                @RequestBody Map<String, Object> updates,
                                @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageView(viewId, getUserId(userDetails));
        boolean success = viewService.updateView(viewId, updates);
        return success ? Result.success() : Result.error("更新失败");
    }

    /**
     * 删除视图
     */
    @DeleteMapping("/{viewId}")
    public Result<?> deleteView(@PathVariable Long viewId,
                                @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageView(viewId, getUserId(userDetails));
        boolean success = viewService.deleteView(viewId);
        return success ? Result.success() : Result.error("删除失败");
    }

    /**
     * 获取表的所有视图
     */
    @GetMapping("/table/{tableId}")
    public Result<List<SmartTableView>> getTableViews(@PathVariable Long tableId,
                                                      @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        List<SmartTableView> views = viewService.getTableViews(tableId);
        return Result.success(views);
    }

    /**
     * 获取视图数据
     */
    @GetMapping("/{viewId}/data")
    public Result<Map<String, Object>> getViewData(@PathVariable Long viewId,
                                                   @RequestParam Map<String, Object> params,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewView(viewId, getUserId(userDetails));
        Map<String, Object> data = viewService.getViewData(viewId, params);
        return Result.success(data);
    }

    /**
     * 复制视图
     */
    @PostMapping("/{viewId}/duplicate")
    public Result<SmartTableView> duplicateView(@PathVariable Long viewId,
                                                @RequestBody Map<String, String> request,
                                                @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageView(viewId, getUserId(userDetails));
        String newName = request.get("newName");
        SmartTableView newView = viewService.duplicateView(viewId, newName);
        return Result.success(newView);
    }

    /**
     * 应用过滤器
     */
    @PostMapping("/{viewId}/filter")
    public Result<List<Map<String, Object>>> applyFilters(@PathVariable Long viewId,
                                                          @RequestBody Map<String, String> request,
                                                          @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewView(viewId, getUserId(userDetails));
        String filters = request.get("filters");
        List<Map<String, Object>> data = viewService.applyFilters(viewId, filters);
        return Result.success(data);
    }

    /**
     * 转换视图类型
     */
    @PutMapping("/{viewId}/convert")
    public Result<SmartTableView> convertViewType(@PathVariable Long viewId,
                                                  @RequestBody Map<String, Object> request,
                                                  @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageView(viewId, getUserId(userDetails));
        String newType = (String) request.get("type");
        @SuppressWarnings("unchecked")
        Map<String, Object> newConfig = (Map<String, Object>) request.get("config");

        SmartTableView view = viewService.convertViewType(viewId, newType, newConfig);
        return Result.success(view);
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
