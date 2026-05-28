package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Quote;
import com.projectpilot.service.QuoteService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 报价控制器
 */
@RestController
@RequestMapping("/api/quotes")
@RequiredArgsConstructor
@Tag(name = "报价管理", description = "报价单创建与管理")
public class QuoteController {

    private final QuoteService quoteService;

    /**
     * 分页查询报价列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long personId,
            @RequestParam(required = false) Long clientId,
            @RequestParam(required = false) String clientName,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Quote> pageParam = new Page<>(page, perPage);
        return Result.success(quoteService.getQuoteList(pageParam, search, personId, clientId, clientName, userId));
    }

    /**
     * 获取报价详情
     */
    @GetMapping("/{id}")
    public Result<Quote> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(quoteService.getQuoteById(id, userId));
    }

    /**
     * 创建报价
     */
    @PostMapping
    public Result<Quote> create(
            @RequestBody Quote quote,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(quoteService.createQuote(quote, userId));
    }

    /**
     * 更新报价
     */
    @PutMapping("/{id}")
    public Result<Quote> update(
            @PathVariable Long id,
            @RequestBody Quote quote,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(quoteService.updateQuote(id, quote, userId));
    }

    /**
     * 删除报价
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        quoteService.deleteQuote(id, userId);
        return Result.success();
    }

    /**
     * 批量删除报价
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        quoteService.deleteQuotes(ids, userId);
        return Result.success();
    }

    /**
     * 转换为项目
     */
    @PostMapping("/{id}/convert-to-project")
    public Result<Map<String, Object>> convertToProject(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Project project = quoteService.convertQuoteToProject(id, userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("projectId", project.getId());
        result.put("projectName", project.getName());
        return Result.success(result);
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
