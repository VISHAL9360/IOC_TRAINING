package com.srms.service.impl;

import com.srms.exception.BusinessRuleException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "png", "jpg", "jpeg", "gif", "webp",
            "txt", "log", "csv", "json", "doc", "docx", "xls", "xlsx", "zip"
    );

    private final Path rootLocation;

    public FileStorageServiceImpl(@Value("${app.storage.upload-dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public StoredFile store(MultipartFile file, String subFolder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BusinessRuleException("File exceeds maximum allowed size of 10 MB");
        }

        String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment";
        String cleanOriginal = StringUtils.cleanPath(Paths.get(rawName).getFileName().toString())
                .replaceAll("[^a-zA-Z0-9._-]", "_");
        if (cleanOriginal.isBlank()) {
            cleanOriginal = "attachment";
        }

        String extension = extractExtension(cleanOriginal);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessRuleException("File type '." + extension + "' is not permitted");
        }

        String storedFileName = UUID.randomUUID() + "_" + cleanOriginal;
        Path folderPath = rootLocation.resolve(subFolder).normalize();
        if (!folderPath.startsWith(rootLocation)) {
            throw new BusinessRuleException("Invalid storage path");
        }

        try {
            Files.createDirectories(folderPath);
            Path destination = folderPath.resolve(storedFileName).normalize();
            if (!destination.startsWith(folderPath)) {
                throw new BusinessRuleException("Invalid destination filename");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            String relativePath = subFolder + "/" + storedFileName;
            String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
            return new StoredFile(cleanOriginal, storedFileName, relativePath, contentType, file.getSize());
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded file", e);
        }
    }

    @Override
    public Resource loadAsResource(String storedRelativePath) {
        try {
            Path filePath = rootLocation.resolve(storedRelativePath).normalize();
            if (!filePath.startsWith(rootLocation)) {
                throw new BusinessRuleException("Invalid file path");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Attachment file not found on disk");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Attachment file not found");
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
