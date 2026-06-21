package com.dataharvest.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("ods_fut_mapping")
public class OdsFutMappingEntity {

    private Long id;
    private String tsCode;
    private LocalDate tradeDate;
    private String mappingTsCode;
    private String symbol;
    private String exchange;
    private String source;
    private String rawPayload;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer version;
    private Integer deleted;
}
