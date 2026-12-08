package com.codeit.hrbank.changelog.repository;

import com.codeit.hrbank.changelog.entity.ChangeLogDiff;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeLogDiffRepository extends JpaRepository<ChangeLogDiff, Long> {
}