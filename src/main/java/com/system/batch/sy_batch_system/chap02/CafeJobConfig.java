package com.system.batch.sy_batch_system.chap02;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@RequiredArgsConstructor
public class CafeJobConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    private int coffeeCount = 0;
    private final int MAX_ORDER = 5;

    //1. 카페 문 열기         => openCafeStep
    //2. 커피 만들기 (5잔)     => makeCoffeeStep
    //3. 마감 청소 및 퇴근     => closeCafeStep


    //=> 각 Step을 아우르는 Job이 필요함
    @Bean
    public Job cafeJob() {
        return new JobBuilder("cafeJob", jobRepository)
                .start(openCafeStep())
                .next(makeCoffeeStep())
                .next(closeCafeStep())
                .build();
    }


    @Bean //Job이든 Step이든 Bean으로 등록되어야 함!
    public Step openCafeStep() {
        return new StepBuilder("openCafeStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("[오픈] 카페 문을 열고 머신을 예열합니다.");
                    return RepeatStatus.FINISHED; // 이 Step은 다 끝났다는 뜻
                }, transactionManager)
                .build();
    }

    /*
    * 그런데 만약 트랜잭션을 구분해야 할 필요가 없는 경우에는?
    * transactionManager 대신에 new ResourcelessTransactionManager()를 사용하면 된다!
    * */

    @Bean
    public Step makeCoffeeStep() {
        return new StepBuilder("makeCoffeeStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    coffeeCount++;
                    System.out.println("[제조] 아메리카노 " + coffeeCount + "잔 째 완성!");

                    if (coffeeCount < MAX_ORDER) {
                        return RepeatStatus.CONTINUABLE;
                    } else {
                        System.out.println("[완료] 주문하신 커피 " + MAX_ORDER + "잔 나왔습니다.");
                        return RepeatStatus.FINISHED;
                    }
                }, transactionManager)
                .build();
    }


    @Bean
    public Step closeCafeStep() {
        return new StepBuilder("closeCafeStep", jobRepository)
                .tasklet((contribution, chunkContext) -> {
                    System.out.println("[마감] 청소를 다 하고 퇴근합니다.");
                    return RepeatStatus.FINISHED;
                }, transactionManager)
                .build();
    }
}
