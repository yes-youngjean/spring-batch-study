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

## Tasklet

Step에서 단일 작업을 처리할 때 사용하는 인터페이스. `execute()` 메서드에 할 일을 작성한다.

예) `CafeJobTasklet`: 케이크 10개 만들기

```java
@Override
public @Nullable RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
    cakeCount++;

    if (cakeCount >= ORDER_TARGET) {
        cakeCount = 0; // 재실행을 위한 초기화
        return RepeatStatus.FINISHED;
    }

    return RepeatStatus.CONTINUABLE;
}
```

### RepeatStatus

| 반환값 | 의미 |
|---|---|
| `CONTINUABLE` | 작업이 남아 있으므로 `execute()`를 다시 호출 |
| `FINISHED` | 작업이 끝났으므로 Tasklet 종료 |

### while문으로 한 번에 처리하면 안 되는 이유

100만 건을 처리하다가 99만 건째에서 에러가 난다면?

- while문: 전체가 하나의 트랜잭션으로 묶여 모든 데이터를 롤백해야 한다.
- `CONTINUABLE` 반복: `execute()`를 호출할 때마다 트랜잭션이 만들어지므로, 문제가 된 호출의 작업만 롤백된다.

### ResourcelessTransactionManager

DB 작업이 없는 등 트랜잭션을 관리할 필요가 없는 Step에는 `transactionManager` 대신 `new ResourcelessTransactionManager()`를 사용할 수 있다.
