package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutureWsrEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutureWsrMapper;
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
public class FutureWsrCollectService {

    private static final String TASK_CODE = "FUT_WSR_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutureWsrMapper odsFutureWsrMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int collect(LocalDate tradeDate) {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货仓单-Tushare", tradeDate);
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                String tradeDateStr = tradeDate.format(YYYYMMDD);
                TushareResponse response = tushareClient.futWsrByExchange(tradeDateStr, exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutureWsrEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutureWsrEntity entity = toEntity(record, exchange);
                    if (entity == null || !futuresSymbolFilter.matches(entity.getSymbol())) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货仓单采集 exchange={} date={} fetched={} saved={}",
                        exchange, tradeDate, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货仓单采集失败 date={}", tradeDate, ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutureWsrEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutureWsrMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutureWsrEntity>()
                        .eq(OdsFutureWsrEntity::getTradeDate, entity.getTradeDate())
                        .eq(OdsFutureWsrEntity::getSymbol, entity.getSymbol())
                        .eq(OdsFutureWsrEntity::getWarehouse, entity.getWarehouse())
                        .eq(OdsFutureWsrEntity::getExchange, entity.getExchange())
                        .eq(OdsFutureWsrEntity::getWhId, TushareRecordConverter.nullToEmpty(entity.getWhId()))
                        .eq(OdsFutureWsrEntity::getGrade, TushareRecordConverter.nullToEmpty(entity.getGrade()))
                        .eq(OdsFutureWsrEntity::getBrand, TushareRecordConverter.nullToEmpty(entity.getBrand()))
                        .eq(OdsFutureWsrEntity::getPlace, TushareRecordConverter.nullToEmpty(entity.getPlace())));
    }

    private OdsFutureWsrEntity toEntity(Map<String, Object> record, String exchange) {
        String symbol = TushareRecordConverter.asString(record.get("symbol"));
        String warehouse = TushareRecordConverter.asString(record.get("warehouse"));
        if (!StringUtils.hasText(symbol) || !StringUtils.hasText(warehouse)) {
            return null;
        }

        OdsFutureWsrEntity entity = new OdsFutureWsrEntity();
        entity.setTradeDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("trade_date"))));
        entity.setSymbol(symbol.toUpperCase());
        entity.setFutName(TushareRecordConverter.asString(record.get("fut_name")));
        entity.setWarehouse(warehouse);
        entity.setWhId(TushareRecordConverter.nullToEmpty(TushareRecordConverter.asString(record.get("wh_id"))));
        entity.setPreVol(TushareRecordConverter.asLong(record.get("pre_vol")));
        entity.setVol(TushareRecordConverter.asLong(record.get("vol")));
        entity.setVolChg(TushareRecordConverter.asLong(record.get("vol_chg")));
        entity.setArea(TushareRecordConverter.asString(record.get("area")));
        entity.setYear(TushareRecordConverter.asString(record.get("year")));
        entity.setGrade(TushareRecordConverter.nullToEmpty(TushareRecordConverter.asString(record.get("grade"))));
        entity.setBrand(TushareRecordConverter.nullToEmpty(TushareRecordConverter.asString(record.get("brand"))));
        entity.setPlace(TushareRecordConverter.nullToEmpty(TushareRecordConverter.asString(record.get("place"))));
        entity.setPremium(TushareRecordConverter.asInt(record.get("pd")));
        entity.setIsConvert(TushareRecordConverter.asString(record.get("is_ct")));
        entity.setUnit(TushareRecordConverter.asString(record.get("unit")));
        entity.setExchange(StringUtils.hasText(TushareRecordConverter.asString(record.get("exchange")))
                ? TushareRecordConverter.asString(record.get("exchange")) : exchange);
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
