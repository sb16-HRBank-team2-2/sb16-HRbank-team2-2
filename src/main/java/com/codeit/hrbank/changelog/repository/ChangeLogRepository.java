package com.codeit.hrbank.changelog.repository;

import com.codeit.hrbank.changelog.entity.ChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeLogRepository extends JpaRepository<ChangeLog, Long> {
}