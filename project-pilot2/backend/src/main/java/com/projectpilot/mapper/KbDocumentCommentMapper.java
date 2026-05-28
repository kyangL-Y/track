package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbDocumentComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档评论 Mapper
 */
@Mapper
public interface KbDocumentCommentMapper extends BaseMapper<KbDocumentComment> {
}
