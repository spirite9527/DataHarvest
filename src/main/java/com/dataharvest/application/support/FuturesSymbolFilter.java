package com.dataharvest.application.support;

import com.dataharvest.infrastructure.config.FuturesCollectProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class FuturesSymbolFilter {

    private final FuturesCollectProperties futuresCollectProperties;

    public Set<String> watchSymbols() {
        return futuresCollectProperties.getWatchSymbols().stream()
                .map(String::toUpperCase)
                .collect(Collectors.toSet());
    }

    public boolean matches(String symbol) {
        Set<String> watchSymbols = watchSymbols();
        if (CollectionUtils.isEmpty(watchSymbols)) {
            return true;
        }
        if (!StringUtils.hasText(symbol)) {
            return false;
        }
        return watchSymbols.contains(symbol.toUpperCase());
    }
}
