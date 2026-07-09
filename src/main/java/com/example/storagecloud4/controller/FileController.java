package com.example.storagecloud4.controller;

import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.service.AuthService;
import com.example.storagecloud4.service.FileService;
import com.example.storagecloud4.util.AppLogger;
import com.example.storagecloud4.exception.FileAccessDeniedException;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class FileController {

    private final FileService fileService;
    private final AuthService authService;

    public FileController(FileService fileService, AuthService authService) {
        this.fileService = fileService;
        this.authService = authService;
    }

    @PostMapping("/file")
    public ResponseEntity<FileMetadata> uploadFile(
        @RequestHeader("auth-token") String token,
        @RequestParam("filename") String filename,
        @RequestParam("file") MultipartFile file
    ) throws IOException {
        AppLogger.debug("=== FileController.uploadFile() called ===");
        AppLogger.debug("Token received: {}", token != null ? "[present]" : "[null]");
        AppLogger.debug("Filename: {}", filename);
        AppLogger.debug("File size: {}", file.getSize());
        
        User user = getUserByToken(token);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("user", user.getLogin());
        metadata.put("originalFilename", filename);
        metadata.put("fileSize", file.getSize());
        AppLogger.infoWithMetadata("File upload started", metadata);
        
        var saved = fileService.uploadFile(user, file);
        AppLogger.info("File uploaded successfully", user.getLogin(), filename);
        AppLogger.debug("=== FileController.uploadFile() completed ===");
        
        return ResponseEntity.ok(new FileMetadata(saved.getFilename(), saved.getSize()));
    }

    @GetMapping("/file")
    public ResponseEntity<ByteArrayResource> downloadFile(
        @RequestHeader("auth-token") String token,
        @RequestParam("filename") String filename
    ) throws IOException {
        User user = getUserByToken(token);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("user", user.getLogin());
        metadata.put("filename", filename);
        AppLogger.infoWithMetadata("File download started", metadata);
        
        return fileService.downloadFile(user, filename);
    }

    @DeleteMapping("/file")
    public ResponseEntity<Map<String, Object>> deleteFile(
        @RequestHeader("auth-token") String token,
        @RequestParam("filename") String filename
    ) {
        User user = getUserByToken(token);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("user", user.getLogin());
        metadata.put("filename", filename);
        AppLogger.infoWithMetadata("File deletion started", metadata);
        
        fileService.deleteFile(user, filename);
        AppLogger.info("File deleted successfully", user.getLogin(), filename);
        
        return ResponseEntity.ok(Map.of("message", "File deleted successfully"));
    }

    @PutMapping("/file")
    public ResponseEntity<FileMetadata> renameFile(
        @RequestHeader("auth-token") String token,
        @RequestParam("filename") String oldFilename,
        @RequestBody NameRequest request
    ) {
        User user = getUserByToken(token);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("user", user.getLogin());
        metadata.put("oldFilename", oldFilename);
        metadata.put("newFilename", request.filename());
        AppLogger.infoWithMetadata("File rename started", metadata);
        
        var renamed = fileService.renameFile(user, oldFilename, request.filename());
        AppLogger.info("File renamed successfully", user.getLogin(), oldFilename, request.filename());
        
        return ResponseEntity.ok(new FileMetadata(renamed.getFilename(), renamed.getSize()));
    }

    @GetMapping("/list")
    public ResponseEntity<List<FileMetadata>> getFiles(
            @RequestHeader("auth-token") String token,
            @RequestParam(value = "limit", required = false) Integer limit
    ) {
        AppLogger.debug("=== FileController.getFiles() called ===");
        AppLogger.debug("Token received: {}", token != null ? "[present]" : "[null]");
        
        User user = getUserByToken(token);
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("user", user.getLogin());
        metadata.put("limit", limit != null ? limit : "all");
        AppLogger.infoWithMetadata("File list requested", metadata);
        
        List<FileEntity> entityList = fileService.getMetadataList(user);
        if (entityList.isEmpty()) {
            AppLogger.debug("No files found for user: {}", user.getLogin());
            return ResponseEntity.noContent().build();
        }
        List<FileMetadata> metadataList = entityList.stream()
            .map(f -> new FileMetadata(f.getFilename(), f.getSize()))
            .collect(Collectors.toList());
        if (limit != null && limit > 0 && metadataList.size() > limit) {
            metadataList = metadataList.subList(0, limit);
        }
        AppLogger.debug("File list returned: {} files", metadataList.size());
        AppLogger.debug("=== FileController.getFiles() completed ===");
        return ResponseEntity.ok(metadataList);
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<Map<String, Object>> handleUnauthorized(org.springframework.security.core.AuthenticationException ex) {
        AppLogger.error("Unauthorized access attempt: {}", ex.getMessage());
        Map<String, Object> error = Map.of("message", ex.getMessage(), "id", 401);
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    private User getUserByToken(String token) {
        AppLogger.debug("=== FileController.getUserByToken() called ===");
        AppLogger.debug("Token received: {}", token != null ? "[present]" : "[null]");
        
        if (token == null || token.isEmpty()) {
            AppLogger.warn("Unauthorized: token is null or empty");
            throw new FileAccessDeniedException("Unauthorized");
        }
        
        // Удаляем префикс Bearer если он есть (frontend добавляет Bearer к токену)
        String cleanToken = token.startsWith("Bearer ") ? token.substring(7) : token;
        AppLogger.debug("Clean token: {}", cleanToken);
        
        return authService.getUserByToken(cleanToken)
            .orElseThrow(() -> {
                AppLogger.warn("Unauthorized: token not found or expired: {}", cleanToken);
                return new FileAccessDeniedException("Unauthorized");
            });
    }

    // Record для запроса переименования
    public record NameRequest(String filename) {}

    // Record для ответа с метаданными файла
    public record FileMetadata(String filename, long size) {}

}
