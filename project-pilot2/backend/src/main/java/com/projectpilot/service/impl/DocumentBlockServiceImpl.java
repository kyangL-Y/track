package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.projectpilot.entity.DocumentBlock;
import com.projectpilot.mapper.DocumentBlockMapper;
import com.projectpilot.service.DocumentBlockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DocumentBlockServiceImpl extends ServiceImpl<DocumentBlockMapper, DocumentBlock> implements DocumentBlockService {

    private final DocumentBlockMapper documentBlockMapper;

    @Override
    public List<DocumentBlock> getDocumentBlocks(Long documentId) {
        // 获取所有块
        LambdaQueryWrapper<DocumentBlock> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentBlock::getDocumentId, documentId)
               .orderByAsc(DocumentBlock::getParentId, DocumentBlock::getPosition);

        List<DocumentBlock> allBlocks = documentBlockMapper.selectList(wrapper);

        // 构建树形结构
        return buildBlockTree(allBlocks);
    }

    @Override
    @Transactional
    public DocumentBlock createBlock(Long documentId, String type, Map<String, Object> content, Long parentId, Integer position) {
        DocumentBlock block = new DocumentBlock();
        block.setDocumentId(documentId);
        block.setType(type);
        block.setContent(content);
        block.setParentId(parentId);

        // 如果没有指定位置，放到最后
        if (position == null) {
            position = documentBlockMapper.getMaxPosition(documentId, parentId);
            if (position == null) position = 0;
            else position += 1;
        } else {
            // 如果指定了位置，需要更新后续块的位置
            LambdaUpdateWrapper<DocumentBlock> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(DocumentBlock::getDocumentId, documentId)
                        .eq(DocumentBlock::getParentId, parentId)
                        .ge(DocumentBlock::getPosition, position)
                        .setSql("position = position + 1");
            documentBlockMapper.update(null, updateWrapper);
        }

        block.setPosition(position);
        block.setAttributes(new HashMap<>()); // 初始化空属性

        documentBlockMapper.insert(block);

        // 重新查询返回完整信息
        return documentBlockMapper.selectById(block.getId());
    }

    @Override
    public boolean updateBlockContent(Long blockId, Map<String, Object> content) {
        LambdaUpdateWrapper<DocumentBlock> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(DocumentBlock::getId, blockId)
               .set(DocumentBlock::getContent, content);

        return documentBlockMapper.update(null, wrapper) > 0;
    }

    @Override
    @Transactional
    public boolean moveBlock(Long blockId, Long newParentId, Integer newPosition) {
        DocumentBlock block = documentBlockMapper.selectById(blockId);
        if (block == null) return false;

        Long oldParentId = block.getParentId();
        Integer oldPosition = block.getPosition();

        // 如果没有改变，直接返回
        if (Objects.equals(oldParentId, newParentId) && Objects.equals(oldPosition, newPosition)) {
            return true;
        }

        // 从原位置移除，更新后续块位置
        LambdaUpdateWrapper<DocumentBlock> removeWrapper = new LambdaUpdateWrapper<>();
        removeWrapper.eq(DocumentBlock::getDocumentId, block.getDocumentId())
                    .eq(DocumentBlock::getParentId, oldParentId)
                    .gt(DocumentBlock::getPosition, oldPosition)
                    .setSql("position = position - 1");
        documentBlockMapper.update(null, removeWrapper);

        // 在新位置插入，更新后续块位置
        if (newPosition != null) {
            LambdaUpdateWrapper<DocumentBlock> insertWrapper = new LambdaUpdateWrapper<>();
            insertWrapper.eq(DocumentBlock::getDocumentId, block.getDocumentId())
                        .eq(DocumentBlock::getParentId, newParentId)
                        .ge(DocumentBlock::getPosition, newPosition)
                        .setSql("position = position + 1");
            documentBlockMapper.update(null, insertWrapper);
        } else {
            newPosition = documentBlockMapper.getMaxPosition(block.getDocumentId(), newParentId);
            if (newPosition == null) newPosition = 0;
            else newPosition += 1;
        }

        // 更新块本身
        LambdaUpdateWrapper<DocumentBlock> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(DocumentBlock::getId, blockId)
                    .set(DocumentBlock::getParentId, newParentId)
                    .set(DocumentBlock::getPosition, newPosition);

        return documentBlockMapper.update(null, updateWrapper) > 0;
    }

    @Override
    @Transactional
    public boolean deleteBlock(Long blockId) {
        DocumentBlock block = documentBlockMapper.selectById(blockId);
        if (block == null) return false;

        // 递归删除子块
        List<DocumentBlock> childBlocks = getChildBlocks(blockId);
        for (DocumentBlock child : childBlocks) {
            deleteBlock(child.getId());
        }

        // 更新后续块位置
        LambdaUpdateWrapper<DocumentBlock> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(DocumentBlock::getDocumentId, block.getDocumentId())
                    .eq(DocumentBlock::getParentId, block.getParentId())
                    .gt(DocumentBlock::getPosition, block.getPosition())
                    .setSql("position = position - 1");
        documentBlockMapper.update(null, updateWrapper);

        // 软删除块
        return documentBlockMapper.deleteById(blockId) > 0;
    }

    @Override
    @Transactional
    public DocumentBlock duplicateBlock(Long blockId, Long targetDocumentId) {
        DocumentBlock sourceBlock = documentBlockMapper.selectById(blockId);
        if (sourceBlock == null) return null;

        // 创建副本
        DocumentBlock newBlock = new DocumentBlock();
        newBlock.setDocumentId(targetDocumentId);
        newBlock.setType(sourceBlock.getType());
        newBlock.setContent(sourceBlock.getContent());
        newBlock.setParentId(sourceBlock.getParentId());
        newBlock.setAttributes(sourceBlock.getAttributes());

        // 计算新位置
        Integer position = documentBlockMapper.getMaxPosition(targetDocumentId, sourceBlock.getParentId());
        if (position == null) position = 0;
        else position += 1;
        newBlock.setPosition(position);

        documentBlockMapper.insert(newBlock);

        // 复制子块
        List<DocumentBlock> childBlocks = getChildBlocks(blockId);
        for (DocumentBlock child : childBlocks) {
            duplicateBlock(child.getId(), targetDocumentId);
        }

        return newBlock;
    }

    @Override
    public List<DocumentBlock> getChildBlocks(Long parentId) {
        LambdaQueryWrapper<DocumentBlock> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentBlock::getParentId, parentId)
               .orderByAsc(DocumentBlock::getPosition);

        return documentBlockMapper.selectList(wrapper);
    }

    @Override
    public List<DocumentBlock> buildBlockTree(List<DocumentBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) return new ArrayList<>();

        // 按父ID分组
        Map<Long, List<DocumentBlock>> parentMap = blocks.stream()
                .filter(block -> block.getParentId() != null)
                .collect(Collectors.groupingBy(DocumentBlock::getParentId));

        // 获取根块
        List<DocumentBlock> rootBlocks = blocks.stream()
                .filter(block -> block.getParentId() == null)
                .collect(Collectors.toList());

        // 递归构建树
        for (DocumentBlock root : rootBlocks) {
            buildChildren(root, parentMap);
        }

        return rootBlocks;
    }

    private void buildChildren(DocumentBlock parent, Map<Long, List<DocumentBlock>> parentMap) {
        List<DocumentBlock> children = parentMap.get(parent.getId());
        if (children != null && !children.isEmpty()) {
            // 这里可以设置一个children字段，或者直接在content中包含
            // 为了简化，我们暂时不在实体中添加children字段
            for (DocumentBlock child : children) {
                buildChildren(child, parentMap);
            }
        }
    }
}