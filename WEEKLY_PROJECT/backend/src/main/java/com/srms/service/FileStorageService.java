package com.srms.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    StoredFile store(MultipartFile file, String subFolder);
    Resource loadAsResource(String storedRelativePath);

    record StoredFile(String originalFileName, String storedFileName, String relativePath, String contentType, long fileSize) {}
}
