package com.dataharvest.application.scheduler;

import com.dataharvest.application.service.FuturesTushareCollectService;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Slf4j
@Component
@RequiredArgsConstructor
public class FuturesCollectScheduler {

    private final FuturesTushareCollectService futuresTushareCollectService;
    private final FuturesCollectProperties futuresCollectProperties;

    @Scheduled(cron = "${dataharvest.collect.futures.cron:0 5 16 * * MON-FRI}")
    public void scheduleCollect() {
        if (!futuresCollectProperties.isEnabled()) {
            return;
        }
        LocalDate tradeDate = LocalDate.now();
        log.info("定时任务启动: Tushare 期货全量采集 date={}", tradeDate);
        futuresTushareCollectService.collectAll(tradeDate);
    }
}
