package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.BaseHubRecordCommentRead;
import org.apache.ibatis.annotations.Mapper;

/**
 * BaseHub 评论已读关系 Mapper。
 */
@Mapper
public interface BaseHubRecordCommentReadMapper extends BaseMapper<BaseHubRecordCommentRead> {
}
