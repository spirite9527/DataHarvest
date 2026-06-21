package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutureDailyEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutureDailyMapper;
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
public class FutureDailyCollectService {

    private static final String TASK_CODE = "FUT_DAILY_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutureDailyMapper odsFutureDailyMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int collect(LocalDate tradeDate) {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货日线-Tushare", tradeDate);
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                String tradeDateStr = tradeDate.format(YYYYMMDD);
                TushareResponse response = tushareClient.futDailyByExchange(tradeDateStr, exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutureDailyEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutureDailyEntity entity = toEntity(record, exchange);
                    if (entity == null || !futuresSymbolFilter.matches(entity.getSymbol())) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货日线采集 exchange={} date={} fetched={} saved={}",
                        exchange, tradeDate, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货日线采集失败 date={}", tradeDate, ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutureDailyEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutureDailyMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutureDailyEntity>()
                        .eq(OdsFutureDailyEntity::getTsCode, entity.getTsCode())
                        .eq(OdsFutureDailyEntity::getTradeDate, entity.getTradeDate()));
    }

    private OdsFutureDailyEntity toEntity(Map<String, Object> record, String exchange) {
        String tsCode = TushareRecordConverter.asString(record.get("ts_code"));
        if (!StringUtils.hasText(tsCode)) {
            return null;
        }

        OdsFutureDailyEntity entity = new OdsFutureDailyEntity();
        entity.setTsCode(tsCode);
        entity.setSymbol(TushareRecordConverter.extractSymbolFromTsCode(tsCode));
        entity.setExchange(exchange);
        entity.setTradeDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("trade_date"))));
        entity.setPreClose(TushareRecordConverter.asDecimal(record.get("pre_close")));
        entity.setPreSettle(TushareRecordConverter.asDecimal(record.get("pre_settle")));
        entity.setOpenPrice(TushareRecordConverter.asDecimal(record.get("open")));
        entity.setHighPrice(TushareRecordConverter.asDecimal(record.get("high")));
        entity.setLowPrice(TushareRecordConverter.asDecimal(record.get("low")));
        entity.setClosePrice(TushareRecordConverter.asDecimal(record.get("close")));
        entity.setSettlePrice(TushareRecordConverter.asDecimal(record.get("settle")));
        entity.setChange1(TushareRecordConverter.asDecimal(record.get("change1")));
        entity.setChange2(TushareRecordConverter.asDecimal(record.get("change2")));
        entity.setVolume(TushareRecordConverter.asLong(record.get("vol")));
        entity.setAmount(TushareRecordConverter.asDecimal(record.get("amount")));
        entity.setOpenInterest(TushareRecordConverter.asLong(record.get("oi")));
        entity.setOiChg(TushareRecordConverter.asLong(record.get("oi_chg")));
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
