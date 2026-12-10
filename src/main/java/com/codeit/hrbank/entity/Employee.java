package com.codeit.hrbank.entity;

import com.codeit.hrbank.entity.type.EmployeeStatus;
import com.codeit.hrbank.exception.BusinessException;
import com.codeit.hrbank.exception.ErrorCode;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;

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
import jakarta.persistence.OneToOne;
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
    private String employeeNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(nullable = false, length = 50)
    private String position;

    @Column(nullable = false)
    private LocalDate hireDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profile_image_id", unique = true)
    private StoredFile storedFile;

    @Column
    private LocalDate resignedAt;

    @CreatedDate
    private Instant createdAt;

    @LastModifiedDate
    private Instant updatedAt;

    public Employee(String name, String email, String employeeNumber,
                    Department department, String position,
                    LocalDate hireDate, StoredFile storedFile) {
        this.name = name;
        this.email = email;
        this.employeeNumber = employeeNumber;
        this.department = department;
        this.position = position;
        this.hireDate = hireDate;
        this.storedFile = storedFile;
    }

    /**
     * 값이 있는 항목만 변경한다. null인 항목은 기존 값을 유지한다.
     */
    public void update(String name, String email, Department department, String position,
                       LocalDate hireDate, EmployeeStatus status) {
        if (name != null) {
            this.name = name;
        }
        if (email != null) {
            this.email = email;
        }
        if (department != null) {
            this.department = department;
        }
        if (position != null) {
            this.position = position;
        }
        if (hireDate != null) {
            this.hireDate = hireDate;
        }
        if (status != null) {
            changeStatus(status);
        }
    }

    /**
     * 퇴사로 바뀌면 퇴사일을 오늘로 기록한다.
     * 과거 인원 통계가 바뀌지 않도록 퇴사한 직원은 다른 상태로 되돌릴 수 없다.
     */
    private void changeStatus(EmployeeStatus status) {
        if (this.status == EmployeeStatus.RESIGNED && status != EmployeeStatus.RESIGNED) {
            throw new BusinessException(ErrorCode.INVALID_EMPLOYEE_STATUS,
                    "퇴사한 직원은 다른 상태로 변경할 수 없습니다. 재입사는 새 직원으로 등록해주세요.");
        }
        if (status == EmployeeStatus.RESIGNED && this.status != EmployeeStatus.RESIGNED) {
            this.resignedAt = LocalDate.now();
        }
        this.status = status;
    }

    public void changeProfile(StoredFile storedFile) {
        this.storedFile = storedFile;
    }
}
