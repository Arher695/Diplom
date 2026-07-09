package com.example.storagecloud4.service;

import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.repository.FileRepository;
import com.example.storagecloud4.util.AppLogger;
import com.example.storagecloud4.util.TransactionHelper;
import com.example.storagecloud4.exception.FileNotFoundException;
import com.example.storagecloud4.exception.FileStorageException;
import com.example.storagecloud4.exception.TransactionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class FileService {

    private final FileRepository fileRepository;
    @Value("${spring.storage.upload-dir}")
    private String uploadDir;

    public FileService(FileRepository fileRepository) {
        this.fileRepository = fileRepository;
    }

    @Transactional(rollbackFor = {Exception.class})
    public FileEntity uploadFile(User user, MultipartFile multipartFile) throws IOException {
        AppLogger.debug("=== FileService.uploadFile() called ===");
        AppLogger.debug("User: {} (id: {})", user.getLogin(), user.getId());
        String originalFilename = multipartFile.getOriginalFilename();
        AppLogger.debug("Original filename: {}", originalFilename != null ? originalFilename : "[null]");
        AppLogger.debug("File size: {}", multipartFile.getSize());
        
        String filename = java.util.UUID.randomUUID() + "." + getExtension(originalFilename);

        AppLogger.debug("Generated filename: {}", filename);

        String uploadPath = uploadDir;
        AppLogger.debug("Upload directory: {}", uploadPath);
        
        Path filePath = Paths.get(uploadPath, String.valueOf(user.getId()), filename);
        AppLogger.debug("Full file path: {}", filePath.toAbsolutePath().toString());
        
        Files.createDirectories(filePath.getParent());

        multipartFile.transferTo(filePath.toAbsolutePath().normalize());

        AppLogger.debug("File saved to disk successfully");

        FileEntity file = new FileEntity();
        file.setUser(user);
        file.setFilename(filename);
        file.setOriginalFilename(originalFilename);
        file.setFilePath(filePath.toAbsolutePath().toString());
        file.setSize(multipartFile.getSize());

        AppLogger.info("File saved to disk: {} for user: {}", filename, user.getLogin());
        FileEntity savedFile = fileRepository.save(file);
        AppLogger.debug("FileEntity saved to DB with id: {}", savedFile.getId());
        AppLogger.debug("=== FileService.uploadFile() completed ===");
        return savedFile;
    }

    public ResponseEntity<ByteArrayResource> downloadFile(User user, String filename) throws IOException {
        AppLogger.debug("FileService: downloading file: {} for user: {}", filename, user.getLogin());
        
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
            .orElseThrow(() -> {
                AppLogger.warn("File not found: {} for user: {}", filename, user.getLogin());
                return new FileNotFoundException("File not found");
            });

        Path filePath = Paths.get(fileEntity.getFilePath());
        byte[] content = Files.readAllBytes(filePath);

        ByteArrayResource resource = new ByteArrayResource(content);

        AppLogger.info("File downloaded successfully: {} for user: {}", filename, user.getLogin());
        return ResponseEntity.ok()
            .header("Content-Disposition", "attachment; filename=\"" + fileEntity.getOriginalFilename() + "\"")
            .contentLength(content.length)
            .body(resource);
    }

    @Transactional(rollbackFor = {Exception.class})
    public void deleteFile(User user, String filename) {
        String transactionId = TransactionHelper.generateTransactionId();
        AppLogger.info("Transaction {}: Deleting file: {} for user: {}", transactionId, filename, user.getLogin());
        
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, filename)
            .orElseThrow(() -> {
                AppLogger.warn("Transaction {}: File not found for deletion: {} for user: {}", transactionId, filename, user.getLogin());
                return new FileNotFoundException("File not found");
            });

        Path filePath = Paths.get(fileEntity.getFilePath());
        
        // Проверяем, что файл существует перед удалением
        if (!Files.exists(filePath)) {
            AppLogger.warn("Transaction {}: File does not exist on disk: {}", transactionId, filePath);
            // Удаляем запись из БД, так как файл уже отсутствует
            fileRepository.delete(fileEntity);
            return;
        }
        
        try {
            Files.delete(filePath);
            AppLogger.info("Transaction {}: File deleted from disk: {} for user: {}", transactionId, filename, user.getLogin());
        } catch (IOException e) {
            AppLogger.error("Transaction {}: Error deleting file: {} for user: {}", e, filename, user.getLogin());
            throw new FileStorageException("Error deleting file: " + filePath, e);
        }

        fileRepository.delete(fileEntity);
        AppLogger.info("Transaction {}: File record deleted from DB", transactionId);
    }

    @Transactional(rollbackFor = {Exception.class})
    public FileEntity renameFile(User user, String oldFilename, String newFilename) {
        String transactionId = TransactionHelper.generateTransactionId();
        AppLogger.info("Transaction {}: Renaming file: {} to: {} for user: {}", transactionId, oldFilename, newFilename, user.getLogin());
        
        FileEntity fileEntity = fileRepository.findByUserAndFilename(user, oldFilename)
            .orElseThrow(() -> {
                AppLogger.warn("Transaction {}: File not found for rename: {} for user: {}", transactionId, oldFilename, user.getLogin());
                return new FileNotFoundException("File not found");
            });

        String extension = getExtension(fileEntity.getOriginalFilename());
        String newFileNameUUID = java.util.UUID.randomUUID() + "." + extension;
        Path oldPath = Paths.get(fileEntity.getFilePath());
        Path newPath = Paths.get(fileEntity.getFilePath()).getParent().resolve(newFileNameUUID);

        // Проверяем, что старый файл существует
        if (!Files.exists(oldPath)) {
            AppLogger.warn("Transaction {}: Old file does not exist: {}", transactionId, oldPath);
            throw new FileStorageException("Old file does not exist: " + oldPath);
        }

        try {
            Files.move(oldPath, newPath);
            AppLogger.info("Transaction {}: File renamed on disk: {} to: {}", transactionId, oldFilename, newFileNameUUID);
        } catch (IOException e) {
            AppLogger.error("Transaction {}: Error renaming file: {} to: {}", e, oldFilename, newFileNameUUID);
            throw new FileStorageException("Error renaming file: " + oldPath + " -> " + newPath, e);
        }

        fileEntity.setFilename(newFileNameUUID);
        fileEntity.setOriginalFilename(newFilename);

        FileEntity savedFile = fileRepository.save(fileEntity);
        AppLogger.info("Transaction {}: File record updated in DB", transactionId);
        return savedFile;
    }

    public List<FileEntity> getMetadataList(User user) {
        AppLogger.debug("Getting file metadata list for user: {}", user.getLogin());
        return fileRepository.findByUser(user);
    }

    private String getExtension(String filename) {
        if (filename == null || filename.isEmpty() || filename.lastIndexOf(".") == -1) {
            return "";
        }
        return filename.substring(filename.lastIndexOf(".") + 1);
    }
}
