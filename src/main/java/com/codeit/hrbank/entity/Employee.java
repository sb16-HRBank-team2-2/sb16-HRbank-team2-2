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
    /**
     * 프로필 이미지를 교체한다.
     */
    public void changeProfile(StoredFile storedFile) {
        this.storedFile = storedFile;
    }

    public void update(String name, String email, Department department, String position,
                       LocalDate hireDate, EmployeeStatus status) {
        LocalDate nextHireDate = hireDate != null ? hireDate : this.hireDate;
        EmployeeStatus nextStatus = status != null ? status : this.status;

        validateStatusTransition(nextStatus);
        LocalDate nextResignedAt = resolveResignedAt(nextStatus);
        validateHireDateNotAfterResignation(nextHireDate, nextResignedAt);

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
        this.hireDate = nextHireDate;
        this.status = nextStatus;
        this.resignedAt = nextResignedAt;
    }

    /**
     * 과거 인원 통계가 바뀌지 않도록 퇴사한 직원은 다른 상태로 되돌릴 수 없다.
     */
    private void validateStatusTransition(EmployeeStatus nextStatus) {
        if (this.status == EmployeeStatus.RESIGNED && nextStatus != EmployeeStatus.RESIGNED) {
            throw new BusinessException(ErrorCode.INVALID_EMPLOYEE_STATUS,
                    "퇴사한 직원은 다른 상태로 변경할 수 없습니다. 재입사는 새 직원으로 등록해주세요.");
        }
    }

    /**
     * 이번 수정으로 퇴사 처리되면 퇴사일을 오늘로 정하고, 그 외에는 기존 퇴사일을 유지한다.
     */
    private LocalDate resolveResignedAt(EmployeeStatus nextStatus) {
        if (nextStatus == EmployeeStatus.RESIGNED && this.status != EmployeeStatus.RESIGNED) {
            return LocalDate.now();
        }
        return this.resignedAt;
    }

    /**
     * 입사일이 퇴사일보다 늦으면 어느 날짜의 인원 집계에도 포함되지 않으므로 막는다.
     */
    private void validateHireDateNotAfterResignation(LocalDate nextHireDate, LocalDate nextResignedAt) {
        if (nextResignedAt != null && nextHireDate != null && nextHireDate.isAfter(nextResignedAt)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT_VALUE,
                    "입사일은 퇴사일(" + nextResignedAt + ") 이후일 수 없습니다.");
        }
    }
}
