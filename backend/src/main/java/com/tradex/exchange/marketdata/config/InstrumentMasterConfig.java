package com.tradex.exchange.marketdata.config;

import java.util.concurrent.Executor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
@EnableScheduling
public class InstrumentMasterConfig {

    @Bean(name = "instrumentMasterExecutor")
    public Executor instrumentMasterExecutor() {

        ThreadPoolTaskExecutor executor =
            new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(1);

        executor.setMaxPoolSize(1);

        executor.setQueueCapacity(2);

        executor.setThreadNamePrefix(
            "instrument-master-"
        );

        executor.setWaitForTasksToCompleteOnShutdown(
            false
        );

        executor.initialize();

        return executor;
    }
}