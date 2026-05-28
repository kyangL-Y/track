package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Quote;
import org.apache.ibatis.annotations.Mapper;

/**
 * 报价 Mapper
 */
@Mapper
public interface QuoteMapper extends BaseMapper<Quote> {
}
