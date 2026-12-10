package com.codeit.hrbank.repository;

import static com.codeit.hrbank.entity.QBackup.backup;

import com.codeit.hrbank.entity.Backup;
import com.codeit.hrbank.entity.type.BackupStatus;
import com.querydsl.core.types.OrderSpecifier;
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
            String worker,
            Instant startedAtFrom,
            Instant startedAtTo,
            BackupStatus status,
            SortField sortField,
            SortDirection sortDirection) {
        // 검색 조건을 AND로 묶고, 정렬을 적용한 뒤 조회한다.
        return queryFactory
                .selectFrom(backup)
                .where(
                        StringUtils.hasText(worker) ? backup.worker.contains(worker.trim()) : null,
                        startedAtFrom != null ? backup.startedAt.goe(startedAtFrom) : null,
                        startedAtTo != null ? backup.startedAt.loe(startedAtTo) : null,
                        status != null ? backup.status.eq(status) : null)
                .orderBy(orderSpecifiers(sortField, sortDirection))
                .fetch();
    }

    // 정렬값이 같아도 결과 순서가 일정하도록 ID를 보조 정렬 키로 사용한다.
    // 종료 시각이 없는 진행 중 이력은 정렬 방향에 관계없이 마지막에 배치한다.
    private OrderSpecifier<?>[] orderSpecifiers(SortField sortField, SortDirection sortDirection) {
        boolean ascending = sortDirection == SortDirection.ASC;

        OrderSpecifier<?> primary = switch (sortField) {
            case STARTED_AT -> ascending ? backup.startedAt.asc() : backup.startedAt.desc();
            case ENDED_AT -> (ascending ? backup.endedAt.asc() : backup.endedAt.desc()).nullsLast();
            case STATUS -> ascending ? backup.status.asc() : backup.status.desc();
        };

        return new OrderSpecifier<?>[] {
                primary, ascending ? backup.id.asc() : backup.id.desc()
        };
    }
}
