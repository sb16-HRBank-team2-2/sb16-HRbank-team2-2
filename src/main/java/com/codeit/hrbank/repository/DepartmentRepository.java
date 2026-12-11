package com.codeit.hrbank.repository;

import com.codeit.hrbank.entity.Department;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentRepository extends JpaRepository<Department, Long>, DepartmentRepositoryCustom {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    @Query("""
        select d.backupRevision from Department d
        where d.backupRevision is not null
          and exists (select 1 from Employee e where e.department = d)
        """)
    List<UUID> findPendingBackupRevisions();

    @Modifying
    @Query("update Department d set d.backupRevision = null where d.backupRevision in :revisions")
    void markBackupProcessed(@Param("revisions") List<UUID> revisions);
}
