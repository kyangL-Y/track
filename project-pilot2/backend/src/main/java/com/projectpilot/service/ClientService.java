package com.projectpilot.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.vo.ClientDetailVO;
import com.projectpilot.vo.ClientInsightVO;

import java.util.List;

/**
 * 客户服务接口 (借鉴 Krayin CRM 的 PersonRepository)
 */
public interface ClientService {
    
    /**
     * 获取客户列表 (分页)
     * 对应 Krayin 的 PersonRepository::all()
     */
    Page<Client> getClientList(int page, int size, String keyword, Long userId);
    
    /**
     * 根据ID获取客户
     * 对应 Krayin 的 PersonRepository::find($id)
     */
    Client getClientById(Long id, Long userId);
    
    /**
     * 创建客户
     * 对应 Krayin 的 PersonRepository::create($data)
     */
    Client createClient(ClientDTO dto, Long currentUserId);
    
    /**
     * 更新客户
     * 对应 Krayin 的 PersonRepository::update($data, $id)
     */
    Client updateClient(Long id, ClientDTO dto, Long currentUserId);
    
    /**
     * 删除客户 (软删除)
     * 对应 Krayin 的 PersonRepository::delete($id)
     */
    boolean deleteClient(Long id, Long currentUserId);
    
    /**
     * 获取客户详情 (包含关联项目)
     * 对应 Krayin 的 Person::leads() 关联
     */
    ClientDetailVO getClientDetail(Long id, Long userId);
    
    /**
     * 获取客户洞察 (AI 分析)
     * 商业化差异功能 - 基于历史项目分析客户偏好
     */
    ClientInsightVO getClientInsights(Long id, Long userId);
    
    /**
     * 更新客户健康分
     * 商业化差异功能
     */
    void updateHealthScore(Long id, Long userId);
    
    /**
     * 学习客户偏好
     * 商业化差异功能 - 从项目历史中学习
     */
    void learnClientPreferences(Long clientId, Long projectId);
    
    /**
     * 根据标签搜索客户
     * 对应 Krayin 的 Person::tags() 关联
     */
    List<Client> searchByTags(List<String> tags, Long userId);
    
    /**
     * 获取客户的活动记录
     * 对应 Krayin 的 Person::activities() 关联
     */
    List<Object> getClientActivities(Long id, Long userId);
}
