# HR Bank

직원과 부서 관리부터 변경 이력, 인력 현황, 데이터 백업까지 지원하는 인사 관리 서비스입니다.

> 직원 정보의 변경 이력을 추적하고 대시보드에서 인력 현황을 확인할 수 있습니다. 직원 데이터는 수동·예약 백업으로 CSV에 보존합니다.

<details open>
<summary>Table of Contents</summary>

- [Contributors](#contributors)
- [Built With](#built-with)
- [Getting Started](#getting-started)
- [Features](#features)
- [Technical Challenges](#technical-challenges)
- [Wiki](#wiki)

</details>

## Contributors

<table>
  <tr>
    <th><a href="https://github.com/kimjita">kimjita</a></th>
    <th><a href="https://github.com/sehun-p-ark">sehun-p-ark</a></th>
    <th><a href="https://github.com/haminyeong">haminyeong</a></th>
    <th><a href="https://github.com/GR0R14">GR0R14</a></th>
    <th><a href="https://github.com/ksj1119">ksj1119</a></th>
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
    <td align="center"><a href="https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/86">공통 파일 관리</a></td>
  </tr>
</table>

## Built With

### Backend

![Java 21](https://img.shields.io/badge/Java%2021-b45309?style=flat-square&logo=openjdk&logoColor=white) ![Spring Boot 4.2.0](https://img.shields.io/badge/Spring%20Boot%204.2.0-548229?style=flat-square&logo=springboot&logoColor=white) ![Spring MVC](https://img.shields.io/badge/Spring%20MVC-548229?style=flat-square&logo=spring&logoColor=white) ![Spring Data JPA](https://img.shields.io/badge/Spring%20Data%20JPA-548229?style=flat-square&logo=spring&logoColor=white) ![QueryDSL 7.7](https://img.shields.io/badge/QueryDSL%207.7-0866a1?style=flat-square) ![MapStruct 1.6.3](https://img.shields.io/badge/MapStruct%201.6.3-334155?style=flat-square) ![Lombok](https://img.shields.io/badge/Lombok-9f1239?style=flat-square)

### Database · Build · Test

![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169e1?style=flat-square&logo=postgresql&logoColor=white) ![H2 (test)](https://img.shields.io/badge/H2%20(test)-0f4c5c?style=flat-square) ![Gradle Wrapper](https://img.shields.io/badge/Gradle%20Wrapper-02303a?style=flat-square&logo=gradle&logoColor=white) ![JUnit 5](https://img.shields.io/badge/JUnit%205-24853a?style=flat-square&logo=junit5&logoColor=white) ![Mockito](https://img.shields.io/badge/Mockito-334155?style=flat-square) ![MockMvc](https://img.shields.io/badge/MockMvc-548229?style=flat-square&logo=spring&logoColor=white)

### Frontend · Collaboration

![Codeit Static Frontend](https://img.shields.io/badge/Codeit%20Static%20Frontend-4338ca?style=flat-square) ![Git](https://img.shields.io/badge/Git-b33c21?style=flat-square&logo=git&logoColor=white) ![GitHub](https://img.shields.io/badge/GitHub-181717?style=flat-square&logo=github&logoColor=white) ![CodeRabbit](https://img.shields.io/badge/CodeRabbit-c75016?style=flat-square&logo=coderabbit&logoColor=white) ![Discord](https://img.shields.io/badge/Discord-5865f2?style=flat-square&logo=discord&logoColor=white) ![Notion](https://img.shields.io/badge/Notion-111111?style=flat-square&logo=notion&logoColor=white)

## Getting Started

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

## Features

| 기능 | 화면과 API에서 할 수 있는 일 | 대표 API |
|---|---|---|
| 직원 관리 | 직원과 프로필 이미지를 등록·수정하고 사번, 부서, 직함, 입사일, 상태 등으로 검색합니다. | `/api/employees` |
| 부서 관리 | 부서를 등록·조회·수정·삭제하고 이름·설명으로 검색합니다. 소속 직원이 있으면 삭제를 제한합니다. | `/api/departments` |
| 직원 변경 이력 | 등록·수정·삭제 이력을 조회합니다. 변경 전후 값과 요청자 IP를 확인할 수 있습니다. | `/api/change-logs` |
| 파일 관리 | 프로필, 백업 CSV, 실패 로그를 공통 파일 서비스에 저장하고 파일 ID로 다운로드합니다. | `GET /api/files/{id}/download` |
| 데이터 백업 | 수동·예약 백업을 실행하고, 변경이 없으면 생략합니다. 상태별 이력 검색과 최신 완료 이력 조회를 지원합니다. | `/api/backups`, `/api/backups/latest` |
| 대시보드 | 조건에 맞는 직원 수, 기간 단위별 인원 추이, 부서·직함별 인원 분포를 확인합니다. | `/api/employees/count`, `/api/employees/stats/*` |

제공 프론트가 Spring Boot의 REST API를 호출합니다. API 계층은 요청을 검증하고, 서비스는 업무 규칙과 트랜잭션을 처리합니다. 저장소는 JPA와 QueryDSL로 PostgreSQL을 조회하고, 공통 파일 서비스는 파일 메타데이터와 실제 파일을 관리합니다.

## Technical Challenges

### 직원 등록과 목록 조회

직원 등록은 PostgreSQL 시퀀스로 사번 생성에 필요한 증가값을 얻습니다. 목록 조회는 QueryDSL에 검색 조건과 커서를 함께 적용합니다. 이름·사번·입사일이 같으면 직원 ID로 순서를 정하고, 소속 부서를 fetch join해 목록에서 직원마다 부서를 별도로 조회하는 일을 피합니다. [직원 등록 PR #122](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/122) · [직원 목록 PR #151](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/151)

### 부서 삭제 제약과 날짜·문자열 커서

부서를 삭제하기 전에 소속 직원이 있는지 확인합니다. 목록 검색은 부서 이름과 설명을 대상으로 하고, 정렬 필드에 따라 이름 커서는 문자열로, 설립일 커서는 날짜로 비교합니다. 정렬값이 같으면 부서 ID로 다음 위치를 결정합니다. [부서 검색 PR #150](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/150)

### 직원 정보가 달라져도 읽을 수 있는 변경 이력

직원 등록·수정·삭제를 추적할 수 있도록 변경 시점의 사번과 이름을 이력에 보존하고, 수정한 항목은 변경 전후 값을 따로 저장합니다. 직원이 삭제된 뒤에도 남은 이력을 검색하고 상세를 읽을 수 있습니다. [변경 스냅샷 PR #130](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/130) · [목록 PR #125](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/125)

### DB 트랜잭션과 실제 파일의 정리 시점

공통 파일 서비스는 파일 저장 후 메타데이터 트랜잭션이 롤백되면 작성한 파일을 정리하도록 시도합니다. 삭제 요청에서는 메타데이터 삭제가 커밋된 뒤 실제 파일을 지웁니다. 프로필 이미지와 백업 파일이 같은 저장·다운로드 계약을 재사용합니다. [공통 파일 PR #86](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/86)

### 대시보드 집계의 날짜 기준

직원 수 추이는 조회 구간을 일·주·월·분기·연 단위로 나누고, 각 구간의 마지막 날짜에 재직한 인원을 집계합니다. 집계는 현재 DB에 남아 있는 직원 데이터를 기준으로 하므로, 삭제된 직원은 삭제 이전 기간의 인원 집계에서도 제외됩니다. 이전 구간과의 차이·증감률을 계산하며, 부서·직함 분포는 DB에서 그룹별 인원수를 구한 뒤 비율을 계산합니다. [직원 수·분포 PR #170](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/170)

### 대량 직원 데이터를 CSV로 백업

전체 직원 데이터를 메모리에 한 번에 올리는 부담을 줄이기 위해 **최대 500행씩 조회**합니다. 직전 묶음의 마지막 직원 ID부터 다음 조회를 이어가며, CSV는 한 행씩 순차적으로 씁니다.

별도 로컬 PostgreSQL에서 제공 프론트로 직원 100명, 500명, 1,000명, 10,000명의 수동 백업을 검증했습니다. 각 CSV의 데이터 행 수가 원본과 일치했고, 누락·중복·직원 필드 불일치는 모두 0건이었습니다. 변경 없이 다시 실행하면 `SKIPPED`가 기록됐습니다. 10,000명 단일 로컬 실행에서 백업 이력의 시작·종료 시각 차이는 약 **0.78초**, JVM 프로세스 물리 메모리 표본의 직전 대비 최대 증가량은 약 **7.9 MiB**였습니다. 반복 실행과 배포 환경의 성능은 별도 검증 범위입니다. [화면·규모 검증 #60](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/60#issuecomment-7610088640)

### 진행 중 상태를 보여주기 위한 트랜잭션 경계

파일 작업이 끝나기 전에도 화면에서 진행 이력을 조회할 수 있도록 `IN_PROGRESS` 이력을 별도 트랜잭션에서 먼저 커밋합니다. 파일 작업이 끝나면 완료 또는 실패 상태와 결과 파일을 연결합니다. 테스트에서는 바깥 트랜잭션의 롤백 뒤에도 먼저 커밋한 이력이 조회되는지 확인했습니다. [실행 흐름 PR #127](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/127)

### 다음 백업에서 놓치기 쉬운 변경 감지

직원 변경 이력과 소속 직원이 있는 부서의 미처리 변경을 확인합니다. 백업 시작 때 확인한 대상만 성공 시 처리해 늦게 커밋된 변경을 다음 실행에서 감지합니다. 최근 완료 CSV가 없거나 저장된 크기와 실제 크기가 다르거나 첫 바이트를 읽을 수 없을 때도 새로 생성합니다. [경합 수정 PR #186](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/186) · [부서 변경 PR #146](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/146) · [경합 재현 #157](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/issues/157)

### 정렬값이 같은 백업 이력의 페이지 이동

QueryDSL로 선택된 작업자·상태·날짜 조건을 결합하고, 다음 페이지의 시작점을 **정렬값과 마지막 이력 ID**로 판단합니다. 같은 시각을 가진 행이 이어지거나 종료 시각이 비어 있는 경우에도 결과가 빠지거나 중복되지 않는지 검증했습니다. [커서 구현 PR #141](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/pull/141)

## Wiki

[팀 Knowledge Base](docs/KNOWLEDGE_BASE.md) · [GitHub Wiki](https://github.com/sb16-HRBank-team2-2/sb16-HRbank-team2-2/wiki)
