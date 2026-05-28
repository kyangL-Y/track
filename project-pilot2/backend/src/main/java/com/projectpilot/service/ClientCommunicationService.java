package com.projectpilot.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.ClientCommunicationDTO;
import com.projectpilot.vo.ClientCommunicationVO;

/**
 * 客户沟通记录服务接口
 */
public interface ClientCommunicationService {

    /**
     * 按客户ID分页查询沟通记录
     */
    Page<ClientCommunicationVO> listByClientId(Long clientId, int page, int size, Long userId);

    /**
     * 创建沟通记录
     */
    ClientCommunicationVO create(Long clientId, ClientCommunicationDTO dto, Long userId);

    /**
     * 更新沟通记录
     */
    ClientCommunicationVO update(Long clientId, Long commId, ClientCommunicationDTO dto, Long userId);

    /**
     * 删除沟通记录（逻辑删除）
     */
    boolean delete(Long commId, Long userId);
}
