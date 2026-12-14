# 문서 점검 기록

[KB 홈](../KNOWLEDGE_BASE.md) · 2026-12-14 · develop 4cd09f8 기준 정적 대조

## 중복 문서와 관리 제안

| 저장소 문서 | Wiki용 사본 | 발견 사항 |
| --- | --- | --- |
| [ADR](../adr.md) | [ADR](../wiki/ADR.md) | 내용 동일 |
| [API](../api-reference.md) | [API](../wiki/API.md) | 내용 동일 |
| [컨벤션](../coding-convention.md) | [Convention](../wiki/Convention.md) | 내용 동일 |
| [도메인](../domain-design.md) | [Architecture](../wiki/Architecture.md) | 이미지 경로 등 차이 |
| [기술 스택](../tech-stack.md) | [Tech Stack](../wiki/Tech-Stack.md) | 별도 버전이므로 변경 시 비교 |
| [부서](../department-api-guide.md) | [Department](../wiki/Department-API-Guide.md) | 별도 버전이므로 변경 시 비교 |

왼쪽 문서를 먼저 편집하고 오른쪽의 해당 항목을 함께 검토하는 방식을 제안한다. GitHub Wiki 게시본은 별도로 확인한다. 저장소 내 사본을 지우거나 게시본을 자동으로 덮어쓰지 않는다.

## 불일치와 누락

- README와 도메인 요약의 시각 기반 백업 설명은 #186 이후 구현과 달랐다. 미처리 표시와 파일 상태 기준으로 정정했다. API의 생략 조건에도 예외를 명시했다.
- 컨트롤러 6개의 HTTP 메서드·경로 20개는 API 문서에 모두 있다. 이 대조에는 필드별 유효성 검사와 실제 HTTP 실행이 포함되지 않는다.
- 부서 가이드 외에 여러 도메인의 영향 범위와 관련 테스트를 한 번에 찾기 어려워 [코드 지도](domains.md)와 [증상별 검증표](verification.md)를 추가했다.
- [빌드 설정](../../build.gradle)은 Spring Boot 4.2.0이다. CLAUDE.md의 버전 확정 필요 문구는 팀에서 정리할 항목이다. 권장 패키지 예시와 실제 소스도 구분한다.
- #207로 CLAUDE.md가 들어왔다. pr-description과 issue-requirement-check의 SKILL.md 및 openapi_op.py는 이 커밋에 없다. 이후 #208에서 [두 스킬과 명세 조회 도구](../KNOWLEDGE_BASE.md)를 추가했다. 개인 환경의 자동 로딩 여부는 별도 확인이 필요하다.

## 다음 검토 대상

- 여러 서버가 동시에 실행될 때 공유 저장소와 실행권을 어떻게 관리할지, 작업 중단 후 미연결 파일과 진행 이력을 어떻게 정리할지 합의한다.
- API 변경 시 요청 예시와 오류 응답까지 대조하고, 재배포 후 사용한 커밋과 실제 검증 결과를 기록한다.
