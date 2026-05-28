package com.projectpilot.service;

import com.projectpilot.entity.SmartTableFormulaCache;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;
import java.util.Map;

public interface SmartTableFormulaCacheService extends IService<SmartTableFormulaCache> {

    /**
     * 缓存公式计算结果
     */
    void cacheFormulaResult(Long tableId, Long recordId, Long fieldId, String formula, Object result, String errorMessage);

    /**
     * 获取缓存的公式结果
     */
    SmartTableFormulaCache getCachedResult(Long tableId, Long recordId, Long fieldId);

    /**
     * 清除记录的所有公式缓存
     */
    void clearRecordCache(Long tableId, Long recordId);

    /**
     * 清除字段的所有公式缓存
     */
    void clearFieldCache(Long tableId, Long fieldId);

    /**
     * 批量获取记录的公式缓存
     */
    Map<Long, Object> getRecordFormulaResults(Long tableId, Long recordId);

    /**
     * 计算公式
     */
    Object calculateFormula(String formula, Map<String, Object> recordData);
}