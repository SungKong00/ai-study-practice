# Tasks

## 1. 테스트 지원 도구

- [ ] 1.1 `@AcceptanceTest`, `@Verifies`, `ScenarioReportListener`를 추가하고 `junit-platform-launcher`를 `testImplementation`으로 옮긴다.
- [ ] 1.2 `ProductApiTests`를 요구사항별 `*AcceptanceTest`로 나누고 `ProductApi`, `ProductFixtures`로 중복 호출을 정리한다. 시나리오에 없는 검사는 단위 또는 슬라이스 테스트로 옮긴다.

## 2. 자동 규칙

- [ ] 2.1 ArchUnit을 테스트 의존성으로 추가하고 테스트 이름·도구·`@Verifies`·`@Disabled` 사유 규칙을 구현한다.
- [ ] 2.2 컨트롤러의 저장소 직접 의존 규칙을 구현한다.
- [ ] 2.3 기존 코드가 통과하고, 검증용 위반 코드에서 위치와 고치는 법이 출력되는지 확인한다.

## 3. 보고와 연결 판정

- [ ] 3.1 `scripts/report-tests`로 규칙 A~C, 종류별 집계, 경고 신호와 요약 출력을 구현한다.
- [ ] 3.2 상품명 검색 시나리오로 통과, 실패, 미실행, 끊어진 연결, 대상 없는 PR을 확인한다.
- [ ] 3.3 Spring PR 워크플로에 `if: always()` 보고 단계와 실패 시 보고서 아티팩트를 추가하고 `scripts/verify-product-pr`에서 같은 스크립트를 실행한다.

## 4. 문서와 스킬

- [ ] 4.1 `docs/testing.md`에 테스트 결정표와 규칙을 쓰고 AGENTS.md와 `docs/ai-harness.md`에서 연결한다.
- [ ] 4.2 PR 준비 스킬이 요약 파일을 PR 본문에 쓰고, Spring 리뷰 스킬이 반복 지적의 규칙 승격을 제안하도록 갱신한다.
- [ ] 4.3 테스트 구조 결정을 ADR로 기록한다.
- [ ] 4.4 가격 필터 이슈 #9가 구현되면 그 승인 예시를 첫 실제 적용 사례로 연결한다.
