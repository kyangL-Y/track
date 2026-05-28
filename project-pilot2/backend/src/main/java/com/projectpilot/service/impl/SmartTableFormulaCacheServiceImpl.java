package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.SmartTableFormulaCache;
import com.projectpilot.mapper.SmartTableFormulaCacheMapper;
import com.projectpilot.service.SmartTableFormulaCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmartTableFormulaCacheServiceImpl extends ServiceImpl<SmartTableFormulaCacheMapper, SmartTableFormulaCache> implements SmartTableFormulaCacheService {

    private final SmartTableFormulaCacheMapper cacheMapper;
    private final ScriptEngine engine = new ScriptEngineManager().getEngineByName("js");

    @Override
    public void cacheFormulaResult(Long tableId, Long recordId, Long fieldId, String formula, Object result, String errorMessage) {
        SmartTableFormulaCache cache = cacheMapper.selectByCacheKey(tableId, recordId, fieldId);

        if (cache == null) {
            cache = new SmartTableFormulaCache();
            cache.setTableId(tableId);
            cache.setRecordId(recordId);
            cache.setFieldId(fieldId);
        }

        cache.setFormula(formula);
        cache.setResult(result);
        cache.setErrorMessage(errorMessage);

        if (cache.getId() == null) {
            cacheMapper.insert(cache);
        } else {
            cacheMapper.updateById(cache);
        }
    }

    @Override
    public SmartTableFormulaCache getCachedResult(Long tableId, Long recordId, Long fieldId) {
        return cacheMapper.selectByCacheKey(tableId, recordId, fieldId);
    }

    @Override
    public void clearRecordCache(Long tableId, Long recordId) {
        LambdaQueryWrapper<SmartTableFormulaCache> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableFormulaCache::getTableId, tableId)
               .eq(SmartTableFormulaCache::getRecordId, recordId);

        cacheMapper.delete(wrapper);
    }

    @Override
    public void clearFieldCache(Long tableId, Long fieldId) {
        LambdaQueryWrapper<SmartTableFormulaCache> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartTableFormulaCache::getTableId, tableId)
               .eq(SmartTableFormulaCache::getFieldId, fieldId);

        cacheMapper.delete(wrapper);
    }

    @Override
    public Map<Long, Object> getRecordFormulaResults(Long tableId, Long recordId) {
        List<SmartTableFormulaCache> caches = cacheMapper.selectByTableAndRecord(tableId, recordId);

        return caches.stream()
                .filter(cache -> cache.getErrorMessage() == null)
                .collect(Collectors.toMap(
                    SmartTableFormulaCache::getFieldId,
                    SmartTableFormulaCache::getResult
                ));
    }

    @Override
    public Object calculateFormula(String formula, Map<String, Object> recordData) {
        try {
            // 将字段值替换到公式中
            String processedFormula = formula;

            // 处理字段引用 {field_name}
            for (Map.Entry<String, Object> entry : recordData.entrySet()) {
                String placeholder = "{" + entry.getKey() + "}";
                Object value = entry.getValue();

                if (value instanceof Number) {
                    processedFormula = processedFormula.replace(placeholder, value.toString());
                } else {
                    // 字符串需要加引号
                    processedFormula = processedFormula.replace(placeholder, "'" + value + "'");
                }
            }

            // 处理特殊函数
            processedFormula = processedFormula.replace("SUM(", "Math.sum(");
            processedFormula = processedFormula.replace("AVG(", "Math.avg(");
            processedFormula = processedFormula.replace("COUNT(", "Math.count(");
            processedFormula = processedFormula.replace("MAX(", "Math.max(");
            processedFormula = processedFormula.replace("MIN(", "Math.min(");

            // 执行计算
            Object result = engine.eval(processedFormula);

            // 处理结果类型
            if (result instanceof Number) {
                return new BigDecimal(result.toString());
            }

            return result;
        } catch (Exception e) {
            log.error("公式计算失败: {}", formula, e);
            return null;
        }
    }
}