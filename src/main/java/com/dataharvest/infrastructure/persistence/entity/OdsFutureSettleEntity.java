package com.dataharvest.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ods_future_settle")
public class OdsFutureSettleEntity {

    private Long id;
    private String tsCode;
    private String symbol;
    private LocalDate tradeDate;
    private BigDecimal settle;
    private BigDecimal tradingFeeRate;
    private BigDecimal tradingFee;
    private BigDecimal deliveryFee;
    private BigDecimal bRate;
    private BigDecimal sRate;
    private BigDecimal longMarginRate;
    private BigDecimal shortMarginRate;
    private String exchange;
    private String source;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer deleted;
}
