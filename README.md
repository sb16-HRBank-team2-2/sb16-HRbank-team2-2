# HR Bank

HR Bank는 직원과 부서 정보를 관리하고, 직원 정보의 변경 이력과 데이터 백업을 확인할 수 있는 인사 관리 시스템입니다.

- [팀원](#팀원)
- [기술 스택](#기술-스택)
- [로컬 실행](#로컬-실행)
- [주요 기능](#주요-기능)
- [Technical Challenges](#technical-challenges)
- [Wiki](#wiki)

## 팀원

<!-- 팀에서 확인한 이름, GitHub 프로필, 담당 기능을 추가합니다. -->

## 기술 스택

| 영역 | 기술 |
|---|---|
| Backend | Java 21, Spring Boot, Spring MVC, Spring Data JPA, QueryDSL |
| Build | Gradle Wrapper |
| Database | PostgreSQL, 테스트용 H2 |
| Test | JUnit 5, Mockito, MockMvc |
| Frontend | 코드잇 제공 정적 리소스 |
| Collaboration | GitHub Issues, Pull Requests, CodeRabbit, Notion, Discord |

## 로컬 실행

Java 21과 PostgreSQL이 필요합니다. 로컬 PostgreSQL에 `hrbank` 데이터베이스를 만들고, **새 DB에 한 번** `src/main/resources/hrbank.sql`을 적용합니다. 애플리케이션은 시작할 때 기존 스키마가 엔티티 매핑과 일치하는지 검증합니다.

```bash
psql -h localhost -U postgres -d hrbank -v ON_ERROR_STOP=1 -f src/main/resources/hrbank.sql

export DB_URL='jdbc:postgresql://localhost:5432/hrbank'
export DB_USERNAME='postgres'
read -rsp 'PostgreSQL password: ' DB_PASSWORD
export DB_PASSWORD
printf '\n'

./gradlew bootRun
```

브라우저에서 [로컬 HR Bank](http://localhost:8080/)를 엽니다. 제공 프론트와 API는 같은 서버에서 제공됩니다. 파일 저장 위치는 `HRBANK_STORAGE_ROOT`, 자동 백업 주기는 `HRBANK_BACKUP_CRON`으로 설정할 수 있습니다. 기본 스케줄은 매시 정각이며, 수동 테스트 중에는 값을 `-`로 설정해 예약 실행을 끌 수 있습니다.

```bash
./gradlew test
./gradlew build
```

## 주요 기능

| 기능 | 설명 |
|---|---|
| 직원·부서 관리 | 직원과 부서 등록·조회·수정·삭제, 직원 검색과 정렬 |
| 직원 수정 이력 | 등록·수정·삭제 기록과 변경 상세 조회 |
| 파일 관리 | 프로필 이미지, 백업 CSV, 실패 로그 저장 및 다운로드 |
| 데이터 백업 | 수동·예약 백업, 변경 없을 때 생략, 이력 검색·정렬·커서 페이지네이션 |
| 대시보드 | 직원 수 및 추이, 부서·직함별 분포, 마지막 백업 정보 |

## Technical Challenges

### 대량 직원 데이터를 CSV로 백업

전체 직원 데이터를 메모리에 한 번에 올리는 부담을 줄이기 위해 **최대 500행씩 조회**합니다. 직전 묶음의 마지막 직원 ID부터 다음 조회를 이어가며, CSV는 한 행씩 순차적으로 씁니다.

별도 로컬 PostgreSQL에서 제공 프론트로 직원 100명, 500명, 1,000명, 10,000명의 수동 백업을 검증했습니다. 각 CSV의 데이터 행 수가 원본과 일치했고, 누락·중복·직원 필드 불일치는 모두 0건이었습니다. 변경 없이 다시 실행하면 `SKIPPED`가 기록됐습니다. 10,000명 단일 로컬 실행에서 백업 이력의 시작·종료 시각 차이는 약 **0.78초**, JVM 프로세스 물리 메모리 표본의 직전 대비 최대 증가량은 약 **7.9 MiB**였습니다. 반복 실행과 배포 환경의 성능은 별도 검증 범위입니다. [화면·규모 검증 #60](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/60#issuecomment-7610088640)

### 진행 중 상태를 보여주기 위한 트랜잭션 경계

파일 작업이 끝나기 전에도 화면에서 진행 이력을 조회할 수 있도록 `IN_PROGRESS` 이력을 별도 트랜잭션에서 먼저 커밋합니다. 파일 작업이 끝나면 완료 또는 실패 상태와 결과 파일을 연결합니다. 테스트에서는 바깥 트랜잭션의 롤백 뒤에도 먼저 커밋한 이력이 조회되는지 확인했습니다. [실행 흐름 PR #127](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/127)

### 다음 백업에서 놓치기 쉬운 변경 감지

직원 삭제도 감지할 수 있도록 직원 변경 이력을 확인하고, 마지막으로 성공한 백업의 **시작 시각**부터 변화를 살핍니다. 소속 직원이 있는 부서의 변경은 기존 부서 수정 시각을 사용해 감지합니다. 변경 시각 기록과 DB 커밋 시점이 어긋나 백업이 생략되는 경합은 PostgreSQL에서 별도로 재현했습니다. [부서 변경 PR #146](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/146) · [경합 재현 #157](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/157)

### 정렬값이 같은 백업 이력의 페이지 이동

QueryDSL로 선택된 작업자·상태·날짜 조건을 결합하고, 다음 페이지의 시작점을 **정렬값과 마지막 이력 ID**로 판단합니다. 같은 시각을 가진 행이 이어지거나 종료 시각이 비어 있는 경우에도 결과가 빠지거나 중복되지 않는지 검증했습니다. [커서 구현 PR #141](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/141)

## Wiki

상세 설계와 검증 절차는 GitHub Wiki를 구성한 뒤 연결합니다.
