package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.Quote;

import java.util.List;

/**
 * 报价服务接口
 */
public interface QuoteService {

    /**
     * 分页查询报价列表
     */
    IPage<Quote> getQuoteList(
            Page<Quote> page,
            String search,
            Long personId,
            Long clientId,
            String clientName,
            Long userId
    );

    /**
     * 根据ID获取报价详情
     */
    Quote getQuoteById(Long id, Long userId);

    /**
     * 创建报价
     */
    Quote createQuote(Quote quote, Long userId);

    /**
     * 更新报价
     */
    Quote updateQuote(Long id, Quote quote, Long userId);

    /**
     * 删除报价
     */
    void deleteQuote(Long id, Long userId);

    /**
     * 批量删除报价
     */
    void deleteQuotes(List<Long> ids, Long userId);

    /**
     * 将报价转换为项目
     */
    Project convertQuoteToProject(Long id, Long userId);
}
