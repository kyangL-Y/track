package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTableForm;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.SmartTableFormService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/smart-tables/{tableId}/forms")
@RequiredArgsConstructor
@Tag(name = "智能表格-表单", description = "表格表单收集")
public class SmartTableFormController {

    private final SmartTableFormService formService;

    @GetMapping
    public Result<List<SmartTableForm>> getForms(@PathVariable Long tableId,
                                                  @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(formService.getFormsByTableId(tableId, getUserId(userDetails)));
    }

    @PostMapping
    public Result<SmartTableForm> createForm(@PathVariable Long tableId,
                                             @RequestBody SmartTableForm form,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(formService.createForm(tableId, form, getUserId(userDetails)));
    }

    @PutMapping("/{formId}")
    public Result<SmartTableForm> updateForm(@PathVariable Long tableId,
                                             @PathVariable Long formId,
                                             @RequestBody SmartTableForm form,
                                             @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(formService.updateForm(tableId, formId, form, getUserId(userDetails)));
    }

    @DeleteMapping("/{formId}")
    public Result<Void> deleteForm(@PathVariable Long tableId,
                                   @PathVariable Long formId,
                                   @AuthenticationPrincipal UserDetails userDetails) {
        formService.deleteForm(tableId, formId, getUserId(userDetails));
        return Result.success(null);
    }

    @GetMapping("/{formId}/responses")
    public Result<List<SmartTableRecord>> getFormResponses(@PathVariable Long tableId,
                                                            @PathVariable Long formId,
                                                            @AuthenticationPrincipal UserDetails userDetails) {
        return Result.success(formService.getFormResponses(tableId, formId, getUserId(userDetails)));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
