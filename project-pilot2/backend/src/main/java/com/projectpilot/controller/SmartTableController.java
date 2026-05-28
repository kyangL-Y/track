package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableField;
import com.projectpilot.entity.SmartTableMember;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.entity.SmartTableView;
import com.projectpilot.service.SmartTablePermissionService;
import com.projectpilot.service.SmartTableService;
import com.projectpilot.service.SmartTableDataSyncService;
import com.projectpilot.service.SmartTableTemplateService;
import com.projectpilot.vo.SmartTableInviteCandidateVO;
import com.projectpilot.vo.SmartTableMemberVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/smart-tables")
@RequiredArgsConstructor
@Tag(name = "智能表格", description = "自定义表格 CRUD")
public class SmartTableController {

    private final SmartTableService smartTableService;
    private final SmartTableTemplateService templateService;
    private final SmartTablePermissionService permissionService;
    private final SmartTableDataSyncService dataSyncService;

    @GetMapping
    public Result<List<SmartTable>> getAllTables(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(permissionService.getVisibleTables(userId));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getTableById(@PathVariable Long id,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        permissionService.assertCanViewTable(id, userId);

        Map<String, Object> data = smartTableService.getTableFullData(id);
        if (data == null) {
            return Result.error("表格不存在");
        }
        SmartTable table = (SmartTable) data.get("table");
        permissionService.attachPermissionInfo(table, userId);
        data.put("permissionRole", table.getPermissionRole());
        data.put("canManage", table.getCanManage());
        return Result.success(data);
    }

    @PostMapping
    public Result<SmartTable> createTable(@RequestBody SmartTable table,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        SmartTable created = smartTableService.createTable(table, userId);
        permissionService.attachPermissionInfo(created, userId);
        return Result.success(created);
    }

    @PutMapping("/{id}")
    public Result<SmartTable> updateTable(@PathVariable Long id,
                                          @RequestBody SmartTable table,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        permissionService.assertCanManageTable(id, userId);
        table.setId(id);
        SmartTable updated = smartTableService.updateTable(table);
        permissionService.attachPermissionInfo(updated, userId);
        return Result.success(updated);
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteTable(@PathVariable Long id,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(id, getUserId(userDetails));
        smartTableService.deleteTable(id);
        return Result.success(null);
    }

    @GetMapping("/{tableId}/data-sync-config")
    public Result<Map<String, Object>> getDataSyncConfig(@PathVariable Long tableId,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        return Result.success(dataSyncService.getConfig(tableId));
    }

    @PutMapping("/{tableId}/data-sync-config")
    public Result<Map<String, Object>> updateDataSyncConfig(@PathVariable Long tableId,
                                                            @RequestBody Map<String, Object> payload,
                                                            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        return Result.success(dataSyncService.updateConfig(tableId, payload));
    }

    @PostMapping("/{tableId}/data-sync/run")
    public Result<Map<String, Object>> runDataSync(@PathVariable Long tableId,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        return Result.success(dataSyncService.runFullSync(tableId));
    }

    @PostMapping("/from-template/{templateId}")
    public Result<SmartTable> createFromTemplate(@PathVariable Long templateId,
                                                 @RequestBody(required = false) Map<String, String> body,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        String name = body != null ? body.get("name") : null;
        SmartTable table = templateService.createTableFromTemplate(templateId, name, userId);
        permissionService.attachPermissionInfo(table, userId);
        return Result.success(table);
    }

    @GetMapping("/{tableId}/members")
    public Result<List<SmartTableMemberVO>> getMembers(@PathVariable Long tableId,
                                                       @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(permissionService.getMembers(tableId, getUserId(userDetails)));
    }

    @GetMapping("/{tableId}/invite-candidates")
    public Result<List<SmartTableInviteCandidateVO>> searchInviteCandidates(@PathVariable Long tableId,
                                                                            @RequestParam(required = false) String keyword,
                                                                            @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(permissionService.searchInviteCandidates(tableId, keyword, getUserId(userDetails)));
    }

    @PostMapping("/{tableId}/members")
    public Result<SmartTableMember> inviteMember(@PathVariable Long tableId,
                                                 @RequestBody Map<String, Long> body,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        Long targetUserId = body.get("userId");
        return Result.success(permissionService.inviteViewer(tableId, targetUserId, getUserId(userDetails)));
    }

    @DeleteMapping("/{tableId}/members/{userId}")
    public Result<Void> removeMember(@PathVariable Long tableId,
                                     @PathVariable Long userId,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.removeMember(tableId, userId, getUserId(userDetails));
        return Result.success(null);
    }

    @GetMapping("/{tableId}/fields")
    public Result<List<SmartTableField>> getFields(@PathVariable Long tableId,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        return Result.success(smartTableService.getFieldsByTableId(tableId));
    }

    @PostMapping("/{tableId}/fields")
    public Result<SmartTableField> addField(@PathVariable Long tableId,
                                            @RequestBody SmartTableField field,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        field.setTableId(tableId);
        return Result.success(smartTableService.addField(field));
    }

    @PutMapping("/{tableId}/fields/{fieldId}")
    public Result<SmartTableField> updateField(@PathVariable Long tableId,
                                               @PathVariable Long fieldId,
                                               @RequestBody SmartTableField field,
                                               @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        field.setId(fieldId);
        field.setTableId(tableId);
        return Result.success(smartTableService.updateField(field));
    }

    @DeleteMapping("/{tableId}/fields/{fieldId}")
    public Result<Void> deleteField(@PathVariable Long tableId,
                                    @PathVariable Long fieldId,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        smartTableService.deleteField(tableId, fieldId);
        return Result.success(null);
    }

    @PutMapping("/{tableId}/fields/reorder")
    public Result<Void> reorderFields(@PathVariable Long tableId,
                                      @RequestBody List<Long> fieldIds,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        smartTableService.reorderFields(tableId, fieldIds);
        return Result.success(null);
    }

    @GetMapping("/{tableId}/views")
    public Result<List<SmartTableView>> getViews(@PathVariable Long tableId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        return Result.success(smartTableService.getViewsByTableId(tableId));
    }

    @GetMapping("/{tableId}/views/{viewId}")
    public Result<SmartTableView> getView(@PathVariable Long tableId,
                                          @PathVariable Long viewId,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        SmartTableView view = smartTableService.getViewById(viewId);
        if (view == null || !tableId.equals(view.getTableId())) {
            return Result.error(404, "视图不存在");
        }
        return Result.success(view);
    }

    @PostMapping("/{tableId}/views")
    public Result<SmartTableView> createView(@PathVariable Long tableId,
                                             @RequestBody SmartTableView view,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        view.setTableId(tableId);
        return Result.success(smartTableService.createView(view));
    }

    @PutMapping("/{tableId}/views/{viewId}")
    public Result<SmartTableView> updateView(@PathVariable Long tableId,
                                             @PathVariable Long viewId,
                                             @RequestBody SmartTableView view,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        view.setId(viewId);
        view.setTableId(tableId);
        return Result.success(smartTableService.updateView(view));
    }

    @DeleteMapping("/{tableId}/views/{viewId}")
    public Result<Void> deleteView(@PathVariable Long tableId,
                                   @PathVariable Long viewId,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        smartTableService.deleteView(tableId, viewId);
        return Result.success(null);
    }

    @GetMapping("/{tableId}/records")
    public Result<List<SmartTableRecord>> getRecords(@PathVariable Long tableId,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        return Result.success(smartTableService.getRecordsByTableId(tableId));
    }

    @GetMapping("/{tableId}/records/{recordId}")
    public Result<SmartTableRecord> getRecord(@PathVariable Long tableId,
                                              @PathVariable Long recordId,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanViewTable(tableId, getUserId(userDetails));
        SmartTableRecord record = smartTableService.getRecordById(recordId);
        if (record == null || !tableId.equals(record.getTableId())) {
            return Result.error(404, "记录不存在");
        }
        return Result.success(record);
    }

    @PostMapping("/{tableId}/records")
    public Result<SmartTableRecord> createRecord(@PathVariable Long tableId,
                                                 @RequestBody Map<String, Object> data,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        permissionService.assertCanManageTable(tableId, userId);
        return Result.success(smartTableService.createRecord(tableId, data, userId));
    }

    @PutMapping("/{tableId}/records/{recordId}")
    public Result<SmartTableRecord> updateRecord(@PathVariable Long tableId,
                                                 @PathVariable Long recordId,
                                                 @RequestBody Map<String, Object> data,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        return Result.success(smartTableService.updateRecord(tableId, recordId, data));
    }

    @DeleteMapping("/{tableId}/records/{recordId}")
    public Result<Void> deleteRecord(@PathVariable Long tableId,
                                     @PathVariable Long recordId,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        smartTableService.deleteRecord(tableId, recordId);
        return Result.success(null);
    }

    @DeleteMapping("/{tableId}/records")
    public Result<Void> deleteRecords(@PathVariable Long tableId,
                                      @RequestBody List<Long> recordIds,
                                      @AuthenticationPrincipal UserDetails userDetails) {
        permissionService.assertCanManageTable(tableId, getUserId(userDetails));
        smartTableService.deleteRecords(tableId, recordIds);
        return Result.success(null);
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
