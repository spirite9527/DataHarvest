package com.dataharvest.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ods_future_daily")
public class OdsFutureDailyEntity {

    private Long id;
    private String tsCode;
    private String symbol;
    private String exchange;
    private LocalDate tradeDate;
    private BigDecimal preClose;
    private BigDecimal preSettle;
    private BigDecimal openPrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private BigDecimal closePrice;
    private BigDecimal settlePrice;
    private BigDecimal change1;
    private BigDecimal change2;
    private Long volume;
    private BigDecimal amount;
    private Long openInterest;
    private Long oiChg;
    private String source;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer deleted;
}
