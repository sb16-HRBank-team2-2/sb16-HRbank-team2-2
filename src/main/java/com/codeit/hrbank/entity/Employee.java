package com.codeit.hrbank.entity;

import com.codeit.hrbank.entity.type.EmployeeStatus;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false, unique = true, length = 30)
    private UUID employee_number;

    @ManyToOne(fetch =FetchType.LAZY)
    @JoinColumn(name="department_id", nullable = false)
    private Department department;

    @Column(nullable = false, length = 50)
    private String position;

    @Column(nullable = false)
    private LocalDate hire_date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "profile_image_id", unique = true)
//    private FileMetadata profile
    @Column
    private LocalDate resigned_at;

    @CreatedDate
    private Instant created_at;

    @LastModifiedDate
    private Instant updated_at;
}