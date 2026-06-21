package com.dataharvest.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ods_fut_basic")
public class OdsFutBasicEntity {

    private Long id;
    private String tsCode;
    private String symbol;
    private String exchange;
    private String name;
    private String futCode;
    private BigDecimal multiplier;
    private String tradeUnit;
    private BigDecimal perUnit;
    private String quoteUnit;
    private String quoteUnitDesc;
    private String dModeDesc;
    private LocalDate listDate;
    private LocalDate delistDate;
    private String dMonth;
    private LocalDate lastDdate;
    private Integer futType;
    private String source;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer deleted;
}
