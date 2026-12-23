# Spring Batch 핵심 개념

## 배치 처리란?

대량의 데이터를 정해진 시간에 자동으로 일괄 처리하고 결과를 출력하는 방식

## 핵심 컴포넌트

| 컴포넌트 | 비유 | 역할 |
|---|---|---|
| Job | 일감 | 배치 작업 전체 |
| Step | 단계 | Job을 구성하는 각각의 처리 단계 |
| JobRepository | 기록원 | 배치 실행 관련 메타데이터를 저장하고 관리 |
| JobOperator | 운영자 | Job을 구동 |

### Job과 Step

Job은 하나 이상의 Step으로 구성된다.

예) `cafeJob`

1. `openCafeStep`: 카페 문 열기
2. `makeCoffeeStep`: 커피 5잔 만들기
3. `closeCafeStep`: 마감 청소 및 퇴근

### JobRepository

- 메타데이터(배치의 여러 정보를 가지고 있는 데이터)를 저장하고 기록하는 장치
- 스프링 배치에서 배치 실행 관련 메타데이터를 저장하고 관리하는 핵심 컴포넌트

### JobOperator

- Job을 구동시키는 컴포넌트로, 중지와 재시작도 담당한다.
- Spring Batch 5까지: `JobLauncher`를 사용하여 Job을 구동시킨다.
- Spring Batch 6부터: `JobOperator`가 `JobLauncher`를 상속하여 직접 Job을 구동한다. `JobLauncher`는 deprecated(제거 예정)되었다.

> 이 프로젝트는 Spring Batch 6.1.1을 사용한다.
