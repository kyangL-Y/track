package com.projectpilot.service;

import org.springframework.web.multipart.MultipartFile;

public interface CosService {
    String uploadFile(MultipartFile file);
    String getDownloadUrl(String key);
    void deleteFile(String key);
}
