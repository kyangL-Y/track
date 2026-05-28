package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.DocumentBlock;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DocumentBlockMapper extends BaseMapper<DocumentBlock> {

    @Select("SELECT * FROM document_blocks WHERE document_id = #{documentId} AND parent_id IS NULL ORDER BY position ASC")
    List<DocumentBlock> selectRootBlocks(@Param("documentId") Long documentId);

    @Select("SELECT * FROM document_blocks WHERE parent_id = #{parentId} ORDER BY position ASC")
    List<DocumentBlock> selectChildBlocks(@Param("parentId") Long parentId);

    @Select("SELECT MAX(position) FROM document_blocks WHERE document_id = #{documentId} AND parent_id = #{parentId}")
    Integer getMaxPosition(@Param("documentId") Long documentId, @Param("parentId") Long parentId);
}