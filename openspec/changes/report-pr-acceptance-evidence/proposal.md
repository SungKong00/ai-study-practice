# Proposal

## Why

현재 Spring PR 검사는 전체 테스트의 성공 여부만 보여준다. 리뷰어는 기획자가 승인한 예시를 어떤 테스트가 검증했는지 이슈, 명세, 테스트 결과를 직접 대조해 찾는다. 테스트가 늘어날수록 테스트 종류, 작성 위치, 연결 정보를 사람이 기억해 관리하기 어렵다. 연결 정보를 별도 목록에 두면 이름 변경, 보관, 동시 수정 때마다 어긋난다.

## What Changes

- 테스트를 인수, 단위, 슬라이스, 구조 테스트로 나누고 종류별 작성 규칙을 ArchUnit과 Gradle 테스트에서 자동 검사한다.
- 인수 테스트에만 `@Verifies`로 OpenSpec 시나리오를 연결한다. 연결 정보는 테스트 코드에 두고 별도 목록 파일을 두지 않는다.
- 하나의 보고 스크립트가 로컬 PR 준비와 CI에서 같은 기준으로 연결 누락, 끊어진 연결, 테스트 실패를 판정하고 PR 검사 요약을 만든다.
- 미연결 시나리오, 건너뛴 테스트, 느린 테스트는 실패 대신 경고로 표시한다.
- 상품 API의 컨트롤러가 저장소에 직접 의존하면 구조 테스트가 실패한다.
- Spring 리뷰에서 기계로 검사할 수 있는 지적이 반복되면 구조 규칙 추가를 제안한다.

## Capabilities

### New Capabilities

- `test-harness`: 테스트 종류별 작성 규칙의 자동 검사, PR 테스트 요약, 경고 신호와 규칙 확장 기준을 정의한다.

### Modified Capabilities

- `spec-evidence`: 승인 예시별 PR 검사 결과의 표시와 실패 기준을 추가한다.

## Impact

- 테스트 지원 코드(`src/test/java/com/example/shop/support/`)와 ArchUnit 테스트 의존성을 추가한다. 기존 `ProductApiTests`를 요구사항별 인수 테스트로 나눈다.
- `scripts/report-tests`를 추가하고 `scripts/verify-product-pr`, Spring PR 워크플로, PR 준비와 Spring 리뷰 스킬, `docs/testing.md`를 갱신한다.
- 상품 API 동작과 런타임 의존성은 바뀌지 않는다.
