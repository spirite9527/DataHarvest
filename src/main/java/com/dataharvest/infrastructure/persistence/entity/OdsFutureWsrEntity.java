package com.dataharvest.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ods_future_wsr")
public class OdsFutureWsrEntity {

    private Long id;
    private LocalDate tradeDate;
    private String symbol;
    private String futName;
    private String warehouse;
    private String whId;
    private Long preVol;
    private Long vol;
    private Long volChg;
    private String area;
    private String year;
    private String grade;
    private String brand;
    private String place;
    private Integer premium;
    private String isConvert;
    private String unit;
    private String exchange;
    private String source;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer deleted;
}
