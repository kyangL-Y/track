package com.projectpilot.service;

import com.projectpilot.entity.SmartTableView;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface SmartTableViewService extends IService<SmartTableView> {

    /**
     * 创建视图
     */
    SmartTableView createView(Long tableId, String name, String type, Map<String, Object> config, Long createdBy);

    /**
     * 更新视图
     */
    boolean updateView(Long viewId, Map<String, Object> updates);

    /**
     * 删除视图
     */
    boolean deleteView(Long viewId);

    /**
     * 获取表的所有视图
     */
    List<SmartTableView> getTableViews(Long tableId);

    /**
     * 获取视图数据
     */
    Map<String, Object> getViewData(Long viewId, Map<String, Object> params);

    /**
     * 复制视图
     */
    SmartTableView duplicateView(Long viewId, String newName);

    /**
     * 应用过滤器
     */
    List<Map<String, Object>> applyFilters(Long viewId, String filters);

    /**
     * 转换视图类型
     */
    SmartTableView convertViewType(Long viewId, String newType, Map<String, Object> newConfig);
}