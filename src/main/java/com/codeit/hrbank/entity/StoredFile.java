package com.codeit.hrbank.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.Getter;

@Getter
@Entity
@Table(name = "file_metadata")
public class StoredFile {

    public enum Purpose {
        PROFILE_IMAGE,
        BACKUP_CSV,
        BACKUP_LOG
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String fileName;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false, length = 500, unique = true)
    private String storagePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Purpose purpose;

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    protected StoredFile() {}

    public StoredFile(String fileName, String contentType, long size,
                      String storagePath, Purpose purpose) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.size = size;
        this.storagePath = storagePath;
        this.purpose = purpose;
        this.createdAt = OffsetDateTime.now();
    }
}