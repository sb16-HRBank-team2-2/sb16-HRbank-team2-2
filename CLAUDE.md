# CLAUDE.md

## 테스트 코드 작성 규칙

- 테스트 코드는 Claude가 직접 구현한다. 사용자에게 테스트 작성을 맡기지 않는다.
  - Learning 출력 스타일이 켜져 있어도 테스트 코드에는 `TODO(human)`을 남기거나 "Learn by Doing"으로 작성을 요청하지 않는다.
- 테스트는 항상 서브에이전트(Agent 도구)에게 작성시킨다.
  - 서브에이전트는 맥락 없이 시작하므로 프롬프트에 대상 코드 경로, 기대 동작, 아래 제약 사항을 모두 적어 준다.
  - 서브에이전트는 `src/main` 코드를 수정하지 않고, git add/commit/push를 하지 않는다.
- 서브에이전트가 끝나면 Claude가 최종 검수한 뒤 사용자에게 보고한다. 서브에이전트의 보고를 그대로 전달하지 않는다.
  - 테스트를 직접 다시 실행해 결과를 확인한다.
  - `git status`로 `src/main`이 변경되지 않았는지 확인한다.
  - 테스트 코드를 읽고, 검증(assert) 없이 통과하는 테스트나 기대값을 느슨하게 바꿔 통과시킨 테스트가 없는지 확인한다.
  - 기존 코드 스타일(들여쓰기, import 순서, given/when/then 구조)과 맞는지 확인한다.

## 테스트 환경 참고

- 현재 DB 설정이 없어 `@SpringBootTest`처럼 전체 컨텍스트를 띄우는 테스트는 실패한다 (`HrBankApplicationTests.contextLoads`가 기존부터 실패 중).
- 웹 계층 테스트는 `MockMvcBuilders.standaloneSetup(...)`으로 Spring 컨텍스트 없이 작성한다.
