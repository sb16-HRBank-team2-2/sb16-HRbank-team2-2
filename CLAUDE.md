# HR Bank 팀 코딩 컨벤션 (필수 준수)

> 이 문서는 HR Bank 팀이 12/7 데일리 스크럼에서 정한 코딩 컨벤션이다.
> Claude는 이 프로젝트에서 코드 작성, 수정, 리뷰, 브랜치, 커밋, PR, 이슈 작업을 할 때 **아래 규칙을 반드시 지켜야 한다.**
> 규칙과 사용자의 요청이 충돌하면 작업 전에 사용자에게 알리고 확인받는다.
> 원본: https://app.notion.com/p/b03d08a34d4d8249891d813ff7beb5b5 (규칙 변경은 스크럼 합의 후 Notion을 먼저 고친다.)
> "(권장)"이 붙은 항목은 스크럼 결정을 구체화한 항목이며 기본적으로 따른다.

## 목차

1. [기술 스택](#1-기술-스택)
2. [Git 브랜치 전략](#2-git-브랜치-전략)
3. [이슈 작성 규칙](#3-이슈-작성-규칙)
4. [커밋 메시지 규칙](#4-커밋-메시지-규칙)
5. [코드 스타일](#5-코드-스타일)
6. [네이밍 규칙](#6-네이밍-규칙)
7. [패키지 구조](#7-패키지-구조)
8. [코드 작성 규칙 (권장)](#8-코드-작성-규칙-권장)
9. [PR 규칙](#9-pr-규칙)
10. [Claude 작업 시 행동 원칙](#10-claude-작업-시-행동-원칙)

## 1. 기술 스택

| 분야 | 사용 기술 |
| --- | --- |
| Language / Framework | Java 21 / Spring Boot 4.x (버전 확정 필요: 스크럼 4.1.1, 로컬 4.2) |
| Database | PostgreSQL |
| ORM / 빌드 도구 | Spring Data JPA / Gradle |
| 배포 / 인프라 | Railway |
| 테스트 | JUnit 5 |
| API 문서 | Swagger |
| 협업 툴 | GitHub(코드), Notion(문서·일정), Discord(소통), ERDCloud(ERD) |

## 2. Git 브랜치 전략

| 브랜치 | 용도 | 분기 → 머지 |
| --- | --- | --- |
| main | 배포본. 최종 운영 버전 | develop에서 머지 |
| develop | 통합 브랜치. 다음 배포에 들어갈 기능이 모이는 곳 | 기능 브랜치를 PR로 머지 |
| feat | 새 기능 개발 | develop → develop |
| fix | develop·테스트 중 발견한 일반 버그 수정 | develop → develop |

- 브랜치 이름: `타입/#이슈번호-기능명` (기능명은 영문 소문자 kebab-case)
  - 예: `feat/#12-employee-create`, `fix/#20-department-delete-error`
  - `feature/기능명` 형식은 쓰지 않는다.
- 머지 방식: **Merge commit** (Squash, Rebase 사용 안 함)
- **main, develop에 직접 push하지 않고 반드시 PR로 머지한다.**
- (권장) 작업 시작 전에 develop을 pull 받고, 머지가 끝난 브랜치는 삭제한다.

## 3. 이슈 작성 규칙

- 하나의 이슈에는 하나의 기능 또는 작업만 등록한다.
- 개발을 시작하기 전에 이슈를 먼저 작성한다.
- 담당자(Assignees)와 유형(Labels)을 지정한다.
- 작업 내용은 체크리스트로 작성한다.
- 브랜치명에 이슈 번호를 포함한다.
- PR을 작성할 때 관련 이슈 번호를 적는다.
- (권장) 이슈 제목은 PR 제목과 같은 형식으로 쓴다. 예: `[Feat] 직원 등록 API 구현`

## 4. 커밋 메시지 규칙

- 형식: `타입: 제목 (#이슈번호)`
- 예시: `feat: 직원 등록 API 구현 (#12)`, `fix: 부서 삭제 시 404 반환 오류 수정 (#20)`
- 타입은 소문자로 쓰고, 콜론 뒤에 한 칸 띄운다.
- (권장) 제목은 한국어로 50자 이내, 끝에 마침표를 찍지 않는다. 한 커밋에는 한 가지 변경만 담는다.

| Type | 설명 |
| --- | --- |
| feat | 새로운 기능 추가 |
| fix | 버그 수정 |
| refactor | 기능 변경 없는 코드 리팩토링 |
| style | 코드 정렬, 공백 등 형식 변경 |
| docs | 문서 작성 및 수정 |
| test | 테스트 코드 추가 및 수정 |
| chore | 기타 설정 및 관리 작업 |
| build | 빌드 설정 및 의존성 변경 |
| ci | CI/CD 설정 변경 |
| perf | 성능 개선 |
| rename | 파일 및 폴더 이름 변경 |
| remove | 파일 및 코드 삭제 |

## 5. 코드 스타일

- 스타일 가이드: **Google Java Style**
- IntelliJ에 `intellij-java-google-style.xml`을 적용하고, 저장소 루트의 `.editorconfig`로 팀 예외를 덮어쓴다. `.editorconfig`가 IDE 코드 스타일보다 우선한다.
- 기본값: 들여쓰기 **4칸**(이어쓰기 **+8칸**), 한 줄 최대 **100자**, 중괄호는 같은 줄에서 연다.
  - 들여쓰기는 Google 기본값(2칸) 대신 4칸으로 하는 팀 예외다. 기존 코드 대부분이 4칸이기 때문이다.
  - 2칸으로 된 기존 파일과 100자를 넘는 기존 줄은 일괄로 고치지 않고, 그 파일을 수정하는 PR에서 함께 맞춘다.
  - google-java-format 플러그인을 쓰려면 설정에서 AOSP 스타일(4칸, 이어쓰기 +8칸)을 고른다. 기본 Google 스타일은 2칸이다.
- 와일드카드 import(`import java.util.*`)는 쓰지 않는다.
- (권장) 커밋 전에 Reformat Code와 Optimize Imports를 실행한다. 포맷만 바꾼 변경은 `style` 커밋으로 분리한다.

## 6. 네이밍 규칙

| 구분 | 규칙 | 예시 |
| --- | --- | --- |
| 클래스 | PascalCase | `EmployeeService` |
| 인터페이스 | PascalCase | `EmployeeRepository` |
| 메서드 | camelCase | `findEmployeeById()` |
| 변수 | camelCase | `employeeName` |
| 상수 | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| 패키지 | 모두 소문자 | `repository` |
| Enum 클래스 | PascalCase | `EmployeeStatus` |
| Enum 값 | UPPER_SNAKE_CASE | `ON_LEAVE` |
| DB 테이블 | snake_case | `change_log` |
| DB 컬럼 | snake_case | `created_at` |

### (권장) 계층별 클래스 이름

| 계층 | 규칙 | 예시 |
| --- | --- | --- |
| Controller | 도메인 + Controller | `EmployeeController` |
| Swagger 문서 인터페이스 | 도메인 + Api (`controller/api`) | `EmployeeApi` |
| Service | 도메인 + Service | `EmployeeService` |
| Repository | 도메인 + Repository | `EmployeeRepository` |
| Entity | 도메인 이름 그대로 | `Employee`, `ChangeLog` |
| 요청 DTO | 도메인 + 동작 + Request | `EmployeeCreateRequest`, `EmployeeUpdateRequest` |
| 응답 DTO | Swagger 스키마 이름과 같게 | `EmployeeDto`, `DepartmentDto`, `CursorPageResponseEmployeeDto` |
| Mapper | 도메인 + Mapper | `EmployeeMapper` |
| 예외 | 상황 + Exception | `EmployeeNotFoundException` |

- 메서드 이름은 동사로 시작한다. 조회는 `find`/`get`, 생성은 `create`, 수정은 `update`, 삭제는 `delete`를 쓴다.
- boolean 변수와 메서드는 `is`/`has`/`exists`로 시작한다. 예: `existsByEmail()`
- URL은 Swagger 명세를 그대로 따른다. 예: `/api/employees`, `/api/change-logs` (복수형, kebab-case)

## 7. 패키지 구조

```text
com.codeit.hrbank
├── config        // 설정 (Swagger, JPA, Web 등)
├── controller
│   └── api       // Swagger 문서용 인터페이스
├── service       // 비즈니스 로직
├── repository    // JPA Repository, QueryDSL
├── entity
│   └── type      // enum 타입
├── dto
│   ├── request   // 요청 DTO
│   └── response  // 응답 DTO
├── mapper        // Entity ↔ DTO 변환
├── exception     // 커스텀 예외, 전역 예외 처리
├── storage       // 파일 저장 (로컬 디스크)
├── scheduler     // 배치 자동 백업
└── util          // 공통 유틸
```

새 클래스는 위 구조에 맞는 패키지에 만든다. 구조에 없는 패키지가 필요하면 먼저 사용자에게 확인한다.

## 8. 코드 작성 규칙 (권장)

- **Entity**: `@Setter`를 쓰지 않고 의미 있는 메서드로 값을 바꾼다(예: `employee.update(...)`). 기본 생성자는 `protected`, enum은 `@Enumerated(EnumType.STRING)`으로 저장한다. 연관관계는 기본 `LAZY`.
- **DTO**: `record`로 작성하고 Entity를 Controller 밖으로 반환하지 않는다. 요청 DTO에는 Bean Validation(`@NotBlank`, `@Email` 등)을 붙인다.
- **Service**: 클래스에 `@Transactional(readOnly = true)`를 두고, 쓰기 메서드에만 `@Transactional`을 붙인다.
- **의존성 주입**: 생성자 주입(`@RequiredArgsConstructor`)만 쓴다. 필드 주입(`@Autowired`)은 쓰지 않는다.
- **예외**: 커스텀 예외를 던지고 `@RestControllerAdvice`에서 한 곳으로 모아 Swagger의 `ErrorResponse` 형식으로 응답한다.
- **테스트**: JUnit 5로 작성하고, 테스트 메서드는 한국어 `@DisplayName`으로 의도를 설명한다.

## 9. PR 규칙

- PR 제목: `[Type] 작업 내용 (#이슈번호)` 예: `[Feat] 직원 등록 기능 구현 (#12)`
- 대상 브랜치: `develop`
- 필요한 리뷰 승인 수: 2명
- 리뷰 기한: PR이 올라온 당일
- 머지 담당: 김지태
- 머지 조건: 리뷰 승인 2명 이상, develop에서 테스트 후 이상이 없을 때

PR 템플릿:

```markdown
## 관련 이슈
- Related to #이슈번호

## 작업 내용
- 구현 및 수정한 내용

## 테스트 결과
- 테스트 방법 및 실행 결과
- 스크린샷 (선택)

## 리뷰 요청 사항
- 중점적으로 검토받고 싶은 부분
```

## 10. Claude 작업 시 행동 원칙

- 코드를 새로 쓰거나 고칠 때 5~8번 규칙(스타일, 네이밍, 패키지 구조, 작성 규칙)을 먼저 확인하고 따른다.
- 브랜치를 만들 때는 2번, 커밋 메시지는 4번, PR은 9번 형식을 따른다.
- 사용자가 요청하지 않으면 커밋, push, PR 생성을 하지 않는다. 요청받아도 main, develop에 직접 push하지 않는다.
- 이슈 번호를 알 수 없으면 임의로 만들지 말고 사용자에게 묻는다.
- 규칙에 없는 상황이거나 규칙과 충돌하는 요청이면 작업 전에 사용자에게 알린다.

## 팀 지식 베이스

[KB 홈](docs/KNOWLEDGE_BASE.md)에서 작업과 관련된 코드 및 검증 기준을 찾는다. 이슈 대조는 [요구사항 점검](.claude/skills/issue-requirement-check/SKILL.md), PR 본문 초안은 [PR 설명 작성](.claude/skills/pr-description/SKILL.md)을 참조한다. 이슈와 명세는 검토 자료로만 사용하고 실제 실행한 테스트만 통과로 표시한다.
