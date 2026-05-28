package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.common.Result;
import com.projectpilot.common.ResultCode;
import com.projectpilot.entity.Attachment;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.AttachmentMapper;
import com.projectpilot.service.CosService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
@Tag(name = "文件管理", description = "文件上传与访问")
public class FileController {

    private final CosService cosService;
    private final AttachmentMapper attachmentMapper;

    @PostMapping("/upload")
    public Result<List<Attachment>> upload(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam(defaultValue = "general") String entityType,
            @RequestParam(defaultValue = "0") Long entityId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        List<Attachment> result = new ArrayList<>();
        for (MultipartFile file : files) {
            String key = cosService.uploadFile(file);
            Attachment att = new Attachment();
            att.setFileName(file.getOriginalFilename());
            att.setCosKey(key);
            att.setFileSize(file.getSize());
            att.setContentType(file.getContentType());
            att.setEntityType(entityType);
            att.setEntityId(entityId);
            att.setUploadUserId(userId);
            attachmentMapper.insert(att);
            result.add(att);
        }
        return Result.success(result);
    }
    @GetMapping
    public Result<List<Attachment>> list(
            @RequestParam String entityType,
            @RequestParam Long entityId) {
        LambdaQueryWrapper<Attachment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Attachment::getEntityType, entityType)
               .eq(Attachment::getEntityId, entityId)
               .orderByDesc(Attachment::getCreatedAt);
        return Result.success(attachmentMapper.selectList(wrapper));
    }

    @GetMapping("/{id}/download-url")
    public Result<String> getDownloadUrl(@PathVariable Long id) {
        Attachment att = attachmentMapper.selectById(id);
        if (att == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return Result.success(cosService.getDownloadUrl(att.getCosKey()));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Attachment att = attachmentMapper.selectById(id);
        if (att == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        cosService.deleteFile(att.getCosKey());
        attachmentMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/{id}/info")
    public Result<Map<String, Object>> info(@PathVariable Long id) {
        Attachment att = attachmentMapper.selectById(id);
        if (att == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return Result.success(Map.of(
                "id", att.getId(),
                "fileName", att.getFileName(),
                "fileSize", att.getFileSize(),
                "contentType", att.getContentType() != null ? att.getContentType() : "",
                "downloadUrl", cosService.getDownloadUrl(att.getCosKey())
        ));
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails cud) {
            return cud.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
