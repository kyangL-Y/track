package com.projectpilot.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.dto.ClientCommunicationDTO;
import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.service.ClientCommunicationService;
import com.projectpilot.service.ClientService;
import com.projectpilot.vo.ClientCommunicationVO;
import com.projectpilot.vo.ClientDetailVO;
import com.projectpilot.vo.ClientInsightVO;
import com.projectpilot.vo.ClientVO;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 客户管理 Controller
 * 借鉴 Krayin CRM 的 PersonController
 *
 * API 路径设计:
 * GET    /api/clients          - 获取客户列表
 * POST   /api/clients          - 创建客户
 * GET    /api/clients/{id}     - 获取客户详情
 * PUT    /api/clients/{id}     - 更新客户
 * DELETE /api/clients/{id}     - 删除客户
 * GET    /api/clients/{id}/insights - 获取客户洞察 (商业化差异功能)
 */
@Slf4j
@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
@Tag(name = "客户管理", description = "客户信息 CRUD、搜索、导入导出")
public class ClientController {

    private final ClientService clientService;
    private final ClientCommunicationService clientCommunicationService;
    
    /**
     * 获取客户列表 (分页)
     * 对应 Krayin 的 PersonController::index()
     */
    @GetMapping
    public Result<Page<ClientVO>> list(
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String keyword,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        Page<Client> clientPage = clientService.getClientList(page, size, keyword, currentUserId);
        
        // 转换为 VO
        Page<ClientVO> voPage = new Page<>(page, size, clientPage.getTotal());
        List<ClientVO> voList = clientPage.getRecords().stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        voPage.setRecords(voList);
        
        return Result.success(voPage);
    }
    
    /**
     * 创建客户
     * 对应 Krayin 的 PersonController::store()
     */
    @PostMapping
    public Result<ClientVO> create(
        @RequestBody @Validated ClientDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        Client client = clientService.createClient(dto, currentUserId);
        return Result.success(convertToVO(client));
    }
    
    /**
     * 获取客户详情
     * 对应 Krayin 的 PersonController::show()
     */
    @GetMapping("/{id}")
    public Result<ClientDetailVO> detail(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        ClientDetailVO detail = clientService.getClientDetail(id, currentUserId);
        return Result.success(detail);
    }
    
    /**
     * 更新客户
     * 对应 Krayin 的 PersonController::update()
     */
    @PutMapping("/{id}")
    public Result<ClientVO> update(
        @PathVariable Long id,
        @RequestBody @Validated ClientDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        Client client = clientService.updateClient(id, dto, currentUserId);
        return Result.success(convertToVO(client));
    }
    
    /**
     * 删除客户
     * 对应 Krayin 的 PersonController::destroy()
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        boolean success = clientService.deleteClient(id, currentUserId);
        return success ? Result.success() : Result.error("删除失败");
    }
    
    /**
     * 获取客户洞察 (商业化差异功能)
     * AI 分析客户历史数据，生成个性化洞察
     */
    @GetMapping("/{id}/insights")
    public Result<ClientInsightVO> insights(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        ClientInsightVO insights = clientService.getClientInsights(id, currentUserId);
        return Result.success(insights);
    }
    
    /**
     * 更新客户健康分 (商业化差异功能)
     */
    @PostMapping("/{id}/update-health-score")
    public Result<Void> updateHealthScore(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        clientService.updateHealthScore(id, currentUserId);
        return Result.success();
    }
    
    /**
     * 根据标签搜索客户
     * 对应 Krayin 的标签筛选功能
     */
    @GetMapping("/search-by-tags")
    public Result<List<ClientVO>> searchByTags(
        @RequestParam List<String> tags,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        List<Client> clients = clientService.searchByTags(tags, currentUserId);
        List<ClientVO> voList = clients.stream()
            .map(this::convertToVO)
            .collect(Collectors.toList());
        return Result.success(voList);
    }
    
    /**
     * 获取客户活动记录
     * 对应 Krayin 的 Person::activities() 关联
     */
    @GetMapping("/{id}/activities")
    public Result<List<Object>> activities(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        List<Object> activities = clientService.getClientActivities(id, currentUserId);
        return Result.success(activities);
    }
    
    // ========== 客户沟通记录接口 ==========

    /**
     * 获取客户沟通记录列表 (分页)
     */
    @GetMapping("/{id}/communications")
    public Result<Page<ClientCommunicationVO>> listCommunications(
        @PathVariable Long id,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        return Result.success(clientCommunicationService.listByClientId(id, page, size, currentUserId));
    }

    /**
     * 创建客户沟通记录
     */
    @PostMapping("/{id}/communications")
    public Result<ClientCommunicationVO> createCommunication(
        @PathVariable Long id,
        @RequestBody @Validated ClientCommunicationDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        return Result.success(clientCommunicationService.create(id, dto, currentUserId));
    }

    /**
     * 更新客户沟通记录
     */
    @PutMapping("/{id}/communications/{commId}")
    public Result<ClientCommunicationVO> updateCommunication(
        @PathVariable Long id,
        @PathVariable Long commId,
        @RequestBody @Validated ClientCommunicationDTO dto,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        return Result.success(clientCommunicationService.update(id, commId, dto, currentUserId));
    }

    /**
     * 删除客户沟通记录
     */
    @DeleteMapping("/{id}/communications/{commId}")
    public Result<Void> deleteCommunication(
        @PathVariable Long id,
        @PathVariable Long commId,
        @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long currentUserId = getUserId(userDetails);
        clientCommunicationService.delete(commId, currentUserId);
        return Result.success();
    }

    // ========== 私有辅助方法 ==========
    
    private ClientVO convertToVO(Client client) {
        ClientVO vo = new ClientVO();
        BeanUtils.copyProperties(client, vo);
        
        // 解析 JSON 字段
        if (client.getEmails() != null) {
            vo.setEmailList(com.alibaba.fastjson2.JSON.parseArray(
                client.getEmails(), String.class));
        }
        if (client.getContactNumbers() != null) {
            vo.setContactNumberList(com.alibaba.fastjson2.JSON.parseArray(
                client.getContactNumbers(), String.class));
        }
        if (client.getTags() != null) {
            vo.setTags(com.alibaba.fastjson2.JSON.parseArray(
                client.getTags(), String.class));
        }
        
        return vo;
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
