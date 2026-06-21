package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.application.support.FuturesSymbolFilter;
import com.dataharvest.application.support.OdsUpsertHelper;
import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import com.dataharvest.infrastructure.persistence.entity.OdsFutBasicEntity;
import com.dataharvest.infrastructure.persistence.mapper.OdsFutBasicMapper;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class FutBasicSyncService {

    private static final String TASK_CODE = "FUT_BASIC_TUSHARE";

    private final TushareClient tushareClient;
    private final OdsFutBasicMapper odsFutBasicMapper;
    private final CollectTaskLogService collectTaskLogService;
    private final FuturesCollectProperties futuresCollectProperties;
    private final FuturesSymbolFilter futuresSymbolFilter;
    private final OdsUpsertHelper odsUpsertHelper;

    @Transactional
    public int sync() {
        var taskLog = collectTaskLogService.start(TASK_CODE, "期货合约基础信息-Tushare", LocalDate.now());
        int total = 0;
        int success = 0;
        try {
            for (String exchange : futuresCollectProperties.getExchanges()) {
                TushareResponse response = tushareClient.futBasicByExchange(exchange);
                List<Map<String, Object>> records = tushareClient.toRecords(response);

                List<OdsFutBasicEntity> entities = new ArrayList<>();
                for (Map<String, Object> record : records) {
                    OdsFutBasicEntity entity = toEntity(record);
                    if (entity == null || !futuresSymbolFilter.matches(entity.getSymbol())) {
                        continue;
                    }
                    entities.add(entity);
                }

                total += entities.size();
                success += upsertBatch(entities);
                log.info("期货合约同步 exchange={} fetched={} saved={}", exchange, records.size(), entities.size());
            }
            collectTaskLogService.finishSuccess(taskLog.getId(), total, success);
            return success;
        } catch (Exception ex) {
            log.error("期货合约同步失败", ex);
            collectTaskLogService.finishFailed(taskLog.getId(), ex.getMessage());
            throw ex;
        }
    }

    private int upsertBatch(List<OdsFutBasicEntity> entities) {
        return odsUpsertHelper.upsertBatch(
                odsFutBasicMapper,
                entities,
                entity -> new LambdaQueryWrapper<OdsFutBasicEntity>()
                        .eq(OdsFutBasicEntity::getTsCode, entity.getTsCode()));
    }

    private OdsFutBasicEntity toEntity(Map<String, Object> record) {
        String tsCode = TushareRecordConverter.asString(record.get("ts_code"));
        if (!StringUtils.hasText(tsCode)) {
            return null;
        }

        OdsFutBasicEntity entity = new OdsFutBasicEntity();
        entity.setTsCode(tsCode);
        String symbol = TushareRecordConverter.asString(record.get("symbol"));
        entity.setSymbol(StringUtils.hasText(symbol)
                ? symbol.toUpperCase()
                : TushareRecordConverter.extractSymbolFromTsCode(tsCode));
        entity.setExchange(TushareRecordConverter.asString(record.get("exchange")));
        entity.setName(TushareRecordConverter.asString(record.get("name")));
        entity.setFutCode(TushareRecordConverter.asString(record.get("fut_code")));
        entity.setMultiplier(TushareRecordConverter.asDecimal(record.get("multiplier")));
        entity.setTradeUnit(TushareRecordConverter.asString(record.get("trade_unit")));
        entity.setPerUnit(TushareRecordConverter.asDecimal(record.get("per_unit")));
        entity.setQuoteUnit(TushareRecordConverter.asString(record.get("quote_unit")));
        entity.setQuoteUnitDesc(TushareRecordConverter.asString(record.get("quote_unit_desc")));
        entity.setDModeDesc(TushareRecordConverter.asString(record.get("d_mode_desc")));
        entity.setListDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("list_date"))));
        entity.setDelistDate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("delist_date"))));
        entity.setDMonth(TushareRecordConverter.asString(record.get("d_month")));
        entity.setLastDdate(TushareRecordConverter.parseDate(TushareRecordConverter.asString(record.get("last_ddate"))));
        entity.setFutType(1);
        entity.setSource("tushare");
        entity.setRawPayload(odsUpsertHelper.toRawPayload(record));
        return entity;
    }
}
