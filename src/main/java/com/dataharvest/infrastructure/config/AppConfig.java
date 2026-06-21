package com.dataharvest.infrastructure.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties({TushareProperties.class, FuturesCollectProperties.class})
public class AppConfig {

    @Bean
    public WebClient tushareWebClient(TushareProperties properties) {
        ConnectionProvider provider = ConnectionProvider.builder("tushare")
                .maxConnections(20)
                .pendingAcquireMaxCount(100)
                .maxIdleTime(Duration.ofSeconds(30))
                .build();

        HttpClient httpClient = HttpClient.create(provider)
                .responseTimeout(properties.getReadTimeout());

        return WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader("Content-Type", "application/json")
                .defaultHeader("User-Agent", "DataHarvest/0.1")
                .build();
    }
}
