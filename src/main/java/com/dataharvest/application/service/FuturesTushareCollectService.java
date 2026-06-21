package com.dataharvest.application.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class FuturesTushareCollectService {

    private final FutureDailyCollectService futureDailyCollectService;
    private final FutureWsrCollectService futureWsrCollectService;
    private final FutureHoldingCollectService futureHoldingCollectService;
    private final FutureSettleCollectService futureSettleCollectService;
    private final FutMappingCollectService futMappingCollectService;

    public Map<String, Object> collectAll(LocalDate tradeDate) {
        log.info("开始 Tushare 期货全量采集 tradeDate={}", tradeDate);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tradeDate", tradeDate.toString());
        result.put("dailyCount", futureDailyCollectService.collect(tradeDate));
        result.put("wsrCount", futureWsrCollectService.collect(tradeDate));
        result.put("holdingCount", futureHoldingCollectService.collect(tradeDate));
        result.put("settleCount", futureSettleCollectService.collect(tradeDate));
        result.put("mappingCount", futMappingCollectService.collect(tradeDate));
        log.info("Tushare 期货全量采集完成 tradeDate={} result={}", tradeDate, result);
        return result;
    }
}
