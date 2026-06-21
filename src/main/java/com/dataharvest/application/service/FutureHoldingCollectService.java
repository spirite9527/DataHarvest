package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutureHoldingEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutureHoldingMapper;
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
public class FutureHoldingCollectService {

    private static final String TASK_CODE = "FUT_HOLDING_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutureHoldingMapper odsFutureHoldingMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int collect(LocalDate tradeDate) {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货成交持仓排名-Tushare", tradeDate);
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                String tradeDateStr = tradeDate.format(YYYYMMDD);
                TushareResponse response = tushareClient.futHoldingByExchange(tradeDateStr, exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutureHoldingEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutureHoldingEntity entity = toEntity(record, exchange);
                    if (entity == null) {
                        continue;
                    }
                    String productSymbol = TushareRecordConverter.extractSymbolFromContract(entity.getSymbol());
                    if (!futuresSymbolFilter.matches(productSymbol)) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货持仓排名采集 exchange={} date={} fetched={} saved={}",
                        exchange, tradeDate, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货持仓排名采集失败 date={}", tradeDate, ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutureHoldingEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutureHoldingMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutureHoldingEntity>()
                        .eq(OdsFutureHoldingEntity::getTradeDate, entity.getTradeDate())
                        .eq(OdsFutureHoldingEntity::getSymbol, entity.getSymbol())
                        .eq(OdsFutureHoldingEntity::getBroker, entity.getBroker())
                        .eq(OdsFutureHoldingEntity::getExchange, entity.getExchange()));
    }

    private OdsFutureHoldingEntity toEntity(Map<String, Object> record, String exchange) {
        String symbol = TushareRecordConverter.asString(record.get("symbol"));
        String broker = TushareRecordConverter.asString(record.get("broker"));
        if (!StringUtils.hasText(symbol) || !StringUtils.hasText(broker)) {
            return null;
        }

        OdsFutureHoldingEntity entity = new OdsFutureHoldingEntity();
        entity.setTradeDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("trade_date"))));
        entity.setSymbol(symbol.toUpperCase());
        entity.setBroker(broker);
        entity.setExchange(StringUtils.hasText(TushareRecordConverter.asString(record.get("exchange")))
                ? TushareRecordConverter.asString(record.get("exchange")) : exchange);
        entity.setVolume(TushareRecordConverter.asLong(record.get("vol")));
        entity.setVolChg(TushareRecordConverter.asLong(record.get("vol_chg")));
        entity.setLongHld(TushareRecordConverter.asLong(record.get("long_hld")));
        entity.setLongChg(TushareRecordConverter.asLong(record.get("long_chg")));
        entity.setShortHld(TushareRecordConverter.asLong(record.get("short_hld")));
        entity.setShortChg(TushareRecordConverter.asLong(record.get("short_chg")));
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
