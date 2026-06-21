package com.dataharvest.application.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dataharvest.domain.enums.CollectTaskStatus;
import com.dataharvest.infrastructure.persistence.entity.CollectTaskLogEntity;
import com.dataharvest.infrastructure.persistence.mapper.CollectTaskLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CollectTaskLogService {

    private final CollectTaskLogMapper collectTaskLogMapper;

    @Transactional
    public CollectTaskLogEntity start(String taskCode, String taskName, LocalDate bizDate) {
        CollectTaskLogEntity running = collectTaskLogMapper.selectOne(new LambdaQueryWrapper<CollectTaskLogEntity>()
                .eq(CollectTaskLogEntity::getTaskCode, taskCode)
                .eq(CollectTaskLogEntity::getBizDate, bizDate)
                .eq(CollectTaskLogEntity::getStatus, CollectTaskStatus.RUNNING.getCode())
                .last("LIMIT 1"));
        if (running != null) {
            throw new IllegalStateException("任务正在运行中: " + taskCode);
        }

        CollectTaskLogEntity log = new CollectTaskLogEntity();
        log.setTaskCode(taskCode);
        log.setTaskName(taskName);
        log.setBizDate(bizDate);
        log.setStatus(CollectTaskStatus.RUNNING.getCode());
        log.setTotalCount(0);
        log.setSuccessCount(0);
        log.setFailCount(0);
        log.setStartedAt(LocalDateTime.now());
        collectTaskLogMapper.insert(log);
        return log;
    }

    @Transactional
    public void finishSuccess(Long logId, int totalCount, int successCount) {
        CollectTaskLogEntity log = collectTaskLogMapper.selectById(logId);
        if (log == null) {
            return;
        }
        log.setStatus(CollectTaskStatus.SUCCESS.getCode());
        log.setTotalCount(totalCount);
        log.setSuccessCount(successCount);
        log.setFailCount(Math.max(totalCount - successCount, 0));
        log.setFinishedAt(LocalDateTime.now());
        collectTaskLogMapper.updateById(log);
    }

    @Transactional
    public void finishFailed(Long logId, String errorMessage) {
        CollectTaskLogEntity log = collectTaskLogMapper.selectById(logId);
        if (log == null) {
            return;
        }
        log.setStatus(CollectTaskStatus.FAILED.getCode());
        log.setErrorMessage(truncate(errorMessage, 2000));
        log.setFinishedAt(LocalDateTime.now());
        collectTaskLogMapper.updateById(log);
    }

    private String truncate(String message, int maxLen) {
        if (message == null || message.length() <= maxLen) {
            return message;
        }
        return message.substring(0, maxLen);
    }
}
