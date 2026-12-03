## Why

[승인된 요청 #9](https://github.com/SungKong00/ai-study-practice/issues/9)는 사용자가 전체 목록이나 이름 검색 결과를 본 뒤 가격을 직접 비교해야 하는 불편을 줄이려 한다.

## What Changes

상품 목록에 선택적 `maxPrice` 가격 상한 필터를 추가한다. 상한과 같은 가격은 포함하고, 이름 검색과 가격 정렬과 함께 적용한다. 기존 응답 형식과 정렬 규칙은 유지한다.

## Capabilities

### New Capabilities

### Modified Capabilities

- `product-catalog` — 가격 상한으로 상품 목록을 제한한다.

## Impact

목록 컨트롤러, 조회 서비스, JPA 저장소, API 테스트와 README의 API 설명을 변경한다.
