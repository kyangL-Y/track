package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubField;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.entity.BaseHubRecord;
import com.projectpilot.entity.BaseHubRecordComment;
import com.projectpilot.entity.BaseHubTable;
import com.projectpilot.entity.BaseHubView;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.BaseHubService;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.util.List;
import java.util.Map;

/**
 * BaseHub 平台控制器。
 */
@RestController
@RequestMapping("/api/basehub")
@RequiredArgsConstructor
@Tag(name = "BaseHub", description = "新一代智能表格工作区")
public class BaseHubController {

    private final BaseHubService baseHubService;

    @GetMapping("/bases")
    public Result<List<BaseHubBase>> listBases(@AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listBases(getUserId(userDetails)));
    }

    @PostMapping("/bases")
    public Result<BaseHubBase> createBase(@RequestBody BaseHubBase payload,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.createBase(payload, getUserId(userDetails)));
    }

    @GetMapping("/bases/{baseId}")
    public Result<Map<String, Object>> getBaseWorkspace(@PathVariable Long baseId,
                                                        @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.getBaseWorkspace(baseId, getUserId(userDetails)));
    }

    @GetMapping("/bases/{baseId}/members")
    public Result<List<BaseHubMemberVO>> listMembers(@PathVariable Long baseId,
                                                     @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listMembers(baseId, getUserId(userDetails)));
    }

    @GetMapping("/bases/{baseId}/invite-candidates")
    public Result<List<BaseHubInviteCandidateVO>> searchInviteCandidates(@PathVariable Long baseId,
                                                                         @RequestParam(required = false) String keyword,
                                                                         @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.searchInviteCandidates(baseId, keyword, getUserId(userDetails)));
    }

    @PostMapping("/bases/{baseId}/members")
    public Result<BaseHubMember> addMember(@PathVariable Long baseId,
                                           @RequestBody Map<String, Object> payload,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.addMember(baseId, payload, getUserId(userDetails)));
    }

    @PutMapping("/bases/{baseId}/members/{memberId}")
    public Result<BaseHubMember> updateMemberRole(@PathVariable Long baseId,
                                                  @PathVariable Long memberId,
                                                  @RequestBody Map<String, Object> payload,
                                                  @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.updateMemberRole(baseId, memberId, payload, getUserId(userDetails)));
    }

    @DeleteMapping("/bases/{baseId}/members/{memberId}")
    public Result<Void> removeMember(@PathVariable Long baseId,
                                     @PathVariable Long memberId,
                                     @AuthenticationPrincipal UserDetails userDetails) {
        baseHubService.removeMember(baseId, memberId, getUserId(userDetails));
        return Result.success();
    }

    @GetMapping("/bases/{baseId}/tables")
    public Result<List<BaseHubTable>> listTables(@PathVariable Long baseId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listTables(baseId, getUserId(userDetails)));
    }

    @PostMapping("/bases/{baseId}/tables")
    public Result<BaseHubTable> createTable(@PathVariable Long baseId,
                                            @RequestBody BaseHubTable payload,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.createTable(baseId, payload, getUserId(userDetails)));
    }

    @GetMapping("/tables/{tableId}/workspace")
    public Result<Map<String, Object>> getTableWorkspace(@PathVariable Long tableId,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.getTableWorkspace(tableId, getUserId(userDetails)));
    }

    @GetMapping("/tables/{tableId}/fields")
    public Result<List<BaseHubField>> listFields(@PathVariable Long tableId,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listFields(tableId, getUserId(userDetails)));
    }

    @PostMapping("/tables/{tableId}/fields")
    public Result<BaseHubField> createField(@PathVariable Long tableId,
                                            @RequestBody BaseHubField payload,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.createField(tableId, payload, getUserId(userDetails)));
    }

    @PutMapping("/tables/{tableId}/fields/{fieldId}")
    public Result<BaseHubField> updateField(@PathVariable Long tableId,
                                            @PathVariable Long fieldId,
                                            @RequestBody BaseHubField payload,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.updateField(tableId, fieldId, payload, getUserId(userDetails)));
    }

    @DeleteMapping("/tables/{tableId}/fields/{fieldId}")
    public Result<Void> deleteField(@PathVariable Long tableId,
                                    @PathVariable Long fieldId,
                                    @AuthenticationPrincipal UserDetails userDetails) {
        baseHubService.deleteField(tableId, fieldId, getUserId(userDetails));
        return Result.success();
    }

    @PostMapping("/tables/{tableId}/fields/reorder")
    public Result<List<BaseHubField>> reorderFields(@PathVariable Long tableId,
                                                    @RequestBody Map<String, Object> payload,
                                                    @AuthenticationPrincipal UserDetails userDetails) {
        Object fieldIds = payload == null ? null : payload.get("fieldIds");
        List<Long> ids = fieldIds instanceof List<?> entries
                ? entries.stream().map(this::asLong).filter(java.util.Objects::nonNull).toList()
                : List.of();
        return Result.success(baseHubService.reorderFields(tableId, ids, getUserId(userDetails)));
    }

    @GetMapping("/tables/{tableId}/records")
    public Result<List<BaseHubRecord>> listRecords(@PathVariable Long tableId,
                                                   @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listRecords(tableId, getUserId(userDetails)));
    }

    @PostMapping("/tables/{tableId}/records")
    public Result<BaseHubRecord> createRecord(@PathVariable Long tableId,
                                              @RequestBody Map<String, Object> payload,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.createRecord(tableId, payload, getUserId(userDetails)));
    }

    @PutMapping("/tables/{tableId}/records/{recordId}")
    public Result<BaseHubRecord> updateRecord(@PathVariable Long tableId,
                                              @PathVariable Long recordId,
                                              @RequestBody Map<String, Object> payload,
                                              @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.updateRecord(tableId, recordId, payload, getUserId(userDetails)));
    }

    @PostMapping("/tables/{tableId}/records/batch-update")
    public Result<List<BaseHubRecord>> batchUpdateRecords(@PathVariable Long tableId,
                                                          @RequestBody Map<String, Object> payload,
                                                          @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.batchUpdateRecords(tableId, payload, getUserId(userDetails)));
    }

    @PostMapping("/tables/{tableId}/records/batch-delete")
    public Result<Void> batchDeleteRecords(@PathVariable Long tableId,
                                           @RequestBody Map<String, Object> payload,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        Object recordIds = payload == null ? null : payload.get("recordIds");
        List<Long> ids = recordIds instanceof List<?> entries
                ? entries.stream().map(this::asLong).filter(java.util.Objects::nonNull).toList()
                : List.of();
        baseHubService.batchDeleteRecords(tableId, ids, getUserId(userDetails));
        return Result.success();
    }

    @GetMapping("/tables/{tableId}/records/{recordId}/comments")
    public Result<List<BaseHubRecordComment>> listRecordComments(@PathVariable Long tableId,
                                                                 @PathVariable Long recordId,
                                                                 @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.listRecordComments(tableId, recordId, getUserId(userDetails)));
    }

    @GetMapping("/tables/{tableId}/comment-summary")
    public Result<Map<Long, Map<String, Object>>> getCommentSummary(@PathVariable Long tableId,
                                                                    @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.getCommentSummary(tableId, getUserId(userDetails)));
    }

    @PostMapping("/tables/{tableId}/records/{recordId}/comments")
    public Result<BaseHubRecordComment> addRecordComment(@PathVariable Long tableId,
                                                         @PathVariable Long recordId,
                                                         @RequestBody Map<String, Object> payload,
                                                         @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.addRecordComment(tableId, recordId, payload, getUserId(userDetails)));
    }

    @PostMapping("/comments/{commentId}/reply")
    public Result<BaseHubRecordComment> replyRecordComment(@PathVariable Long commentId,
                                                           @RequestBody Map<String, Object> payload,
                                                           @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.replyRecordComment(commentId, payload, getUserId(userDetails)));
    }

    @DeleteMapping("/comments/{commentId}")
    public Result<Void> deleteRecordComment(@PathVariable Long commentId,
                                            @AuthenticationPrincipal UserDetails userDetails) {
        baseHubService.deleteRecordComment(commentId, getUserId(userDetails));
        return Result.success();
    }

    @PostMapping("/tables/{tableId}/views")
    public Result<BaseHubView> createView(@PathVariable Long tableId,
                                          @RequestBody BaseHubView payload,
                                          @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.createView(tableId, payload, getUserId(userDetails)));
    }

    @PostMapping("/views/{viewId}/config")
    public Result<BaseHubView> updateViewConfig(@PathVariable Long viewId,
                                                @RequestBody Map<String, Object> payload,
                                                @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(baseHubService.updateViewConfig(viewId, payload, getUserId(userDetails)));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }

    private Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
