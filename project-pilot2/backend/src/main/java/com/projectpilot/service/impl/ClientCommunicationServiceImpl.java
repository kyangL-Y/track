package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.dto.ClientCommunicationDTO;
import com.projectpilot.entity.ClientCommunication;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.ClientCommunicationMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.ClientCommunicationService;
import com.projectpilot.vo.ClientCommunicationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 客户沟通记录服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientCommunicationServiceImpl implements ClientCommunicationService {

    private final ClientCommunicationMapper clientCommunicationMapper;
    private final UserMapper userMapper;
    private final ProjectMapper projectMapper;
    private final ClientService clientService;

    @Override
    public Page<ClientCommunicationVO> listByClientId(Long clientId, int page, int size, Long userId) {
        clientService.getClientById(clientId, userId);
        Page<ClientCommunication> pageObj = new Page<>(page, size);

        LambdaQueryWrapper<ClientCommunication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ClientCommunication::getClientId, clientId)
               .orderByDesc(ClientCommunication::getCommTime);

        Page<ClientCommunication> resultPage = clientCommunicationMapper.selectPage(pageObj, wrapper);

        // 转换为 VO 并填充关联名称
        Page<ClientCommunicationVO> voPage = new Page<>(page, size, resultPage.getTotal());
        List<ClientCommunication> records = resultPage.getRecords();

        if (records.isEmpty()) {
            voPage.setRecords(List.of());
            return voPage;
        }

        // 批量查询跟进人姓名
        Set<Long> userIds = records.stream()
                .map(ClientCommunication::getFollowUpUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, String> userNameMap = Map.of();
        if (!userIds.isEmpty()) {
            List<User> users = userMapper.selectBatchIds(userIds);
            userNameMap = users.stream()
                    .collect(Collectors.toMap(User::getId, User::getNickname, (a, b) -> a));
        }

        // 批量查询项目名称
        Set<Long> projectIds = records.stream()
                .map(ClientCommunication::getProjectId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Map<Long, String> projectNameMap = Map.of();
        if (!projectIds.isEmpty()) {
            List<Project> projects = projectMapper.selectBatchIds(projectIds);
            projectNameMap = projects.stream()
                    .collect(Collectors.toMap(Project::getId, Project::getName, (a, b) -> a));
        }

        Map<Long, String> finalUserNameMap = userNameMap;
        Map<Long, String> finalProjectNameMap = projectNameMap;

        List<ClientCommunicationVO> voList = records.stream()
                .map(comm -> convertToVO(comm, finalUserNameMap, finalProjectNameMap))
                .collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClientCommunicationVO create(Long clientId, ClientCommunicationDTO dto, Long userId) {
        clientService.getClientById(clientId, userId);
        ClientCommunication entity = new ClientCommunication();
        BeanUtils.copyProperties(dto, entity);
        entity.setClientId(clientId);

        clientCommunicationMapper.insert(entity);

        log.info("创建客户沟通记录: clientId={}, commId={}", clientId, entity.getId());
        return convertToVO(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClientCommunicationVO update(Long clientId, Long commId, ClientCommunicationDTO dto, Long userId) {
        clientService.getClientById(clientId, userId);
        ClientCommunication existing = clientCommunicationMapper.selectById(commId);
        if (existing == null || !existing.getClientId().equals(clientId)) {
            throw new RuntimeException("沟通记录不存在或不属于该客户");
        }

        BeanUtils.copyProperties(dto, existing);
        existing.setId(commId);
        existing.setClientId(clientId);

        clientCommunicationMapper.updateById(existing);

        log.info("更新客户沟通记录: clientId={}, commId={}", clientId, commId);
        return convertToVO(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long commId, Long userId) {
        ClientCommunication existing = clientCommunicationMapper.selectById(commId);
        if (existing == null) {
            return false;
        }
        clientService.getClientById(existing.getClientId(), userId);
        int result = clientCommunicationMapper.deleteById(commId);
        log.info("删除客户沟通记录: commId={}, result={}", commId, result);
        return result > 0;
    }

    // ========== 私有辅助方法 ==========

    private ClientCommunicationVO convertToVO(ClientCommunication entity) {
        return convertToVO(entity, Map.of(), Map.of());
    }

    private ClientCommunicationVO convertToVO(ClientCommunication entity,
                                               Map<Long, String> userNameMap,
                                               Map<Long, String> projectNameMap) {
        ClientCommunicationVO vo = new ClientCommunicationVO();
        BeanUtils.copyProperties(entity, vo);

        if (entity.getFollowUpUserId() != null) {
            vo.setFollowUpUserName(userNameMap.getOrDefault(entity.getFollowUpUserId(), null));
            // 如果批量映射中没有，单独查询
            if (vo.getFollowUpUserName() == null && userNameMap.isEmpty()) {
                User user = userMapper.selectById(entity.getFollowUpUserId());
                if (user != null) {
                    vo.setFollowUpUserName(user.getNickname());
                }
            }
        }

        if (entity.getProjectId() != null) {
            vo.setProjectName(projectNameMap.getOrDefault(entity.getProjectId(), null));
            // 如果批量映射中没有，单独查询
            if (vo.getProjectName() == null && projectNameMap.isEmpty()) {
                Project project = projectMapper.selectById(entity.getProjectId());
                if (project != null) {
                    vo.setProjectName(project.getName());
                }
            }
        }

        return vo;
    }
}
