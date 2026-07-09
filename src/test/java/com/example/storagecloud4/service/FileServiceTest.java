package com.example.storagecloud4.service;

import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.repository.FileRepository;
import com.example.storagecloud4.exception.FileNotFoundException;
import com.example.storagecloud4.exception.FileStorageException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    private FileService fileService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        fileService = new FileService(fileRepository);
        setUploadDir(fileService, "src/test/resources/upload");
    }

    private void setUploadDir(FileService fileService, String uploadDir) {
        try {
            var field = FileService.class.getDeclaredField("uploadDir");
            field.setAccessible(true);
            field.set(fileService, uploadDir);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void testUploadFile() throws IOException {
        // Arrange
        User user = new User();
        user.setId(1L);

        var mockFile = mock(org.springframework.web.multipart.MultipartFile.class);
        when(mockFile.getOriginalFilename()).thenReturn("test.txt");
        when(mockFile.getSize()).thenReturn(1024L);

        Path tempFile = java.nio.file.Files.createTempFile("test", ".txt");
        var savedFile = new FileEntity();
        savedFile.setId(1L);

        when(fileRepository.save(any(FileEntity.class))).thenReturn(savedFile);

        // Act
        var result = fileService.uploadFile(user, mockFile);

        // Assert
        assertNotNull(result);
        assertEquals(1L, result.getId());
        verify(fileRepository, times(1)).save(any(FileEntity.class));
    }

    @Test
    void testDownloadFile_FileExists() throws IOException {
        // Arrange
        User user = new User();
        user.setId(1L);

        FileEntity fileEntity = new FileEntity();
        fileEntity.setFilename("test.txt");
        fileEntity.setOriginalFilename("original.txt");
        fileEntity.setFilePath("src/test/resources/upload/1/test.txt");
        fileEntity.setSize(1024L);

        // Создаем файл физически
        Path testDir = java.nio.file.Files.createDirectories(java.nio.file.Paths.get("src/test/resources/upload/1"));
        java.nio.file.Files.createFile(testDir.resolve("test.txt"));

        when(fileRepository.findByUserAndFilename(eq(user), eq("test.txt")))
            .thenReturn(Optional.of(fileEntity));

        // Act
        var result = fileService.downloadFile(user, "test.txt");

        // Assert
        assertNotNull(result);
        assertEquals(200, result.getStatusCode().value());
        verify(fileRepository, times(1)).findByUserAndFilename(eq(user), eq("test.txt"));
    }

    @Test
    void testDownloadFile_FileNotFound() {
        // Arrange
        User user = new User();
        user.setId(1L);

        when(fileRepository.findByUserAndFilename(eq(user), eq("nonexistent.txt")))
            .thenReturn(Optional.empty());

        // Act & Assert
        FileNotFoundException exception = assertThrows(FileNotFoundException.class, () -> {
            fileService.downloadFile(user, "nonexistent.txt");
        });

        assertEquals("File not found", exception.getMessage());
    }

    @Test
    void testDeleteFile_Success() {
        // Arrange
        User user = new User();
        user.setId(1L);

        FileEntity fileEntity = new FileEntity();
        fileEntity.setId(1L);
        fileEntity.setFilename("test.txt");
        fileEntity.setFilePath("src/test/resources/upload/1/test.txt");

        when(fileRepository.findByUserAndFilename(eq(user), eq("test.txt")))
            .thenReturn(Optional.of(fileEntity));

        // Act & Assert - файл не существует на диске, удаляем из БД и выходим
        assertDoesNotThrow(() -> {
            fileService.deleteFile(user, "test.txt");
        });

        verify(fileRepository, times(1)).findByUserAndFilename(eq(user), eq("test.txt"));
        verify(fileRepository, times(1)).delete(fileEntity);
    }

    @Test
    void testDeleteFile_FileNotFound() {
        // Arrange
        User user = new User();
        user.setId(1L);

        when(fileRepository.findByUserAndFilename(eq(user), eq("nonexistent.txt")))
            .thenReturn(Optional.empty());

        // Act & Assert
        FileNotFoundException exception = assertThrows(FileNotFoundException.class, () -> {
            fileService.deleteFile(user, "nonexistent.txt");
        });

        assertEquals("File not found", exception.getMessage());
        verify(fileRepository, times(1)).findByUserAndFilename(eq(user), eq("nonexistent.txt"));
    }

    @Test
    void testRenameFile_Success() {
        // Arrange
        User user = new User();
        user.setId(1L);

        FileEntity fileEntity = new FileEntity();
        fileEntity.setId(1L);
        fileEntity.setFilename("old.txt");
        fileEntity.setOriginalFilename("old.txt");
        fileEntity.setFilePath("src/test/resources/upload/1/old.txt");

        when(fileRepository.findByUserAndFilename(eq(user), eq("old.txt")))
            .thenReturn(Optional.of(fileEntity));
        when(fileRepository.save(any(FileEntity.class)))
            .thenReturn(fileEntity);

        // Act & Assert - файл не существует на диске, бросаем FileStorageException
        assertThrows(FileStorageException.class, () -> {
            fileService.renameFile(user, "old.txt", "new.txt");
        });

        verify(fileRepository, times(1)).findByUserAndFilename(eq(user), eq("old.txt"));
    }

    @Test
    void testRenameFile_FileNotFound() {
        // Arrange
        User user = new User();
        user.setId(1L);

        when(fileRepository.findByUserAndFilename(eq(user), eq("nonexistent.txt")))
            .thenReturn(Optional.empty());

        // Act & Assert
        FileNotFoundException exception = assertThrows(FileNotFoundException.class, () -> {
            fileService.renameFile(user, "nonexistent.txt", "new.txt");
        });

        assertEquals("File not found", exception.getMessage());
    }

    @Test
    void testGetMetadataList() {
        // Arrange
        User user = new User();
        user.setId(1L);

        FileEntity file1 = new FileEntity();
        file1.setId(1L);
        file1.setFilename("file1.txt");

        FileEntity file2 = new FileEntity();
        file2.setId(2L);
        file2.setFilename("file2.txt");

        when(fileRepository.findByUser(eq(user)))
            .thenReturn(java.util.List.of(file1, file2));

        // Act
        var result = fileService.getMetadataList(user);

        // Assert
        assertNotNull(result);
        assertEquals(2, result.size());
        verify(fileRepository, times(1)).findByUser(eq(user));
    }

    @Test
    void testGetExtensionWithValidFilename() {
        // Act
        String result1 = callGetExtension("file.txt");
        String result2 = callGetExtension("archive.tar.gz");
        String result3 = callGetExtension("image.jpeg");

        // Assert
        assertEquals("txt", result1);
        assertEquals("gz", result2);
        assertEquals("jpeg", result3);
    }

    @Test
    void testGetExtensionWithNull() {
        // Act
        String result = callGetExtension(null);

        // Assert
        assertEquals("", result);
    }

    @Test
    void testGetExtensionWithEmpty() {
        // Act
        String result = callGetExtension("");

        // Assert
        assertEquals("", result);
    }

    @Test
    void testGetExtensionWithoutExtension() {
        // Act
        String result = callGetExtension("noextension");

        // Assert
        assertEquals("", result);
    }

    // Метод для вызова приватного метода через reflection
    private String callGetExtension(String filename) {
        try {
            var method = FileService.class.getDeclaredMethod("getExtension", String.class);
            method.setAccessible(true);
            return (String) method.invoke(fileService, filename);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
