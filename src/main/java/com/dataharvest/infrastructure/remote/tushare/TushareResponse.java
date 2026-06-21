package com.dataharvest.infrastructure.remote.tushare;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class TushareResponse {

    private int code;
    private String msg;
    private TushareData data;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TushareData {
        private List<String> fields;
        private List<List<Object>> items;
    }
}
