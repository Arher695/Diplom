package com.example.storagecloud4.integration;

import com.example.storagecloud4.controller.AuthController;
import com.example.storagecloud4.controller.FileController;
import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.repository.AuthTokenRepository;
import com.example.storagecloud4.repository.FileRepository;
import com.example.storagecloud4.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


// Интеграционные тесты с реальной БД через Testcontainers

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Sql(scripts = "/sql/schema.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
@Sql(scripts = "/sql/data.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class IntegrationTests {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");

    @DynamicPropertySource
    static void configureTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> postgres.getJdbcUrl());
        registry.add("spring.datasource.username", () -> postgres.getUsername());
        registry.add("spring.datasource.password", () -> postgres.getPassword());
        registry.add("spring.servlet.multipart.max-file-size", () -> "10MB");
        registry.add("spring.servlet.multipart.max-request-size", () -> "10MB");
        registry.add("spring.storage.upload-dir", () -> "target/test-upload");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthTokenRepository authTokenRepository;

    @Autowired
    private FileRepository fileRepository;

    private String baseUrl;
    private String authToken;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port + "/cloud";
    }

    @AfterEach
    void tearDown() {
        authTokenRepository.deleteAll();
    }


    @Test
    void testLogin_Success() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("admin", "admin123");

        // Act
        ResponseEntity<AuthController.LoginResponse> response = restTemplate.postForEntity(baseUrl + "/login", request, AuthController.LoginResponse.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().auth_token());
        assertTrue(response.getBody().auth_token().length() > 0);

        this.authToken = response.getBody().auth_token();
    }

    @Test
    void testLogin_InvalidCredentials() {
        // Arrange
        AuthController.LoginRequest request = new AuthController.LoginRequest("admin", "wrongpassword");

        // Act
        ResponseEntity<AuthController.LoginResponse> response = restTemplate.postForEntity(baseUrl + "/login", request, AuthController.LoginResponse.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
    }

    @Test
    void testLogout_Success() {
        // Arrange
        AuthController.LoginRequest loginRequest = new AuthController.LoginRequest("admin", "admin123");
        ResponseEntity<AuthController.LoginResponse> loginResponse = restTemplate.postForEntity(baseUrl + "/login", loginRequest, AuthController.LoginResponse.class);
        String token = loginResponse.getBody().auth_token();

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + token);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<Void> response = restTemplate.postForEntity(baseUrl + "/logout", request, Void.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        Optional<com.example.storagecloud4.model.AuthToken> savedToken = authTokenRepository.findByToken(token);
        assertTrue(savedToken.isEmpty());
    }


    @Test
    void testUploadFile_Success() throws IOException {
        // Arrange
        String loginToken = getAuthToken("admin", "admin123");
        Path tempFile = Files.createTempFile("test-upload-", ".txt");
        Files.writeString(tempFile, "Test file content for integration test");

        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);

        // Act
        HttpEntity<byte[]> request = createFileUploadRequest(tempFile, headers);

        ResponseEntity<FileController.FileMetadata> response = restTemplate.postForEntity(baseUrl + "/file?filename=test-integration.txt", request, FileController.FileMetadata.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("test-integration.txt", response.getBody().filename());
        assertTrue(response.getBody().size() > 0);

        // Проверяем, что файл сохранен в БД
        List<FileEntity> files = fileRepository.findAll();
        assertEquals(1, files.size());
        assertEquals("test-integration.txt", files.get(0).getFilename());

        Files.delete(tempFile);
    }

    @Test
    void testGetFiles_Success() {
        // Arrange
        String loginToken = getAuthToken("admin", "admin123");

        try {
            Path tempFile = Files.createTempFile("test-list-", ".txt");
            Files.writeString(tempFile, "Content");

            HttpHeaders headers = new HttpHeaders();
            headers.set("auth-token", "Bearer " + loginToken);

            HttpEntity<byte[]> request = createFileUploadRequest(tempFile, headers);
            restTemplate.postForEntity(baseUrl + "/file?filename=test-file.txt", request, FileController.FileMetadata.class);

            Files.delete(tempFile);
        } catch (IOException e) {
            fail("Failed to create test file");
        }

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<List<FileController.FileMetadata>> response = restTemplate.exchange(baseUrl + "/list", HttpMethod.GET, request, new ParameterizedTypeReference<List<FileController.FileMetadata>>() {
        });

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(response.getBody().isEmpty());
    }

    @Test
    void testGetFiles_Empty() {
        // Arrange
        String loginToken = getAuthToken("user", "user123"); // пользователь без файлов

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<List<FileController.FileMetadata>> response = restTemplate.exchange(baseUrl + "/list", HttpMethod.GET, request, new ParameterizedTypeReference<List<FileController.FileMetadata>>() {
        });

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
    }

    @Test
    void testDownloadFile_Success() {
        // Arrange
        String loginToken = getAuthToken("admin", "admin123");

        try {
            Path tempFile = Files.createTempFile("test-download-", ".txt");
            String content = "Download test content";
            Files.writeString(tempFile, content);

            HttpHeaders headers = new HttpHeaders();
            headers.set("auth-token", "Bearer " + loginToken);

            HttpEntity<byte[]> request = createFileUploadRequest(tempFile, headers);
            restTemplate.postForEntity(baseUrl + "/file?filename=download-test.txt", request, FileController.FileMetadata.class);

            Files.delete(tempFile);
        } catch (IOException e) {
            fail("Failed to create test file");
        }

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);

        ResponseEntity<byte[]> response = restTemplate.getForEntity(baseUrl + "/file?filename=download-test.txt", byte[].class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Download test content", new String(response.getBody()));
    }

    @Test
    void testDeleteFile_Success() {
        // Arrange
        String loginToken = getAuthToken("admin", "admin123");

        try {
            Path tempFile = Files.createTempFile("test-delete-", ".txt");
            Files.writeString(tempFile, "Content to delete");

            HttpHeaders headers = new HttpHeaders();
            headers.set("auth-token", "Bearer " + loginToken);

            HttpEntity<byte[]> request = createFileUploadRequest(tempFile, headers);
            restTemplate.postForEntity(baseUrl + "/file?filename=delete-me.txt", request, FileController.FileMetadata.class);

            Files.delete(tempFile);
        } catch (IOException e) {
            fail("Failed to create test file");
        }

        List<FileEntity> filesBefore = fileRepository.findAll();
        assertEquals(1, filesBefore.size());

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<Void> response = restTemplate.exchange(baseUrl + "/file?filename=delete-me.txt", HttpMethod.DELETE, request, Void.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());

        List<FileEntity> filesAfter = fileRepository.findAll();
        assertEquals(0, filesAfter.size());
    }

    @Test
    void testRenameFile_Success() {
        // Arrange
        String loginToken = getAuthToken("admin", "admin123");

        try {
            Path tempFile = Files.createTempFile("test-rename-", ".txt");
            Files.writeString(tempFile, "Content to rename");

            HttpHeaders headers = new HttpHeaders();
            headers.set("auth-token", "Bearer " + loginToken);

            HttpEntity<byte[]> request = createFileUploadRequest(tempFile, headers);
            restTemplate.postForEntity(baseUrl + "/file?filename=old-name.txt", request, FileController.FileMetadata.class);

            Files.delete(tempFile);
        } catch (IOException e) {
            fail("Failed to create test file");
        }

        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer " + loginToken);

        FileController.NameRequest request = new FileController.NameRequest("new-name.txt");

        ResponseEntity<FileController.FileMetadata> response = restTemplate.exchange(baseUrl + "/file?filename=old-name.txt", HttpMethod.PUT, new HttpEntity<>(request, headers), FileController.FileMetadata.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("new-name.txt", response.getBody().filename());

        // Проверяем, что имя изменилось в БД
        List<FileEntity> files = fileRepository.findAll();
        assertEquals(1, files.size());
        assertEquals("new-name.txt", files.get(0).getFilename());
    }


    @Test
    void testUnauthorized_NoToken() {
        // Act
        ResponseEntity<String> response = restTemplate.getForEntity(baseUrl + "/list", String.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    @Test
    void testUnauthorized_InvalidToken() {
        // Act
        HttpHeaders headers = new HttpHeaders();
        headers.set("auth-token", "Bearer invalid-token");

        ResponseEntity<String> response = restTemplate.exchange(baseUrl + "/list", HttpMethod.GET, new HttpEntity<>(headers), String.class);

        // Assert
        assertNotNull(response);
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }


    private String getAuthToken(String username, String password) {
        AuthController.LoginRequest request = new AuthController.LoginRequest(username, password);
        ResponseEntity<AuthController.LoginResponse> response = restTemplate.postForEntity(baseUrl + "/login", request, AuthController.LoginResponse.class);
        return response.getBody().auth_token();
    }

    private HttpEntity<byte[]> createFileUploadRequest(Path filePath, HttpHeaders headers) throws IOException {
        byte[] fileContent = Files.readAllBytes(filePath);
        return new HttpEntity<>(fileContent, headers);
    }
}
