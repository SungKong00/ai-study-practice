# Design

## Context

PR의 Gradle 테스트는 JUnit XML을 남기고, 로컬 PR 준비(`scripts/verify-product-pr`)는 이슈 원문과 OpenSpec을 확인한다. 테스트는 현재 `ProductApiTests` 하나에 API 동작, 입력 오류, 정렬이 모여 있다. PR 준비 스킬은 기능 PR 안에서 변경을 보관하므로, 같은 PR에서 변경 시나리오가 `openspec/changes/archive/`로 옮겨지고 기준 명세에 합쳐진다.

## Goals / Non-Goals

**Goals**

- 개발자와 AI가 규칙을 기억하지 않아도 기본 도구를 쓰면 규칙에 맞게 작성되고, 어기면 로컬 테스트와 CI가 위치와 고치는 법을 알려준다.
- 연결 정보가 코드와 함께 움직여 이름 변경, 보관, 삭제에도 별도 정리가 필요 없다.
- 로컬 PR 준비와 CI가 같은 스크립트로 같은 판정을 한다.
- 막아야 할 문제와 알려주기만 할 신호를 구분해 도입 부담을 낮춘다.

**Non-Goals**

- 커버리지 비율 기준, 테스트 종류별 Gradle 태스크 분리, 불안정 테스트 재시도. 실제 필요가 생길 때 판단한다.
- 테스트가 합의한 동작을 충분히 확인하는지의 판단. 기존 Spring 리뷰가 맡는다.

## Decisions

### 1. 테스트 종류와 이름

| 종류 | 클래스 이름 | 쓰는 경우 | 허용 도구 |
|---|---|---|---|
| 인수 | `*AcceptanceTest` | OpenSpec 시나리오에 적힌 API 동작 | `@AcceptanceTest` |
| 단위 | `*Test` | 서비스, 도메인의 계산·검증·분기 | JUnit, AssertJ. Spring 컨텍스트 금지 |
| 슬라이스 | `*SliceTest` | JPA 쿼리, JSON 직렬화처럼 한 계층 | `@DataJpaTest`, `@WebMvcTest`, `@JsonTest` |
| 구조 | `*ArchitectureTest` | 의존 방향, 테스트 규칙 | ArchUnit |

- 패키지는 운영 코드와 같은 기능 패키지를 따른다. 인수 테스트 클래스 하나는 OpenSpec Requirement 하나에 대응한다(예: `ProductListAcceptanceTest` ↔ `상품 목록 조회`).
- 같은 조건을 여러 종류로 중복 검사하지 않는다. 경계값의 세부 조합은 단위 테스트에, 승인 예시를 대표하는 경우만 인수 테스트에 둔다.
- 테스트 지원 코드는 `src/test/java/com/example/shop/support/`에 둔다. 기능별 픽스처와 MockMvc 호출 도우미는 `<기능>/fixture/`에 둔다(예: `ProductFixtures`, `ProductApi`).
- 어떤 테스트를 쓸지 고르는 결정표는 `docs/testing.md`에 두고 AGENTS.md에서 연결한다.

### 2. 기본 도구가 규칙을 담는다

- `@AcceptanceTest`는 `@SpringBootTest`, `@AutoConfigureMockMvc`, `@Tag("acceptance")`를 묶은 조합 애너테이션이다. 인수 테스트는 이것만 붙이면 설정이 맞춰진다.
- `@Verifies(spec, scenario)`는 테스트 메서드에 붙여 OpenSpec 기능 이름과 시나리오 제목을 가리킨다. 한 메서드에 여러 개 붙일 수 있다.
- 이슈 번호는 테스트에 쓰지 않는다. 이슈는 처리 후 닫히지만 시나리오는 기준 명세에 남는다. 이슈 번호는 보고 시점에 변경안의 proposal에서 찾는다.
- `ScenarioReportListener`(JUnit Platform `TestExecutionListener`, `META-INF/services`로 등록)가 실행 중 `build/test-results/scenarios.json`에 시나리오, 테스트 식별자, 결과를 기록한다. JUnit XML에는 애너테이션 정보가 없기 때문이다. 이를 위해 `junit-platform-launcher`를 `testImplementation`으로 옮긴다.
- `@ParameterizedTest`는 모든 실행 회차가 성공해야 해당 메서드를 성공으로 본다.

### 3. 자동 검사 위치

| 검사 | 위치 | 실패 시 |
|---|---|---|
| 테스트 클래스 이름이 네 종류 중 하나 | `TestConventionsArchitectureTest` | 실패 |
| `*AcceptanceTest`는 `@AcceptanceTest`를 쓰고 모든 테스트 메서드에 `@Verifies` | 같음 | 실패 |
| `@SpringBootTest`는 `*AcceptanceTest`에서만, 슬라이스 애너테이션은 `*SliceTest`에서만 | 같음 | 실패 |
| `@Disabled`에는 사유 문자열 | 같음 | 실패 |
| 컨트롤러는 저장소에 직접 의존하지 않음 | `LayerArchitectureTest` | 실패 |
| A. 이번 PR의 추가·수정 시나리오마다 성공한 `@Verifies` 테스트 1개 이상 | `scripts/report-tests` | 실패 |
| B. `@Verifies`가 가리키는 시나리오가 기준 명세 또는 진행 중 변경에 존재 | `scripts/report-tests` | 실패, 비슷한 제목 제안 |
| C. 같은 기능 명세 안에서 시나리오 제목 중복 없음 | `scripts/report-tests` | 실패 |
| 연결 테스트가 없는 기존 시나리오, `@Disabled` 목록, 느린 테스트 상위 5개 | `scripts/report-tests` | 경고만 |

- ArchUnit 규칙은 `./gradlew test`에 포함되어 로컬, PR 준비, CI에서 모두 실행된다. 위반 메시지는 위반 클래스, 의존 대상, 고치는 방법을 포함한다.
- 규칙 A의 대상은 설정 목록 없이 PR diff로 정한다. `src/main/`이 바뀌고, 같은 PR에서 추가·수정된 `openspec/changes/**/specs/*/spec.md`(보관 폴더 포함)의 `ADDED`·`MODIFIED` Requirement에 속한 시나리오가 대상이다. 문서나 하네스만 바꾼 PR은 대상이 없다.
- 시나리오가 삭제되거나 제목이 바뀌면 규칙 B가 남은 연결을 찾아낸다. 연결 정보가 코드에 있으므로 보관할 때 옮길 파일이 없다.

### 4. 보고 스크립트와 요약

- `scripts/report-tests <base> <head>`(python3)는 `scenarios.json`, JUnit XML, OpenSpec 파일, git diff를 읽어 규칙 A~C를 판정하고 마크다운 요약을 만든다.
- 요약은 세 부분이다. ① 이번 PR 시나리오별 이슈 번호, 테스트, 결과 ② 종류별 성공/전체 수와 실패 테스트의 메시지 첫 줄 ③ 구조 규칙 위반과 경고 신호. 기존 시나리오 전체 현황은 `<details>`로 접는다.
- `GITHUB_STEP_SUMMARY`가 있으면 그곳에 쓰고, 없으면 `build/reports/test-summary.md`에 쓴다. PR 준비 스킬은 이 파일을 PR 본문의 검증 결과에 사용한다.
- CI는 Gradle 단계 다음에 `if: always()`로 보고 단계를 실행하고, 실패하면 `build/reports/tests/`를 아티팩트로 올린다. 액션은 기존처럼 SHA로 고정한다.
- `scripts/verify-product-pr`는 Gradle 테스트 뒤에 같은 스크립트를 실행한다.

### 5. 규칙이 늘어나는 방식

- Spring 리뷰 스킬은 지적마다 기계로 검사할 수 있는지 판단한다. 가능한 지적이면 `gh`로 최근 PR 리뷰 의견에서 같은 유형을 찾고, 두 번 이상 반복됐으면 ArchUnit 규칙 추가를 PR 의견으로 제안한다. 규칙 추가 자체는 별도 변경으로 사람이 승인한다.
- 미리 규칙을 늘리지 않는다. 첫 구조 규칙은 `Controller → Service → Repository` 하나다.

## Risks / Trade-offs

- 시나리오 제목이 연결 키라서 제목 수정이 테스트 수정을 요구한다. 규칙 B가 즉시 알려주고 비슷한 제목을 제안해 수정 비용을 줄인다.
- 인수 테스트의 모든 메서드에 `@Verifies`를 요구하므로, 시나리오에 없는 API 검사는 단위 또는 슬라이스 테스트로 옮기거나 시나리오를 추가해야 한다. 명세 밖 동작이 인수 테스트에 쌓이는 것을 막는 의도다.
- 리스너가 실행 기록을 쓰지 못하면 규칙 A가 모든 시나리오를 미실행으로 판정한다. 이 경우 요약에 기록 파일 누락을 원인으로 표시한다.
- 테스트 구조 결정은 여러 기능에 영향을 주므로 ADR로 남긴다.
