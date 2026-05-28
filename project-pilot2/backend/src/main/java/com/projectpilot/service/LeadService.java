package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.Lead;

import java.util.List;

/**
 * 线索服务接口
 */
public interface LeadService {

    /**
     * 分页查询线索列表
     */
    IPage<Lead> getLeadList(Page<Lead> page, String search, Integer status,
                            Long leadPipelineId, Long leadStageId, Long userId);

    /**
     * 根据ID获取线索详情
     */
    Lead getLeadById(Long id, Long userId);

    /**
     * 创建线索
     */
    Lead createLead(Lead lead, Long userId);

    /**
     * 更新线索
     */
    Lead updateLead(Long id, Lead lead, Long userId);

    /**
     * 删除线索
     */
    void deleteLead(Long id, Long userId);

    /**
     * 批量删除线索
     */
    void deleteLeads(List<Long> ids, Long userId);

    /**
     * 转换线索状态
     */
    Lead convertLeadStatus(Long id, Integer status, String lostReason, Long userId);

    /**
     * 将线索转换为客户
     */
    Client convertLeadToClient(Long id, Long userId);
}
