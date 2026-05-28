package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.DocumentBlock;
import com.projectpilot.service.DocumentBlockService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents/blocks")
@RequiredArgsConstructor
public class DocumentBlockController {

    private final DocumentBlockService documentBlockService;

    /**
     * 获取文档的所有块
     */
    @GetMapping("/document/{documentId}")
    public Result<List<DocumentBlock>> getDocumentBlocks(@PathVariable Long documentId) {
        List<DocumentBlock> blocks = documentBlockService.getDocumentBlocks(documentId);
        return Result.success(blocks);
    }

    /**
     * 创建新块
     */
    @PostMapping
    public Result<DocumentBlock> createBlock(@RequestBody Map<String, Object> request) {
        Long documentId = Long.valueOf(request.get("documentId").toString());
        String type = (String) request.get("type");
        @SuppressWarnings("unchecked")
        Map<String, Object> content = (Map<String, Object>) request.get("content");
        Long parentId = request.get("parentId") != null ? Long.valueOf(request.get("parentId").toString()) : null;
        Integer position = request.get("position") != null ? (Integer) request.get("position") : null;

        DocumentBlock block = documentBlockService.createBlock(documentId, type, content, parentId, position);
        return Result.success(block);
    }

    /**
     * 更新块内容
     */
    @PutMapping("/{blockId}/content")
    public Result<?> updateBlockContent(@PathVariable Long blockId, @RequestBody Map<String, Object> content) {
        boolean success = documentBlockService.updateBlockContent(blockId, content);
        return success ? Result.success() : Result.error("更新失败");
    }

    /**
     * 移动块
     */
    @PutMapping("/{blockId}/move")
    public Result<?> moveBlock(@PathVariable Long blockId, @RequestBody Map<String, Object> request) {
        Long newParentId = request.get("newParentId") != null ? Long.valueOf(request.get("newParentId").toString()) : null;
        Integer newPosition = request.get("newPosition") != null ? (Integer) request.get("newPosition") : null;

        boolean success = documentBlockService.moveBlock(blockId, newParentId, newPosition);
        return success ? Result.success() : Result.error("移动失败");
    }

    /**
     * 删除块
     */
    @DeleteMapping("/{blockId}")
    public Result<?> deleteBlock(@PathVariable Long blockId) {
        boolean success = documentBlockService.deleteBlock(blockId);
        return success ? Result.success() : Result.error("删除失败");
    }

    /**
     * 复制块
     */
    @PostMapping("/{blockId}/duplicate")
    public Result<DocumentBlock> duplicateBlock(@PathVariable Long blockId, @RequestBody Map<String, Object> request) {
        Long targetDocumentId = Long.valueOf(request.get("targetDocumentId").toString());
        DocumentBlock newBlock = documentBlockService.duplicateBlock(blockId, targetDocumentId);
        return Result.success(newBlock);
    }

    /**
     * 获取块的子块
     */
    @GetMapping("/{blockId}/children")
    public Result<List<DocumentBlock>> getChildBlocks(@PathVariable Long blockId) {
        List<DocumentBlock> children = documentBlockService.getChildBlocks(blockId);
        return Result.success(children);
    }
}