package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.ProjectDraft;
import com.projectpilot.service.ProjectDraftService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/drafts")
@RequiredArgsConstructor
public class ProjectDraftController {

    private final ProjectDraftService projectDraftService;

    @PostMapping
    public Result<ProjectDraft> saveDraft(
            @RequestBody ProjectDraft draft,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectDraftService.saveDraft(draft, userId));
    }

    @GetMapping
    public Result<ProjectDraft> getDraft(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(projectDraftService.getLatestDraft(userId));
    }

    @DeleteMapping
    public Result<Void> deleteDraft(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        projectDraftService.deleteDraft(userId);
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
