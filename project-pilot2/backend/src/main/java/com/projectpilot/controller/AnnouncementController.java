package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.AnnouncementService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
@Tag(name = "公告(用户)", description = "用户查看公告与阅读回执")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    @GetMapping("/active")
    public Result<?> getActive(@AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(announcementService.getActiveForUser(userId));
    }

    @GetMapping("/{id}")
    public Result<?> detail(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(announcementService.getActiveDetailForUser(id, userId));
    }

    @PostMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable Long id, @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        announcementService.markRead(id, userId);
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new RuntimeException("无法获取用户ID");
    }
}
