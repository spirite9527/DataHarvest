package com.dataharvest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DataHarvestApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataHarvestApplication.class, args);
    }
}
