# 🏦 HR Bank

### 직원과 부서 관리부터 변경 이력 추적, 데이터 백업까지 한곳에서 관리하는 인사 관리 서비스

> 코드잇 스프린트 Spring 백엔드 16기 Part 2 · 2팀 프로젝트

[서비스 체험](https://sb16-hrbank-team2-2-production-f389a2fd.up.railway.app/#/employees) · [팀 KB](docs/KNOWLEDGE_BASE.md) · [팀 Notion](https://mango-alyssum-640.notion.site/f14d08a34d4d83d4ae0c815d943c6331?pvs=74) · [GitHub Projects](https://github.com/orgs/sb16-HRBank-team2-2/projects/2) · [Wiki](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki) · [API 문서](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/API)

> Railway 체험 서비스는 2026년 12월 16일 만료 예정입니다.

<details open>
<summary><strong>📑 Table of Contents</strong></summary>

- [👥 팀원 구성](#-팀원-구성)
- [📌 프로젝트 소개](#-프로젝트-소개)
- [🛠 기술 스택](#-기술-스택)
- [💻 팀원별 구현 기능 상세](#-팀원별-구현-기능-상세)
- [💡 Technical Challenges](#-technical-challenges)
- [🏗 설계와 협업](#-설계와-협업)
- [📂 파일 구조](#-파일-구조)
- [🌐 구현 홈페이지](#-구현-홈페이지)
- [📝 프로젝트 회고록](#-프로젝트-회고록)

</details>

---

## 👥 팀원 구성

<table>
  <tr>
    <th><a href="https://github.com/kimjita">김지태</a></th>
    <th><a href="https://github.com/sehun-p-ark">박세훈 🚩</a></th>
    <th><a href="https://github.com/haminyeong">하민영</a></th>
    <th><a href="https://github.com/GR0R14">박승원</a></th>
    <th><a href="https://github.com/ksj1119">김신중</a></th>
  </tr>
  <tr>
    <td align="center"><a href="https://github.com/kimjita"><img src="https://avatars.githubusercontent.com/u/106062188?v=4&amp;s=100" width="84" alt="kimjita GitHub 프로필"></a></td>
    <td align="center"><a href="https://github.com/sehun-p-ark"><img src="https://avatars.githubusercontent.com/u/231729046?v=4&amp;s=100" width="84" alt="sehun-p-ark GitHub 프로필"></a></td>
    <td align="center"><a href="https://github.com/haminyeong"><img src="https://avatars.githubusercontent.com/u/212414752?v=4&amp;s=100" width="84" alt="haminyeong GitHub 프로필"></a></td>
    <td align="center"><a href="https://github.com/GR0R14"><img src="https://avatars.githubusercontent.com/u/63802535?v=4&amp;s=100" width="84" alt="GR0R14 GitHub 프로필"></a></td>
    <td align="center"><a href="https://github.com/ksj1119"><img src="https://avatars.githubusercontent.com/u/77234012?v=4&amp;s=100" width="84" alt="ksj1119 GitHub 프로필"></a></td>
  </tr>
  <tr>
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/150">부서 관리</a></td>
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/170">직원 관리 · 대시보드</a></td>
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/125">직원 변경 이력</a></td>
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/162">데이터 백업</a></td>
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/86">통계 · 공통 파일 관리</a></td>
  </tr>
  <tr><td align="center">GitHub 관리</td><td align="center">팀장</td><td align="center">배포</td><td align="center">기록 · 문서 관리</td><td align="center">발표</td></tr>
</table>

---

## 📌 프로젝트 소개

### 기획 배경

여러 엑셀 파일에 인사 정보가 흩어져 있으면 직원 현황을 파악하기 어렵고 누가 언제 무엇을 바꿨는지 확인하기도 어렵습니다. HR Bank는 인사 정보를 한곳에서 관리하고 직원 정보의 변경 전후 값과 백업 이력을 기록합니다.

### 프로젝트 개요

- 프로젝트 기간 — 2026.12.07(월) ~ 2026.12.16(수)
- 개발 인원 — 백엔드 5명
- 프로젝트 유형 — 코드잇 스프린트 Spring 백엔드 초급 프로젝트
- 배포 환경 — Railway

### 주요 사용자

- **인사 담당자**는 직원과 부서를 관리하고, 변경 이력에서 수정 전후 값과 요청 IP를 확인합니다.
- **관리자와 팀장**은 대시보드에서 인력 추이와 부서별 분포, 마지막으로 성공한 백업이 몇 시간 전인지 확인합니다. 가장 최근에 시도한 백업의 상태는 **데이터 백업** 화면의 이력에서 확인합니다.

### 주요 기능

| 기능 | 화면과 API에서 할 수 있는 일 | 대표 API |
|---|---|---|
| 직원 관리 | 직원과 프로필 이미지를 등록·수정하고 사번, 부서, 직함, 입사일, 상태 등으로 검색합니다. | `/api/employees` |
| 부서 관리 | 부서를 등록·조회·수정·삭제하고 이름·설명으로 검색합니다. 소속 직원이 있으면 삭제를 제한합니다. | `/api/departments` |
| 직원 변경 이력 | 등록·수정·삭제 이력을 조회합니다. 변경 전후 값과 요청자 IP를 확인할 수 있습니다. | `/api/change-logs` |
| 파일 관리 | 프로필, 백업 CSV, 실패 로그를 공통 파일 서비스에 저장하고 파일 ID로 다운로드합니다. | `GET /api/files/{id}/download` |
| 데이터 백업 | 수동·예약 백업을 실행합니다. 미처리 변경이 없고 최근 완료 CSV가 검사를 통과하면 생략합니다. 상태별 이력 검색과 최신 완료 이력 조회를 지원합니다. | `/api/backups`, `/api/backups/latest` |
| 대시보드 | 조건에 맞는 직원 수, 기간 단위별 인원 추이, 부서·직함별 인원 분포를 확인합니다. | `/api/employees/count`, `/api/employees/stats/*` |

---

## 🛠 기술 스택

### Backend

![Java 21](https://img.shields.io/badge/Java%2021-b45309?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot 4.2.0](https://img.shields.io/badge/Spring%20Boot%204.2.0-548229?style=flat-square&logo=springboot&logoColor=white) ![Spring MVC](https://img.shields.io/badge/Spring%20MVC-548229?style=flat-square&logo=spring&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-548229?style=flat-square&logo=spring&logoColor=white) ![QueryDSL 7.7](https://img.shields.io/badge/QueryDSL%207.7-0866a1?style=flat-square) ![MapStruct 1.6.3](https://img.shields.io/badge/MapStruct%201.6.3-334155?style=flat-square) ![Lombok](https://img.shields.io/badge/Lombok-9f1239?style=flat-square)

### Database · Build · Test

![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169e1?style=flat-square&logo=postgresql&logoColor=white) ![H2 (test)](https://img.shields.io/badge/H2%20(test)-0f4c5c?style=flat-square) ![Gradle Wrapper](https://img.shields.io/badge/Gradle%20Wrapper-02303a?style=flat-square&logo=gradle&logoColor=white) ![JUnit 5](https://img.shields.io/badge/JUnit%205-24853a?style=flat-square&logo=junit5&logoColor=white) ![Mockito](https://img.shields.io/badge/Mockito-334155?style=flat-square) ![MockMvc](https://img.shields.io/badge/MockMvc-548229?style=flat-square&logo=spring&logoColor=white)

### Frontend · Collaboration

![Codeit Static Frontend](https://img.shields.io/badge/Codeit%20Static%20Frontend-4338ca?style=flat-square) ![Git](https://img.shields.io/badge/Git-b33c21?style=flat-square&logo=git&logoColor=white) ![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white) ![CodeRabbit](https://img.shields.io/badge/CodeRabbit-c75016?style=flat-square&logo=coderabbit&logoColor=white) ![Discord](https://img.shields.io/badge/Discord-5865f2?style=flat-square&logo=discord&logoColor=white) ![Notion](https://img.shields.io/badge/Notion-111111?style=flat-square&logo=notion&logoColor=white)

<details>
<summary>로컬 실행 및 테스트 방법</summary>

Java 21과 PostgreSQL이 필요합니다. 앱은 시작할 때 DB 스키마를 검증합니다(`ddl-auto: validate`).

- **신규 DB** — 빈 `hrbank` 데이터베이스를 만들고 [초기 DDL](src/main/resources/hrbank.sql)을 한 번 적용합니다.
- **기존 DB** — 초기 DDL 실행을 건너뜁니다. #157 이전 스키마라면 앱을 시작하기 전에 [변경 추적 마이그레이션](src/main/resources/db/157-backup-processed.sql)을 검토하고 적용합니다.

```bash
# 신규 DB에서만 실행합니다.
psql -h localhost -U postgres -d hrbank -v ON_ERROR_STOP=1 -f src/main/resources/hrbank.sql
```

```bash
# 신규·기존 DB 공통 실행 설정입니다.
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

</details>

---

## 💻 팀원별 구현 기능 상세

### [김지태 (@kimjita)](https://github.com/kimjita) — 부서 관리, 공통 예외 처리, 자동 백업 스케줄러

- **부서 엔티티와 기반 구성**
    - `Department` 엔티티 설계, JPA Auditing으로 생성·수정 시각 자동 기록
    - 테스트용 H2 환경 도입

- **부서 등록 및 수정 API**
    - 부서명, 설명, 설립일 관리 및 부서명 중복 검증
    - 수정할 때 자기 자신을 중복 검사에서 제외하고 MapStruct로 Entity와 DTO 변환

- **부서 상세 조회 API**
    - 부서 단건 조회 시 소속 직원 수 포함

- **부서 목록 조회 API**
    - QueryDSL로 부서명과 설명을 검색하고 부서명·설립일 기준 커서 페이지네이션 구현
    - `(정렬 값, id)` 복합 커서로 페이지 경계의 누락·중복 방지
    - 정렬 조합마다 복제되던 쿼리를 QueryDSL 동적 조건으로 리팩토링
    - 서브쿼리로 부서별 소속 직원 수 조회

- **부서 삭제 API**
    - 소속 직원이 있는 부서는 삭제를 제한해 참조 무결성 유지

- **공통 예외 처리와 공통 응답**
    - `ErrorCode`, `BusinessException`, `@RestControllerAdvice` 전역 핸들러로 Swagger 명세와 같은 에러 응답 구성
    - 커서 페이지 공용 응답 `CursorPageResponse<T>` 구현

- **자동 백업 스케줄러**
    - `@Scheduled`로 매시 정각에 기존 백업 서비스를 호출하는 자동 백업 구현
    - 실행 주기를 설정값과 환경변수로 바꿀 수 있게 구성

- **테스트와 컨벤션**
    - 부서 서비스 테스트를 기능마다 작성
    - 코딩 컨벤션 문서와 `.editorconfig` 작성, 테스트 코드 given/when/then·BDDMockito 형식으로 일괄 정리


📖 [Department API Guide](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Department-API-Guide)

### [박세훈 (@sehun-p-ark)](https://github.com/sehun-p-ark) — 직원 관리 및 대시보드

- **직원 등록 및 수정 API**
  - PostgreSQL 시퀀스 기반 사원 번호 생성 및 이메일 중복 검증
  - 프로필 이미지 등록·교체와 부서, 직함, 재직 상태 관리

- **직원 검색 및 목록 조회 API**
  - 이름·이메일·부서·직함·입사일·상태를 조합한 QueryDSL 검색 및 커서 페이지네이션
  - Fetch Join으로 소속 부서 정보 함께 조회

- **대시보드 조회 API**
  - 직원 수와 부서·직함별 인원 분포 조회 API 구현에 참여

### [하민영 (@haminyeong)](https://github.com/haminyeong) — 직원 변경 이력 관리

- **직원 변경 이력 저장**
  - 등록·수정·삭제 시 변경 당시 이름과 사번, 요청자 IP, 변경 시각 기록

- **변경 상세 정보 관리**
  - 실제로 바뀐 필드의 변경 전후 값을 비교해 저장하고 직원 삭제 이후에도 이력 보존

- **변경 이력 조회 API**
  - 검색 조건을 조합한 동적 조회, 정렬 및 커서 페이지네이션
  - 이력별 변경 상세 데이터 조회

📖 [Change Log API Guide](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Change_Log-API-Guide)

### [박승원 (@GR0R14)](https://github.com/GR0R14) — 데이터 백업 관리

- **백업 필요 여부 판단**
  - 직원 등록·수정·삭제 이력 및 소속 직원이 있는 부서의 이름 변경 감지
  - 늦게 커밋된 변경은 다음 실행에서 처리하고, 미처리 변경이 없을 때는 최근 완료 CSV를 검사해 생략 여부 결정

- **백업 실행 및 상태 관리**
  - 수동 백업 API와 요청자 IP 기록, 수동·자동 백업 공통 실행 서비스 구현
  - `Semaphore`로 단일 인스턴스 내 중복 실행 방지
  - `REQUIRES_NEW`로 진행 이력을 먼저 커밋하고 비관적 잠금으로 동일 이력의 동시 갱신 방지

- **대용량 CSV 생성 및 파일 관리 연동**
  - 직원 ID 기준 500건 단위 조회와 스트림 기반 순차 작성
  - UTF-8 BOM으로 Excel 한글 호환성 개선
  - 실패 로그 저장과 미연결 파일 정리, 최근 완료 CSV가 없거나 저장 크기가 0 이하이거나 실제 크기와 다르거나 첫 바이트를 읽지 못하면 새 백업 생성

- **백업 이력 조회 API**
  - QueryDSL로 작업자·시작 시간·상태 검색 및 시작 시간·종료 시간·상태 정렬
  - 동일 정렬값과 NULL 종료 시각을 고려한 커서 페이지네이션, 최신 완료 이력 조회

- **테스트 및 데이터 정합성 검증**
  - H2 통합 테스트와 Mockito 단위 테스트
  - PostgreSQL에서 지연 커밋과 최대 10,000명 CSV 누락·중복 검증

📖 [Backup API Guide](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Backup-API-Guide)

### [김신중 (@ksj1119)](https://github.com/ksj1119) — 대시보드·통계 및 공통 파일 관리

- **인원 통계**
  - 기준일 직원 수와 기간별 인원 증감 집계 구현
  - 현재 DB에 남아 있는 직원을 기준으로 집계하므로 삭제된 직원은 과거 인원 집계에서도 제외

- **공통 파일 저장 서비스**
  - 프로필 이미지, 백업 CSV, 실패 로그 저장
  - 메타데이터와 실제 파일을 분리하고 UUID로 저장 경로 생성

- **파일 다운로드 API**
  - 파일 ID로 메타데이터 조회, MIME 타입과 다운로드 응답 헤더 설정
  - 스트림 기반 파일 다운로드

- **파일 정합성 관리**
  - 메타데이터 저장 롤백 시 생성 파일 정리, 삭제 커밋 이후 실제 파일 삭제
  - 저장소 인터페이스로 파일 저장 구현 분리


---

## 💡 Technical Challenges

<details>
<summary><strong>01. 대량 직원 데이터 백업 시 메모리 사용량 관리</strong></summary>

### 문제 상황

직원 전체를 한 번에 조회하면 데이터가 늘수록 메모리 부담이 커집니다.

### 해결 방법

마지막으로 처리한 직원 ID를 기준으로 최대 500건씩 조회하고 CSV에 한 행씩 기록합니다.

### 검증 결과

| 직원 수 | CSV 데이터 행 | 누락 | 중복 | 변경 없는 재실행 |
| ---: | ---: | ---: | ---: | --- |
| 100명 | 100 | 0 | 0 | SKIPPED |
| 500명 | 500 | 0 | 0 | SKIPPED |
| 1,000명 | 1,000 | 0 | 0 | SKIPPED |
| 10,000명 | 10,000 | 0 | 0 | SKIPPED |

10,000명 단일 로컬 PostgreSQL 실행에서 백업은 약 **0.78초** 걸렸고, JVM 프로세스 물리 메모리 표본의 직전 대비 최대 증가량은 약 **7.9 MiB**였습니다. [테스트 결과 #60](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/60)

</details>

<details>
<summary><strong>02. 직원 변경 트랜잭션과 백업 실행 사이의 데이터 누락 방지</strong></summary>

### 문제 상황

변경 시각이 백업 시작보다 빨라도 실제 커밋이 늦어지면 해당 변경을 놓칠 수 있습니다.

### 해결 방법

`backup_processed`와 `backup_revision`으로 직원과 부서의 미처리 변경을 추적합니다. CSV 작성 전에 확인한 변경만 성공 시 처리하고, 이후 커밋된 변경은 다음 백업에서 확인합니다. PostgreSQL에서 CSV 저장 직후 완료 처리 전에 직원 변경을 커밋하고, 다음 CSV에 새 값이 담기는지 검증했습니다. [PR #186](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/186)

</details>

<details>
<summary><strong>03. 커서 페이지네이션의 누락 및 중복 방지</strong></summary>

### 문제 상황

같은 정렬값을 가진 행이 페이지 경계에 걸리면 일부 행을 놓칠 수 있습니다.

### 해결 방법

정렬값과 ID를 함께 비교하고 종료 시각이 NULL인 구간을 별도로 처리합니다. 요청보다 한 건 더 조회해 다음 페이지 유무를 판단합니다.

</details>

<details>
<summary><strong>04. DB 트랜잭션과 파일 시스템의 정합성 유지</strong></summary>

### 문제 상황

DB 롤백만으로 이미 쓴 파일을 지울 수 없습니다.

### 해결 방법

저장 롤백 시 생성 파일을 정리하고 삭제 커밋 후 실제 파일을 지웁니다. 이력 연결에 실패하면 파일 ID를 확보한 경우 미연결 파일 삭제를 시도합니다.

</details>

<details>
<summary><strong>05. 직원 삭제 이후에도 변경 이력 보존</strong></summary>

### 문제 상황

직원을 삭제하면 현재 직원 정보로 과거 변경 내역을 확인하기 어렵습니다.

### 해결 방법

변경 당시 사원 번호와 이름을 보존하고, 수정 항목의 변경 전후 값을 따로 기록합니다.

</details>

<details>
<summary><strong>06. 직원 및 부서 목록 조회 시 N+1 문제 개선</strong></summary>

### 문제 상황

직원별 부서 조회나 부서별 직원 수 집계에서 추가 쿼리가 반복될 수 있습니다.

### 해결 방법

직원 목록은 Fetch Join으로 부서를 함께 읽고 부서 목록은 서브쿼리로 직원 수를 집계합니다. QueryDSL로 동적 검색 조건을 적용합니다.

</details>

---

## 🏗 설계와 협업

오전 9시 스크럼에서 작업 계획을 맞추고 오후 6시에 진행 상황과 막힌 점을 공유했습니다. GitHub Projects의 보드와 로드맵으로 이슈를 관리하고, 팀 Notion에 회의 결과를 기록했습니다. GitHub Issue와 연결한 PR에서 팀원과 CodeRabbit의 리뷰를 거쳐 변경 사항을 반영했습니다.

[작업 보드](https://github.com/orgs/sb16-HRBank-team2-2/projects/2) · [개발 컨벤션](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Convention) · [기술 선정 이유](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Tech-Stack) · [설계 결정 기록](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/ADR)

<details>
<summary>도메인 의존 관계</summary>

![도메인 의존 관계](docs/wiki/module-dependency.png)

</details>

<details>
<summary>데이터베이스 ERD</summary>

![데이터베이스 ERD](https://github.com/user-attachments/assets/61b55c6e-2f7a-4fe5-ac30-51626d4c37c2)

</details>

<details>
<summary>자동 백업 처리 흐름</summary>

![자동 백업 처리 흐름](docs/wiki/backup-flow.png)

</details>

[아키텍처와 배치 처리 설명](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Architecture)

### 팀 지식 베이스와 AI 활용

[팀 KB](docs/KNOWLEDGE_BASE.md)에서 [기능별 코드 지도](docs/kb/domains.md)와 [증상별 검증 절차](docs/kb/verification.md)를 찾을 수 있습니다. 예를 들어 직원 삭제를 수정할 때는 변경 이력 보존, 프로필 파일 정리, 과거 인원 집계와 다음 백업을 함께 확인합니다.

| 작업 | 팀 스킬 | 결과 |
| --- | --- | --- |
| 구현 검토 | [요구사항 대조](.claude/skills/issue-requirement-check/SKILL.md) | 이슈와 OpenAPI 명세를 코드에 대조해 미충족 항목과 검증 근거를 정리합니다. |
| 리뷰 준비 | [PR 설명 작성](.claude/skills/pr-description/SKILL.md) | 변경 범위, 실제 테스트 결과, 리뷰 요청 사항을 PR 초안으로 정리합니다. |

[Claude 지침](CLAUDE.md)과 [Codex 지침](AGENTS.md)은 같은 스킬 원본을 참조합니다. [OpenAPI 조회 도구](.claude/skills/issue-requirement-check/scripts/openapi_op.py)는 Python 3으로 로컬 명세를 읽습니다.

---

## 📂 파일 구조

```text
HRBank
├── .claude/skills              # 요구사항 대조 및 PR 설명 작성
├── docs                       # KB, API 명세, 설계 결정, Wiki용 자료
├── AGENTS.md
├── CLAUDE.md
├── src
│   ├── main
│   │   ├── java/com/codeit/hrbank
│   │   │   ├── config           # 애플리케이션 설정
│   │   │   ├── controller       # REST API 요청 및 응답
│   │   │   ├── dto              # request / response
│   │   │   ├── entity           # JPA 엔티티 및 상태 타입
│   │   │   ├── exception        # 공통 예외 처리
│   │   │   ├── mapper           # Entity ↔ DTO 변환
│   │   │   ├── repository       # JPA 및 QueryDSL
│   │   │   ├── scheduler        # 자동 백업 스케줄러
│   │   │   ├── service          # 서비스 인터페이스
│   │   │   │   └── basic        # 서비스 구현체
│   │   │   ├── storage          # 파일 저장소
│   │   │   │   └── local        # 로컬 파일 저장소
│   │   │   ├── util             # 공통 유틸리티
│   │   │   └── HrBankApplication.java
│   │   └── resources
│   │       ├── db               # DB 마이그레이션
│   │       ├── static           # 제공 프론트엔드 정적 리소스
│   │       ├── application.yml
│   │       └── hrbank.sql
│   └── test/java/com/codeit/hrbank
├── build.gradle
├── gradlew
├── gradlew.bat
├── settings.gradle
└── README.md
```

---

## 🌐 구현 홈페이지

[Railway에서 HR Bank 열기](https://sb16-hrbank-team2-2-production-f389a2fd.up.railway.app/#/employees) · 2026.12.16 만료 예정

### 화면별 체험 가이드

| 대시보드 | 직원 관리 |
| --- | --- |
| 기간 단위를 바꿔 직원 수와 증감률을 비교하고 부서·직함별 분포를 확인합니다. | 부서와 재직 상태를 함께 선택한 뒤 검색 결과에서 직원 상세 정보를 엽니다. |

| 부서 관리 | 변경 이력 | 데이터 백업 |
| --- | --- | --- |
| 부서명이나 설명으로 검색하고 소속 직원 수를 확인합니다. | 사번으로 이력을 찾고 상세 화면에서 변경 전후 값을 비교합니다. | 상태 필터를 해제하고 시작 시간을 내림차순으로 정렬해 첫 행의 작업 상태를 확인합니다. |

주요 기능의 사용 흐름을 한 편의 시연 영상으로 소개할 예정입니다.

---

## 📝 프로젝트 회고록

### 프로젝트를 통해 학습한 내용

- Spring Boot 기반 REST API 설계와 JPA 연관관계 및 트랜잭션 관리
- QueryDSL 동적 쿼리 작성과 커서 페이지네이션
- 동시성 제어와 데이터 정합성 검증
- 단위 테스트와 통합 테스트의 역할 구분
- GitHub Issue·PR 기반 협업 및 코드 리뷰
- Railway 배포와 운영 환경 검증

### 프로젝트 관련 자료

| 자료 | 링크 |
| --- | --- |
| GitHub Wiki | [바로가기](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki) |
| 시스템 아키텍처 | [바로가기](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Architecture) |
| 기술적 의사결정 기록 | [바로가기](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/ADR) |
| API 문서 | [바로가기](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/API) |
| 팀 Notion | [프로젝트 관리 페이지](https://mango-alyssum-640.notion.site/f14d08a34d4d83d4ae0c815d943c6331?pvs=74) |
| 요구사항 | [요구사항 정의서](https://docs.google.com/spreadsheets/d/1OXbZEzoZrrUt4r3PCRrJqbGhdARiHfKba925o4Q4HDI/edit) |
| 화면 설계 | [Figma](https://www.figma.com/design/upRG6mxvfQnYZSdboRwh6H/HRBank?node-id=0-1&p=f) |
| ERD | [위키에서 보기](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki/Architecture#2-erd) |
| API 명세 | [코드잇 제공 Swagger](http://sprint-project-1196140422.ap-northeast-2.elb.amazonaws.com/sb/hrbank/api/swagger-ui/index.html) |
