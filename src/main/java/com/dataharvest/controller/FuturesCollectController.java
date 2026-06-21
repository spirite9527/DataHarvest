package com.dataharvest.controller;

import com.dataharvest.application.service.FutBasicSyncService;
import com.dataharvest.application.service.FutureDailyCollectService;
import com.dataharvest.application.service.FutureHoldingCollectService;
import com.dataharvest.application.service.FutureSettleCollectService;
import com.dataharvest.application.service.FutureWsrCollectService;
import com.dataharvest.application.service.FutMappingCollectService;
import com.dataharvest.application.service.FuturesTushareCollectService;
import com.dataharvest.controller.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/collect/futures")
@RequiredArgsConstructor
public class FuturesCollectController {

    private final FuturesTushareCollectService futuresTushareCollectService;
    private final FutureDailyCollectService futureDailyCollectService;
    private final FutureWsrCollectService futureWsrCollectService;
    private final FutureHoldingCollectService futureHoldingCollectService;
    private final FutureSettleCollectService futureSettleCollectService;
    private final FutMappingCollectService futMappingCollectService;
    private final FutBasicSyncService futBasicSyncService;

    @PostMapping("/all")
    public ApiResponse<Map<String, Object>> collectAll(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(futuresTushareCollectService.collectAll(date));
    }

    @PostMapping("/daily")
    public ApiResponse<Map<String, Object>> collectDaily(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(Map.of("tradeDate", date.toString(), "savedCount", futureDailyCollectService.collect(date)));
    }

    @PostMapping("/wsr")
    public ApiResponse<Map<String, Object>> collectWsr(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(Map.of("tradeDate", date.toString(), "savedCount", futureWsrCollectService.collect(date)));
    }

    @PostMapping("/holding")
    public ApiResponse<Map<String, Object>> collectHolding(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(Map.of("tradeDate", date.toString(), "savedCount", futureHoldingCollectService.collect(date)));
    }

    @PostMapping("/settle")
    public ApiResponse<Map<String, Object>> collectSettle(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(Map.of("tradeDate", date.toString(), "savedCount", futureSettleCollectService.collect(date)));
    }

    @PostMapping("/mapping")
    public ApiResponse<Map<String, Object>> collectMapping(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tradeDate) {
        LocalDate date = resolveTradeDate(tradeDate);
        return ApiResponse.ok(Map.of("tradeDate", date.toString(), "savedCount", futMappingCollectService.collect(date)));
    }

    @PostMapping("/basic/sync")
    public ApiResponse<Map<String, Object>> syncBasic() {
        return ApiResponse.ok(Map.of("savedCount", futBasicSyncService.sync()));
    }

    private LocalDate resolveTradeDate(LocalDate tradeDate) {
        return tradeDate != null ? tradeDate : LocalDate.now();
    }
}
