package com.projectpilot.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.projectpilot.entity.DocumentBlock;

import java.util.List;
import java.util.Map;

public interface DocumentBlockService extends IService<DocumentBlock> {

    /**
     * 获取文档的所有块（树形结构）
     */
    List<DocumentBlock> getDocumentBlocks(Long documentId);

    /**
     * 创建新块
     */
    DocumentBlock createBlock(Long documentId, String type, Map<String, Object> content, Long parentId, Integer position);

    /**
     * 更新块内容
     */
    boolean updateBlockContent(Long blockId, Map<String, Object> content);

    /**
     * 移动块位置
     */
    boolean moveBlock(Long blockId, Long newParentId, Integer newPosition);

    /**
     * 删除块（软删除）
     */
    boolean deleteBlock(Long blockId);

    /**
     * 复制块
     */
    DocumentBlock duplicateBlock(Long blockId, Long targetDocumentId);

    /**
     * 获取块的子块
     */
    List<DocumentBlock> getChildBlocks(Long parentId);

    /**
     * 构建块树
     */
    List<DocumentBlock> buildBlockTree(List<DocumentBlock> blocks);
}