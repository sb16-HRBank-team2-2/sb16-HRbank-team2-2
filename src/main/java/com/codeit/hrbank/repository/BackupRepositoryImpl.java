package com.codeit.hrbank.repository;

import static com.codeit.hrbank.entity.QBackup.backup;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.querydsl.jpa.impl.JPAQueryFactory;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.util.StringUtils;

public class BackupRepositoryImpl implements BackupRepositoryCustom {

    private final JPAQueryFactory queryFactory;

    // 변경 이력 저장소와 같은 방식으로 생성해 JPA 슬라이스 테스트에서도 사용할 수 있게 한다.
    public BackupRepositoryImpl(EntityManager entityManager) {
        this.queryFactory = new JPAQueryFactory(entityManager);
    }

    @Override
    public List<Backup> searchByCondition(
            String worker, Instant startedAtFrom, Instant startedAtTo, BackupStatus status) {
        // QueryDSL은 null 조건을 건너뛰고 전달된 조건을 AND로 결합한다.
        // goe와 loe를 사용해 시작 시각 범위의 양쪽 경계를 포함한다.
        return queryFactory
                .selectFrom(backup)
                .where(
                        StringUtils.hasText(worker) ? backup.worker.contains(worker.trim()) : null,
                        startedAtFrom != null ? backup.startedAt.goe(startedAtFrom) : null,
                        startedAtTo != null ? backup.startedAt.loe(startedAtTo) : null,
                        status != null ? backup.status.eq(status) : null)
                .fetch();
    }
}