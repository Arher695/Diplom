package com.example.storagecloud4.repository;

import com.example.storagecloud4.model.FileEntity;
import com.example.storagecloud4.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileRepository extends JpaRepository<FileEntity, Long> {

    List<FileEntity> findByUser(User user);

    Optional<FileEntity> findByUserAndFilename(User user, String filename);
}