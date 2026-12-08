package com.codeit.hrbank.employee.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "employee")
@Getter
@NoArgsConstructor(access = lombok.AccessLevel.PROTECTED)
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "employee_number", nullable = false, unique = true, length = 30)
    private String employeeNumber;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(nullable = false, length = 50)
    private String position;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "profile_image_id", unique = true)
    private Long profileImageId;

    @Column(name = "resigned_at")
    private LocalDate resignedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public Employee(
            String name,
            String email,
            String employeeNumber,
            Long departmentId,
            String position,
            LocalDate hireDate,
            Long profileImageId
    ) {
        this.name = name;
        this.email = email;
        this.employeeNumber = employeeNumber;
        this.departmentId = departmentId;
        this.position = position;
        this.hireDate = hireDate;
        this.profileImageId = profileImageId;
        this.status = "ACTIVE";
    }

    @PrePersist
    protected void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    public void update(
            String name,
            String email,
            Long departmentId,
            String position,
            LocalDate hireDate,
            Long profileImageId
    ) {
        this.name = name;
        this.email = email;
        this.departmentId = departmentId;
        this.position = position;
        this.hireDate = hireDate;
        this.profileImageId = profileImageId;
    }

    public void resign(LocalDate resignedAt) {
        this.status = "RESIGNED";
        this.resignedAt = resignedAt;
    }

}
