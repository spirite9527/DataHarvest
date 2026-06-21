package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutMappingEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutMappingMapper;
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
public class FutMappingCollectService {

    private static final String TASK_CODE = "FUT_MAPPING_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutMappingMapper odsFutMappingMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int collect(LocalDate tradeDate) {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货主力映射-Tushare", tradeDate);
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                String tradeDateStr = tradeDate.format(YYYYMMDD);
                TushareResponse response = tushareClient.futMappingByExchange(tradeDateStr, exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutMappingEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutMappingEntity entity = toEntity(record, exchange);
                    if (entity == null || !futuresSymbolFilter.matches(entity.getSymbol())) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货主力映射采集 exchange={} date={} fetched={} saved={}",
                        exchange, tradeDate, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货主力映射采集失败 date={}", tradeDate, ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutMappingEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutMappingMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutMappingEntity>()
                        .eq(OdsFutMappingEntity::getTsCode, entity.getTsCode())
                        .eq(OdsFutMappingEntity::getTradeDate, entity.getTradeDate()));
    }

    private OdsFutMappingEntity toEntity(Map<String, Object> record, String exchange) {
        String tsCode = TushareRecordConverter.asString(record.get("ts_code"));
        String mappingTsCode = TushareRecordConverter.asString(record.get("mapping_ts_code"));
        if (!StringUtils.hasText(tsCode) || !StringUtils.hasText(mappingTsCode)) {
            return null;
        }

        OdsFutMappingEntity entity = new OdsFutMappingEntity();
        entity.setTsCode(tsCode);
        entity.setTradeDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("trade_date"))));
        entity.setMappingTsCode(mappingTsCode);
        entity.setSymbol(TushareRecordConverter.extractSymbolFromTsCode(tsCode));
        entity.setExchange(exchange);
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
