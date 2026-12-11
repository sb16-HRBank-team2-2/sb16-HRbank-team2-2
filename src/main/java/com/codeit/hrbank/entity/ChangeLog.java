package com.codeit.hrbank.entity;

import com.codeit.hrbank.entity.type.ChangeLogType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "change_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private ChangeLogType type;

    @Column(name = "employee_number", nullable = false, length = 30)
    private String employeeNumber;

    @Column(name = "employee_name", nullable = false, length = 50)
    private String employeeName;

    @Column(name = "memo", length = 500)
    private String memo;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant at;

    @Column(name = "backup_processed", nullable = false)
    private boolean backupProcessed;

    @OneToMany(mappedBy = "changeLog", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ChangeLogDiff> diffs = new ArrayList<>();

    private ChangeLog(ChangeLogType type, String employeeNumber, String employeeName,
            String memo, String ipAddress) {
        this.type = type;
        this.employeeNumber = employeeNumber;
        this.employeeName = employeeName;
        this.memo = memo;
        this.ipAddress = ipAddress;
    }

    public static ChangeLog create(ChangeLogType type, String employeeNumber,
            String employeeName, String memo, String ipAddress) {
        return new ChangeLog(type, employeeNumber, employeeName, memo, ipAddress);
    }

    public void addDiff(String propertyName, String before, String after) {
        diffs.add(new ChangeLogDiff(this, propertyName, before, after));
    }

    @PrePersist
    private void prePersist() {
        if (at == null) {
            at = Instant.now();
        }
    }
}
