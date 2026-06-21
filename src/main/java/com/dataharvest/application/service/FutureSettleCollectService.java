package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutureSettleEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutureSettleMapper;
import com.dataharvest.infrastructure.remote.tushare.TushareClient;
import com.dataharvest.infrastructure.remote.tushare.TushareRecordConverter;
import com.dataharvest.infrastructure.remote.tushare.TushareResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.dataharvest.infrastructure.remote.tushare.TushareRecordConverter.YYYYMMDD;

@Slf4j
@Service
@RequiredArgsConstructor
public class FutureSettleCollectService {

    private static final String TASK_CODE = "FUT_SETTLE_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutureSettleMapper odsFutureSettleMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int collect(LocalDate tradeDate) {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货结算参数-Tushare", tradeDate);
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                String tradeDateStr = tradeDate.format(YYYYMMDD);
                TushareResponse response = tushareClient.futSettleByExchange(tradeDateStr, exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutureSettleEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutureSettleEntity entity = toEntity(record, exchange);
                    if (entity == null || !futuresSymbolFilter.matches(entity.getSymbol())) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货结算参数采集 exchange={} date={} fetched={} saved={}",
                        exchange, tradeDate, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货结算参数采集失败 date={}", tradeDate, ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutureSettleEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutureSettleMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutureSettleEntity>()
                        .eq(OdsFutureSettleEntity::getTsCode, entity.getTsCode())
                        .eq(OdsFutureSettleEntity::getTradeDate, entity.getTradeDate()));
    }

    private OdsFutureSettleEntity toEntity(Map<String, Object> record, String exchange) {
        String tsCode = TushareRecordConverter.asString(record.get("ts_code"));
        if (!StringUtils.hasText(tsCode)) {
            return null;
        }

        OdsFutureSettleEntity entity = new OdsFutureSettleEntity();
        entity.setTsCode(tsCode);
        entity.setSymbol(TushareRecordConverter.extractSymbolFromTsCode(tsCode));
        entity.setTradeDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("trade_date"))));
        entity.setSettle(TushareRecordConverter.asDecimal(record.get("settle")));
        entity.setTradingFeeRate(TushareRecordConverter.asDecimal(record.get("trading_fee_rate")));
        entity.setTradingFee(TushareRecordConverter.asDecimal(record.get("trading_fee")));
        entity.setDeliveryFee(TushareRecordConverter.asDecimal(record.get("delivery_fee")));
        entity.setBRate(TushareRecordConverter.asDecimal(record.get("b_rate")));
        entity.setSRate(TushareRecordConverter.asDecimal(record.get("s_rate")));
        entity.setLongMarginRate(TushareRecordConverter.asDecimal(record.get("long_margin_rate")));
        entity.setShortMarginRate(TushareRecordConverter.asDecimal(record.get("short_margin_rate")));
        entity.setExchange(exchange);
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
