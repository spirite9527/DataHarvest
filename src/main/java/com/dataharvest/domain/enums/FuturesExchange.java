package com.dataharvest.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum FuturesExchange {

    CZCE("CZCE", "郑州商品交易所"),
    DCE("DCE", "大连商品交易所"),
    SHFE("SHFE", "上海期货交易所");

    private final String code;
    private final String label;

    public static FuturesExchange fromCode(String code) {
        for (FuturesExchange exchange : values()) {
            if (exchange.code.equalsIgnoreCase(code)) {
                return exchange;
            }
        }
        throw new IllegalArgumentException("未知交易所: " + code);
    }
}
