package com.example.storagecloud4.controller;

import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.model.User;
import com.example.storagecloud4.service.AuthService;
import com.example.storagecloud4.service.FileService;
import com.example.storagecloud4.exception.FileAccessDeniedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FileControllerTest {

    private FileService fileService;
    private AuthService authService;
    private FileController fileController;

    @BeforeEach
    void setUp() {
        fileService = Mockito.mock(FileService.class);
        authService = Mockito.mock(AuthService.class);
        fileController = new FileController(fileService, authService);
    }

    @Test
    void testUploadFile() throws IOException {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        MultipartFile mockFile = new MockMultipartFile("file", "test.txt", "text/plain", "content".getBytes());

        FileEntity savedFile = new FileEntity();
        savedFile.setFilename("saved.txt");
        savedFile.setSize(1024L);

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.uploadFile(eq(user), eq(mockFile))).thenReturn(savedFile);

        // Act
        ResponseEntity<FileController.FileMetadata> response = fileController.uploadFile("token", "test.txt", mockFile);

        // Assert
        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        verify(fileService, times(1)).uploadFile(eq(user), eq(mockFile));
    }

    @Test
    void testGetFiles() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        List<FileEntity> fileList = List.of(
                createFileEntity("file1.txt", 100L),
                createFileEntity("file2.txt", 200L)
        );

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.getMetadataList(user)).thenReturn(fileList);

        // Act
        ResponseEntity<List<FileController.FileMetadata>> response = fileController.getFiles("token", null);

        // Assert
        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
    }

    @Test
    void testGetFilesWithLimit() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        List<FileEntity> fileList = List.of(
                createFileEntity("file1.txt", 100L),
                createFileEntity("file2.txt", 200L),
                createFileEntity("file3.txt", 300L)
        );

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.getMetadataList(user)).thenReturn(fileList);

        // Act
        ResponseEntity<List<FileController.FileMetadata>> response = fileController.getFiles("token", 2);

        // Assert
        assertEquals(200, response.getStatusCode().value());
        assertEquals(2, response.getBody().size()); // only first 2 files
    }

    @Test
    void testDownloadFile() throws IOException {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));

        // Act
        fileController.downloadFile("token", "test.txt");

        // Assert
        verify(fileService, times(1)).downloadFile(eq(user), eq("test.txt"));
    }

    @Test
    void testDeleteFile() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));

        // Act & Assert
        assertDoesNotThrow(() -> {
            fileController.deleteFile("token", "test.txt");
        });

        // Assert
        verify(fileService, times(1)).deleteFile(eq(user), eq("test.txt"));
    }

    @Test
    void testRenameFile() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        FileEntity renamedFile = new FileEntity();
        renamedFile.setId(1L);
        renamedFile.setFilename("new.txt");
        renamedFile.setSize(1024L);

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.renameFile(eq(user), eq("old.txt"), eq("new.txt")))
            .thenReturn(renamedFile);

        // Act
        ResponseEntity<FileController.FileMetadata> response = fileController.renameFile("token", "old.txt", new FileController.NameRequest("new.txt"));

        // Assert
        assertNotNull(response);
        assertEquals(200, response.getStatusCode().value());
        verify(fileService, times(1)).renameFile(eq(user), eq("old.txt"), eq("new.txt"));
    }

    @Test
    void testGetFiles_EmptyList() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        List<FileEntity> fileList = List.of();

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.getMetadataList(user)).thenReturn(fileList);

        // Act
        ResponseEntity<List<FileController.FileMetadata>> response = fileController.getFiles("token", null);

        // Assert
        assertEquals(204, response.getStatusCode().value());
        assertNull(response.getBody());
    }

    @Test
    void testGetFiles_WithZeroLimit() {
        // Arrange
        User user = new User();
        user.setId(1L);
        user.setLogin("testuser");

        List<FileEntity> fileList = List.of(
                createFileEntity("file1.txt", 100L)
        );

        when(authService.getUserByToken("token")).thenReturn(Optional.of(user));
        when(fileService.getMetadataList(user)).thenReturn(fileList);

        // Act
        ResponseEntity<List<FileController.FileMetadata>> response = fileController.getFiles("token", 0);

        // Assert
        assertEquals(200, response.getStatusCode().value());
        assertEquals(1, response.getBody().size());
    }

    private FileEntity createFileEntity(String filename, Long size) {
        FileEntity file = new FileEntity();
        file.setFilename(filename);
        file.setSize(size);
        return file;
    }
}
