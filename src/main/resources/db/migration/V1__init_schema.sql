-- DataHarvest initial schema: ODS futures + collect task log + reserved domain tables

CREATE TABLE IF NOT EXISTS ods_future_daily (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    ts_code         VARCHAR(32)     NOT NULL COMMENT 'Tushare合约代码',
    symbol          VARCHAR(16)     NOT NULL COMMENT '品种代码',
    exchange        VARCHAR(8)      NOT NULL COMMENT '交易所 CZCE/DCE/SHFE',
    trade_date      DATE            NOT NULL COMMENT '交易日期',
    pre_close       DECIMAL(19,4)   NULL COMMENT '昨收盘价',
    pre_settle      DECIMAL(19,4)   NULL COMMENT '昨结算价',
    open_price      DECIMAL(19,4)   NULL COMMENT '开盘价',
    high_price      DECIMAL(19,4)   NULL COMMENT '最高价',
    low_price       DECIMAL(19,4)   NULL COMMENT '最低价',
    close_price     DECIMAL(19,4)   NULL COMMENT '收盘价',
    settle_price    DECIMAL(19,4)   NULL COMMENT '结算价',
    change1         DECIMAL(19,4)   NULL COMMENT '涨跌1',
    change2         DECIMAL(19,4)   NULL COMMENT '涨跌2',
    volume          BIGINT          NULL COMMENT '成交量(手)',
    amount          DECIMAL(19,4)   NULL COMMENT '成交额(万元)',
    open_interest   BIGINT          NULL COMMENT '持仓量(手)',
    oi_chg          BIGINT          NULL COMMENT '持仓量变化',
    source          VARCHAR(32)     NOT NULL DEFAULT 'tushare' COMMENT '数据来源',
    raw_payload     JSON            NULL COMMENT '原始响应快照',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_ods_future_daily (ts_code, trade_date),
    KEY idx_trade_date (trade_date),
    KEY idx_symbol_date (symbol, trade_date),
    KEY idx_exchange_date (exchange, trade_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ODS-期货日线原始行情';

CREATE TABLE IF NOT EXISTS collect_task_log (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    task_code       VARCHAR(64)     NOT NULL COMMENT '任务编码',
    task_name       VARCHAR(128)    NOT NULL COMMENT '任务名称',
    biz_date        DATE            NULL COMMENT '业务日期',
    status          TINYINT         NOT NULL COMMENT '0-运行中 1-成功 2-失败',
    total_count     INT             NOT NULL DEFAULT 0 COMMENT '采集条数',
    success_count   INT             NOT NULL DEFAULT 0 COMMENT '成功条数',
    fail_count      INT             NOT NULL DEFAULT 0 COMMENT '失败条数',
    error_message   VARCHAR(2000)   NULL COMMENT '错误信息',
    started_at      DATETIME        NOT NULL COMMENT '开始时间',
    finished_at     DATETIME        NULL COMMENT '结束时间',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    KEY idx_task_code_biz_date (task_code, biz_date),
    KEY idx_started_at (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='采集任务执行日志';

-- 玻璃产业链（卓创/隆众，后续接入）
CREATE TABLE IF NOT EXISTS ods_glass_inventory (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    stat_date       DATE            NOT NULL COMMENT '统计日期',
    region          VARCHAR(64)     NOT NULL COMMENT '地区',
    inventory       DECIMAL(19,4)   NULL COMMENT '库存(万重箱/吨)',
    mom_change      DECIMAL(19,4)   NULL COMMENT '环比变化',
    yoy_change      DECIMAL(19,4)   NULL COMMENT '同比变化',
    source          VARCHAR(32)     NOT NULL COMMENT '数据来源 sci/london',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_glass_inv (stat_date, region, source),
    KEY idx_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ODS-玻璃库存';

-- 宏观指标（国家统计局）
CREATE TABLE IF NOT EXISTS ods_macro_indicator (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    indicator_code  VARCHAR(64)     NOT NULL COMMENT '指标编码',
    indicator_name  VARCHAR(128)    NOT NULL COMMENT '指标名称',
    stat_date       DATE            NOT NULL COMMENT '统计日期',
    value           DECIMAL(19,4)   NULL COMMENT '指标值',
    unit            VARCHAR(32)     NULL COMMENT '单位',
    source          VARCHAR(32)     NOT NULL DEFAULT 'stats_gov' COMMENT '数据来源',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_macro (indicator_code, stat_date),
    KEY idx_indicator_date (indicator_code, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ODS-宏观指标';

-- 天气数据（Open-Meteo / 中国天气网）
CREATE TABLE IF NOT EXISTS ods_weather_daily (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    stat_date       DATE            NOT NULL COMMENT '日期',
    region_code     VARCHAR(32)     NOT NULL COMMENT '地区编码',
    region_name     VARCHAR(64)     NOT NULL COMMENT '地区名称',
    temp_max        DECIMAL(6,2)    NULL COMMENT '最高温度',
    temp_min        DECIMAL(6,2)    NULL COMMENT '最低温度',
    precipitation   DECIMAL(10,2)   NULL COMMENT '降水量(mm)',
    humidity        DECIMAL(6,2)    NULL COMMENT '湿度(%)',
    wind_speed      DECIMAL(6,2)    NULL COMMENT '风速(m/s)',
    source          VARCHAR(32)     NOT NULL COMMENT '数据来源',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_weather (stat_date, region_code, source),
    KEY idx_region_date (region_code, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ODS-每日天气';

-- 新闻（后续 Embedding -> Qdrant）
CREATE TABLE IF NOT EXISTS ods_news (
    id              BIGINT          NOT NULL COMMENT '主键ID',
    news_id         VARCHAR(128)    NOT NULL COMMENT '来源侧新闻ID',
    title           VARCHAR(512)    NOT NULL COMMENT '标题',
    content         MEDIUMTEXT      NULL COMMENT '正文',
    publish_time    DATETIME        NOT NULL COMMENT '发布时间',
    source          VARCHAR(32)     NOT NULL COMMENT '来源 cls/sina/wallstreet',
    url             VARCHAR(1024)   NULL COMMENT '原文链接',
    embedded        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否已向量化 0-否 1-是',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version         INT             NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_news (news_id, source),
    KEY idx_publish_time (publish_time),
    KEY idx_embedded (embedded)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='ODS-新闻';
