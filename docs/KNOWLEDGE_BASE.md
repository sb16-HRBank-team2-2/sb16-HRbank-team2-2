# HR Bank | 팀 지식 베이스

2026-12-14 · develop 기준 `4cd09f8` · 대상은 개발자, 리뷰어와 AI 도구다.

**처음 참여했다면** [프로젝트 소개와 실행](../README.md) → [도메인 설계](domain-design.md) → [기능별 코드 지도](kb/domains.md) 순으로 읽는다. 버그를 조사할 때는 아래 질문에서 바로 시작한다.

## 어디서 답을 찾을까?

| 질문 | 먼저 볼 자료 | 확인할 근거 |
| --- | --- | --- |
| 직원 수정이 이력·파일·백업에 어떤 영향을 주나? | [기능별 코드 지도](kb/domains.md) | 직원 수정 전후 스냅샷과 파일 삭제 시점 |
| 부서명 변경과 직원 삭제가 통계에도 남나? | [도메인 설계](domain-design.md) | 현재 행과 과거 이력의 구분 |
| 목록의 두 번째 페이지가 빠지는 이유는? | [API 명세](api-reference.md) | [정렬·커서 검증](kb/verification.md) |
| 변경이 없는데도 CSV가 생기는 이유는? | [백업 진단](kb/verification.md) | 미처리 변경, 최근 완료 파일의 가독성 |
| 환경과 DB를 어떻게 맞추나? | [기술 스택](tech-stack.md) · [실행 설정](../src/main/resources/application.yml) | [빌드 버전](../build.gradle) · [신규 DB](../src/main/resources/hrbank.sql) |
| 왜 이런 설계를 선택했나? | [의사결정 기록](adr.md) | 결정 내용과 미결 사항을 구분한다. |
| PR과 리뷰에는 무엇을 남기나? | [코딩 컨벤션](coding-convention.md) · [팀 지침](../CLAUDE.md) | [검증 방법과 기록 양식](kb/verification.md) |
| 백업을 자동으로 삭제하나? | [보관 정책 구현 제안](backup-retention-guide.md) | 제안 문서를 운영 중인 기능으로 인용하지 않는다. |

## 이슈 검토와 PR 작성에 활용하기

1. [요구사항 점검](../.claude/skills/issue-requirement-check/SKILL.md)으로 이슈와 구현을 대조한다. 코드 수정 없이 차이점을 보고한다.
2. [PR 설명 작성](../.claude/skills/pr-description/SKILL.md)으로 점검 결과와 이번 테스트 근거를 정리한다. 기본 결과물은 본문 초안이다.

[OpenAPI 조회 도구](../.claude/skills/issue-requirement-check/scripts/openapi_op.py)는 Python 3 표준 라이브러리만 사용한다. Git Bash에서 저장소 루트를 기준으로 실행한다. 파일 경로는 각자의 명세 위치에 맞게 바꾼다.

```bash
# 로컬 JSON에서 백업 API 목록과 상세 응답을 확인한다. 서버에는 요청하지 않는다.
tool=.claude/skills/issue-requirement-check/scripts/openapi_op.py
spec="$HOME/Downloads/HRBANK_api-docs.json"
python3 -I "$tool" "$spec" --list /api/backups
python3 -I "$tool" "$spec" "GET /api/backups"
```

Windows에서 python3 명령이 없으면 Python 3 실행 파일 경로나 py -3을 사용한다. 아래 요청은 스킬을 자동 인식하지 않는 도구에서도 사용할 수 있다.

**요구사항 대조 · issue-requirement-check**

> docs/KNOWLEDGE_BASE.md에서 이슈와 관련된 기능을 찾아라. 이슈 완료 조건별로 API 계약, 현재 코드의 클래스·메서드, 테스트 근거를 표로 대조하라. 구현과 실행 검증을 구분하고, 미확인 항목에는 재현 절차를 적어라. 코드는 수정하지 마라.

**PR 작성 · pr-description**

> 대상 브랜치와 작업 브랜치의 차이를 확인하고 관련 이슈, 작업 내용, 테스트 결과, 리뷰 요청 사항을 작성하라. 영향받는 다른 기능과 기존 DB 적용 순서를 명시하라. 이전 검증 수치를 이번 실행 결과로 쓰지 마라. 본문 초안만 작성하라.

## 문서 관리 기준

- 요구사항은 이슈와 팀 합의, 현재 동작은 해당 브랜치의 코드와 테스트로 확인한다. 서로 다르면 양쪽 근거를 남기고 담당자와 확인한다.
- 같은 설명을 새 문서에 복제하지 않는다. [문서 점검표](kb/audit.md)에서 원본과 Wiki 대응 관계를 확인한다.
- 기능 변경 PR에는 바뀐 규칙, 이유, 재현 방법, 검증 결과를 함께 갱신한다. 비밀번호, 실직원 데이터, 운영 CSV는 기록하지 않는다.
