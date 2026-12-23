package com.system.batch.sy_batch_system.chap03;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CafeJobTasklet implements Tasklet {

    private int cakeCount = 0;                      // 지금 만든 케이스
    private final int ORDER_TARGET = 10;            // 앞으로 만들 케이크

    // while문과 달리 execute는 한번 실행될 때마다 한번 트랜잭션을 만들어낸다.
    // 따라서 문제된 데이터만 롤백하면 된다.
    @Override
    public @Nullable RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {

        cakeCount++;
        log.info("케이크를 만들고 있습니다. ({} / {})", cakeCount, ORDER_TARGET);

        if (cakeCount >= ORDER_TARGET) {
            log.info("목표한 모든 케이크를 다 만들었습니다. 가게를 오픈하세요");
            cakeCount = 0; // 재실행을 위한 초기화
            return RepeatStatus.FINISHED;
        }

        return RepeatStatus.CONTINUABLE;
    }
}
