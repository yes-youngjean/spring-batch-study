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

Step이 "언제, 어떤 순서로 실행할지"를 나타내는 단계라면, Tasklet은 그 단계에서 "실제로 할 일"이다.

### 언제 사용할까?

데이터를 읽고, 가공하고, 쓰는 흐름이 필요 없는 단순한 작업에 사용한다.

- 오래된 파일 삭제, 폴더 정리
- 테이블 초기화, SQL이나 프로시저 한 번 실행
- 외부 API 호출, 완료 알림 발송

대량의 데이터를 처리할 때는 청크(Chunk) 방식이 더 적합하다.

| 구분 | Tasklet | Chunk |
|---|---|---|
| 적합한 작업 | 단순한 단일 작업 | 대량 데이터 처리 |
| 구조 | `execute()` 하나에 직접 작성 | 읽기(Reader) → 가공(Processor) → 쓰기(Writer) |
| 트랜잭션 단위 | `execute()` 호출 1회 | 청크 1개 (예: 1,000건) |
| 예시 | 30일 지난 로그 삭제 | 회원 100만 명의 등급 갱신 |

### 예제: 케이크 10개 만들기 (`CafeJobTasklet`)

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

### 예제: 오래된 로그 파일 삭제

`fileCleanupJob`: 파일명의 날짜를 기준으로 30일이 지난 로그를 삭제한다.

| 클래스 | 역할 |
|---|---|
| `LogGenerator` | `./test-logs`에 테스트용 로그 파일 생성 |
| `FileCleanupTasklet` | 오래된 로그를 찾아 삭제 |
| `FileCleanupConfig` | Job, Step, Tasklet을 Bean으로 등록 |

`execute()`의 처리 순서

1. 폴더의 파일 목록을 가져온다. 폴더가 없으면 바로 `FINISHED`를 반환한다.
2. `.log` 파일만 골라 파일명에서 날짜를 추출한다. (`access_2026-01-26.log` → `2026-01-26`)
3. 날짜가 기준일(오늘 - 30일)보다 이전이면 삭제한다.
4. 날짜를 읽을 수 없는 파일은 건너뛴다.
5. 모든 파일을 확인하면 `FINISHED`를 반환한다.

`LogGenerator`가 만든 파일의 처리 결과

| 파일 | 결과 |
|---|---|
| `access` (오늘, 2일 전) | 유지 |
| `service` (50일 전, 100일 전) | 삭제 |
| `system_config.conf` | 유지 (`.log` 파일이 아님) |

### Tasklet을 Step에 등록하기

Tasklet은 혼자 실행되지 않고, Step에 등록해야 실행된다.

```java
@Bean
public Step fileCleanupStep() {
    return new StepBuilder("fileCleanupStep", jobRepository)
            .tasklet(fileCleanupTasklet(), transactionManager)
            .build();
}

@Bean
public Tasklet fileCleanupTasklet() {
    return new FileCleanupTasklet("./test-logs", 30);
}
```

폴더 경로와 보관 기간을 생성자로 받으므로, 값만 바꿔 다른 폴더에도 재사용할 수 있다.

### Tasklet 작성 방식 비교

| 방식 | 예제 | 특징 |
|---|---|---|
| 람다 | `CafeJobConfig` | 간단한 작업을 Step 안에 바로 작성 |
| `@Component` 클래스 | `CafeJobTasklet` | 로직을 분리하고 자동으로 Bean 등록 |
| 일반 클래스 + `@Bean` | `FileCleanupTasklet` | 로직을 분리하고 설정값을 생성자로 전달 |

### 카페 예제와의 차이

- `CafeJobTasklet`: `CONTINUABLE`로 `execute()`를 여러 번 호출한다.
- `FileCleanupTasklet`: `execute()` 한 번에 모든 파일을 처리하고 `FINISHED`를 반환한다.

> 파일 삭제는 DB 작업이 아니므로 트랜잭션이 롤백되어도 삭제된 파일은 복구되지 않는다.

### 실행 방법

Job이 두 개 이상이면 실행할 Job의 이름을 지정해야 한다.

```bash
./gradlew bootRun --args='--spring.batch.job.name=fileCleanupJob'
```
