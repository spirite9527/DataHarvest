package com.dataharvest.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@ConfigurationProperties(prefix = "dataharvest.collect.futures")
@Getter
@Setter
public class FuturesCollectProperties {

    private boolean enabled = true;
    private String cron = "0 5 16 * * MON-FRI";
    private List<String> exchanges = List.of("CZCE", "DCE", "SHFE");
    private List<String> watchSymbols = List.of();
}
