package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.security.CustomUserDetails;
import com.projectpilot.service.BannerService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/banners")
@RequiredArgsConstructor
@Tag(name = "横幅(用户)", description = "用户查看有效横幅与关闭操作")
public class BannerController {

    private final BannerService bannerService;

    @GetMapping("/active")
    public Result<?> getActive(
            @RequestParam(required = false, defaultValue = "TOP") String position,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        Long userId = userDetails == null ? null : userDetails.getUserId();
        return Result.success(bannerService.getActiveForUser(userId, position));
    }

    @PostMapping("/{id}/dismiss")
    public Result<Void> dismiss(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails userDetails) {
        if (userDetails == null) {
            throw new BusinessException("请先登录后再关闭横幅");
        }
        Long userId = userDetails.getUserId();
        bannerService.dismiss(id, userId);
        return Result.success();
    }
}
