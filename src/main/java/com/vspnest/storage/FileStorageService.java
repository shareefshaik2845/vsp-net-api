package com.vspnest.storage;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private final Path uploadDir = Paths.get("uploads");

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(uploadDir);
            log.info("Upload directory created at: {}", uploadDir.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Could not create upload directory: " + uploadDir.toAbsolutePath(), e);
        }
    }

    public String store(MultipartFile file, String subdirectory) {
        String originalName = file.getOriginalFilename();
        String extension = "";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf("."));
        }
        String uniqueName = UUID.randomUUID().toString() + extension;

        Path targetDir = subdirectory != null ? uploadDir.resolve(subdirectory) : uploadDir;
        try {
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(uniqueName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            log.info("Stored file: {} -> {}", originalName, targetPath);
        } catch (IOException e) {
            throw new RuntimeException("Could not store file: " + originalName + " - " + e.getMessage(), e);
        }

        String urlPath = "/uploads/";
        if (subdirectory != null) urlPath += subdirectory + "/";
        return urlPath + uniqueName;
    }

    public void delete(String url) {
        if (url == null || !url.startsWith("/uploads/")) return;
        String relativePath = url.substring("/uploads/".length());
        Path filePath = uploadDir.resolve(relativePath);
        try {
            if (Files.deleteIfExists(filePath)) {
                log.info("Deleted file: {}", filePath);
            }
        } catch (IOException e) {
            log.warn("Could not delete file: {}", filePath, e);
        }
    }
}
