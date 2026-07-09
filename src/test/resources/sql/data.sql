-- Test data for integration tests

-- Insert test users
INSERT INTO users (login, password_hash, role) VALUES
('admin', '$2a$10$K1JvT3Z6hQz5E0h0c0xY0OZ8fW7E8fZ7E8fZ7E8fZ7E8fZ7E8fZ7E', 'ADMIN'),
('user', '$2a$10$K1JvT3Z6hQz5E0h0c0xY0OZ8fW7E8fZ7E8fZ7E8fZ7E8fZ7E8fZ7E', 'USER');

-- Insert test token for admin
INSERT INTO auth_tokens (user_id, token, created_at, expires_at) VALUES
(1, 'test-token-123', NOW(), NOW() + INTERVAL '1 hour');

-- Insert test file for admin
INSERT INTO file_entities (user_id, filename, original_filename, file_path, size, uploaded_at) VALUES
(1, 'admin-file.txt', 'admin-file.txt', 'target/test-upload/1/admin-file.txt', 1024, NOW());
