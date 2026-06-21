package com.dataharvest.infrastructure.remote.tushare;

import com.dataharvest.infrastructure.config.TushareProperties;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TushareClient {

    private static final String FUT_DAILY_FIELDS =
            "ts_code,trade_date,pre_close,pre_settle,open,high,low,close,settle,"
                    + "change1,change2,vol,amount,oi,oi_chg";

    private static final String FUT_WSR_FIELDS =
            "trade_date,symbol,fut_name,warehouse,wh_id,pre_vol,vol,vol_chg,area,"
                    + "year,grade,brand,place,pd,is_ct,unit,exchange";

    private static final String FUT_HOLDING_FIELDS =
            "trade_date,symbol,broker,vol,vol_chg,long_hld,long_chg,short_hld,short_chg,exchange";

    private static final String FUT_BASIC_FIELDS =
            "ts_code,symbol,exchange,name,fut_code,multiplier,trade_unit,per_unit,"
                    + "quote_unit,quote_unit_desc,d_mode_desc,list_date,delist_date,"
                    + "d_month,last_ddate";

    private static final String FUT_SETTLE_FIELDS =
            "ts_code,trade_date,settle,trading_fee_rate,trading_fee,delivery_fee,"
                    + "b_rate,s_rate,long_margin_rate,short_margin_rate";

    private static final String FUT_MAPPING_FIELDS =
            "ts_code,trade_date,mapping_ts_code";

    private final WebClient tushareWebClient;
    private final TushareProperties tushareProperties;

    @Retry(name = "tushare")
    public TushareResponse query(String apiName, Map<String, Object> params, String fields) {
        if (!StringUtils.hasText(tushareProperties.getToken())) {
            throw new IllegalStateException("Tushare token 未配置，请设置环境变量 TUSHARE_TOKEN");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("api_name", apiName);
        body.put("token", tushareProperties.getToken());
        body.put("params", params);
        body.put("fields", fields);

        TushareResponse response = tushareWebClient.post()
                .bodyValue(body)
                .retrieve()
                .bodyToMono(TushareResponse.class)
                .onErrorResume(ex -> {
                    log.error("Tushare 请求失败 api={}", apiName, ex);
                    return Mono.error(ex);
                })
                .block();

        if (response == null) {
            throw new IllegalStateException("Tushare 返回为空");
        }
        if (response.getCode() != 0) {
            throw new IllegalStateException("Tushare 错误: " + response.getMsg());
        }
        return response;
    }

    public TushareResponse futDailyByExchange(String tradeDate, String exchange) {
        return query("fut_daily", Map.of(
                "trade_date", tradeDate,
                "exchange", exchange
        ), FUT_DAILY_FIELDS);
    }

    public TushareResponse futWsrByExchange(String tradeDate, String exchange) {
        return query("fut_wsr", Map.of(
                "trade_date", tradeDate,
                "exchange", exchange
        ), FUT_WSR_FIELDS);
    }

    public TushareResponse futHoldingByExchange(String tradeDate, String exchange) {
        return query("fut_holding", Map.of(
                "trade_date", tradeDate,
                "exchange", exchange
        ), FUT_HOLDING_FIELDS);
    }

    public TushareResponse futBasicByExchange(String exchange) {
        Map<String, Object> params = new HashMap<>();
        params.put("exchange", exchange);
        params.put("fut_type", "1");
        return query("fut_basic", params, FUT_BASIC_FIELDS);
    }

    public TushareResponse futSettleByExchange(String tradeDate, String exchange) {
        return query("fut_settle", Map.of(
                "trade_date", tradeDate,
                "exchange", exchange
        ), FUT_SETTLE_FIELDS);
    }

    public TushareResponse futMappingByExchange(String tradeDate, String exchange) {
        return query("fut_mapping", Map.of(
                "trade_date", tradeDate,
                "exchange", exchange
        ), FUT_MAPPING_FIELDS);
    }

    public List<Map<String, Object>> toRecords(TushareResponse response) {
        if (response.getData() == null || response.getData().getItems() == null) {
            return List.of();
        }
        List<String> fields = response.getData().getFields();
        return response.getData().getItems().stream()
                .map(row -> {
                    Map<String, Object> record = new LinkedHashMap<>();
                    for (int i = 0; i < fields.size(); i++) {
                        record.put(fields.get(i), row.get(i));
                    }
                    return record;
                })
                .toList();
    }
}
