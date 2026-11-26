package com.tradex.exchange.realtime.config;

import java.util.concurrent.Executor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import lombok.extern.slf4j.Slf4j;

@Configuration
@EnableAsync
@Slf4j
public class RealtimeAsyncConfig {

    @Bean(name = "realtimeExecutor")
    public Executor realtimeExecutor() {

        ThreadPoolTaskExecutor executor =
            new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(2);

        executor.setMaxPoolSize(4);

        executor.setQueueCapacity(500);

        executor.setThreadNamePrefix("realtime-");

        executor.setKeepAliveSeconds(60);

        executor.setWaitForTasksToCompleteOnShutdown(true);

        executor.setAwaitTerminationSeconds(15);

        executor.setRejectedExecutionHandler(
            (task, threadPool) -> {

                log.warn(
                    "Realtime event rejected: executor queue is full"
                );
            }
        );

        executor.initialize();

        return executor;
    }
}