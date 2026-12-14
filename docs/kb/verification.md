# 증상별 검증과 재현

[KB 홈](../KNOWLEDGE_BASE.md) · [기능별 코드 지도](domains.md) · [테스트 소스](../../src/test/java/com/codeit/hrbank)

## 변경한 기능에서 시작하기

Git Bash에서 Java 21을 선택하고 저장소 루트에서 실행한다. 아래는 실행 예시이며 통과 기록은 아니다.

```bash
# 변경된 기능을 좁혀 확인한 뒤 전체 테스트로 다른 도메인의 회귀도 확인한다.
./gradlew test --tests '*EmployeeUpdateServiceTest' --tests '*BasicChangeLogServiceTest'
./gradlew test --tests '*Backup*Test' --tests '*EmployeeCsv*Test'
./gradlew test
```

| 증상 | 첫 확인 | 관련 테스트 |
| --- | --- | --- |
| 직원의 프로필을 바꾼 뒤 다운로드 실패 | 새 파일 ID, 이전 파일 정리 시점, 저장소 루트 | EmployeeProfileReplaceIntegrationTest, LocalFileStorageTest |
| 부서명 변경 거절 또는 삭제 실패 | 자기 자신을 중복으로 보는지, 소속 직원이 있는지 | BasicDepartmentServiceIntegrationTest, DepartmentTest |
| 변경 상세에서 이전 값이 보이지 않음 | 수정 전 스냅샷과 비교 필드, 삭제 이후 상세 조회 | EmployeeDiffCalculatorTest, EmployeeDeleteIntegrationTest, ChangeLogDetailProfileImageTest |
| 인원수와 추이가 다름 | 조회 기준일, 퇴사일 경계, 물리 삭제 여부 | EmployeeStatsRepositoryTest, EmployeeStatsControllerTest |
| 목록 다음 페이지가 비거나 중복됨 | 동일 정렬값의 마지막 ID와 다음 요청의 커서 비교 | DepartmentRepositorySearchTest, EmployeeRepositoryPaginationTest, ChangeLogRepositoryCursorTest, BackupRepositoryCursorTest |
| 수동과 자동 백업이 겹침 | 요청이 동시에 실행됐는지와 동일 JVM 여부 | BackupConcurrencyTest, BackUpSchedulerIntegrationTest |

## 백업 결과를 판별하는 순서

- **날짜 검색** 화면의 날짜와 Network에 전달된 시작·종료 시각, 시간대, 응답의 startedAt을 비교한다. 종료일 00시를 보내면 그날 오후 데이터가 범위 밖일 수 있다. 먼저 해당 날짜의 데이터 존재 여부를 확인한다.
- **페이지 이동** 동일 시각의 이력을 페이지 크기보다 많이 준비한다. 정렬과 필터를 유지하고 응답의 nextCursor와 nextIdAfter를 다음 요청의 cursor와 idAfter로 보낸다. 종료 시각이 없는 행도 포함해 전체 ID 집합과 중복 수를 비교한다. 마지막 페이지의 size는 실제 content 길이와 같아야 한다.
- **최근 백업** 목록 최상단이 SKIPPED이면 최근 완료 시각이 그대로여도 정상이다. 최신 완료 이력과 GET /api/backups/latest 응답, 화면의 재조회 요청 유무를 차례로 확인한다.
- **변경 없는 재실행** 새 DB의 첫 실행, 미처리 변경, 소속 직원이 있는 부서의 리비전, 최신 완료 파일 유실·크기 불일치·첫 바이트 읽기 실패을 차례로 배제한다. 모두 해당하지 않으면 SKIPPED가 기대값이다.

## PostgreSQL에서만 따로 확인할 시나리오

테스트 전용 DB와 별도 파일 경로에서 가상 직원으로 진행한다. 신규 DB는 [초기 DDL](../../src/main/resources/hrbank.sql)을 확인한다. 기존 DB에서 #157 변경이 빠졌다면 앱 시작 전에 담당자와 [마이그레이션 SQL](../../src/main/resources/db/157-backup-processed.sql)을 검토한다. 설정은 validate이며 파일을 저장소에 두는 것만으로 적용되지 않는다.

1. **늦은 커밋** 기준 CSV를 만든 뒤 아래 순서로 직원 직함과 부서명을 각각 검증한다.
   1. 세션 A에서 직원 직함을 수정하고 같은 트랜잭션에서 새 UPDATED 변경 이력을 추가한다(`backup_processed = FALSE`). 기존 이력은 수정하지 않는다. 새 이력이 저장된 뒤 커밋을 보류한다. 부서명 시나리오에서는 소속 직원이 있는 부서의 이름과 `backup_revision`을 함께 변경한다.
   2. 다른 부서 직원의 변경을 별도 세션에서 먼저 커밋해 백업이 생략되지 않도록 한다.
   3. `BasicBackupService.executeBackup`에서 `saveEmployeeCsv` 다음의 `completeBackup` 호출 줄에 중단점을 설정한다. 백업 B를 실행하고 해당 호출 **직전**에 멈춘다. 저장된 CSV에 변경 전 값이 있는지 확인한다.
   4. **B가 멈춘 상태에서 A를 커밋한 뒤 B를 재개한다.** B가 완료된 뒤에 A를 커밋하면 완료 처리와 변경 커밋이 겹치는 상황을 검증할 수 없다.
   5. 다음 백업 CSV에서 새 직함 또는 새 부서명을 확인한다. 변경 없이 다시 실행하면 SKIPPED가 기대값이다.
2. **파일 잘림** 테스트용 최신 완료 CSV만 별도로 복사해 둔 뒤 테스트 저장소의 해당 파일 크기를 줄인다. 직원 변경 없이 다시 실행해 새 파일 ID, 다운로드 성공, 행 수와 내용을 확인한다. 크기가 같은 손상은 이 방식의 검증 범위 밖이다.

[경합 수정 PR #186](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/186) · [과거 테스트 #60](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/60#issuecomment-7610088640)

과거 로컬 PostgreSQL 검증에서는 100·500·1,000·10,000명 모두 누락·중복 0건, 재실행 SKIPPED였다. 1만 명에서 약 0.78초, 표본으로 관찰한 프로세스 물리 메모리 증가 약 7.9 MiB는 단일 실행 참고값이다.

**결과 기록 양식** — 커밋 / DB 종류 / 준비 데이터 / 실행 순서 / 기대값 / 실제값 / 미검증 범위 / 관련 이슈
