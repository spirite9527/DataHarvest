package com.dataharvest.infrastructure.remote.tushare;

import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class TushareRecordConverter {

    public static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");

    private TushareRecordConverter() {
    }

    public static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    public static BigDecimal asDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return new BigDecimal(text);
    }

    public static Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return Long.parseLong(text);
    }

    public static Integer asInt(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        String text = String.valueOf(value).trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return Integer.parseInt(text);
    }

    public static LocalDate parseDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return LocalDate.parse(value, YYYYMMDD);
    }

    public static String extractSymbolFromTsCode(String tsCode) {
        if (!StringUtils.hasText(tsCode)) {
            return "";
        }
        int dot = tsCode.indexOf('.');
        String contract = dot > 0 ? tsCode.substring(0, dot) : tsCode;
        StringBuilder symbol = new StringBuilder();
        for (char c : contract.toCharArray()) {
            if (Character.isLetter(c)) {
                symbol.append(Character.toUpperCase(c));
            } else {
                break;
            }
        }
        return symbol.toString();
    }

    public static String extractSymbolFromContract(String contractOrSymbol) {
        if (!StringUtils.hasText(contractOrSymbol)) {
            return "";
        }
        StringBuilder symbol = new StringBuilder();
        for (char c : contractOrSymbol.toCharArray()) {
            if (Character.isLetter(c)) {
                symbol.append(Character.toUpperCase(c));
            } else {
                break;
            }
        }
        return symbol.toString().toUpperCase();
    }

    public static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
