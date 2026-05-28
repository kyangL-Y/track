package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.QuoteItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 报价项 Mapper
 */
@Mapper
public interface QuoteItemMapper extends BaseMapper<QuoteItem> {
}
