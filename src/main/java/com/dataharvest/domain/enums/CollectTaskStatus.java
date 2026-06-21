package com.dataharvest.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CollectTaskStatus {

    RUNNING(0),
    SUCCESS(1),
    FAILED(2);

    private final int code;
}
