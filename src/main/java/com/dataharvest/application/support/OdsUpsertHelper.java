package com.dataharvest.application.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class OdsUpsertHelper {

    private final ObjectMapper objectMapper;

    public <T> int upsertBatch(
            BaseMapper<T> mapper,
            List<T> entities,
            Function<T, LambdaQueryWrapper<T>> uniqueKeyQuery) {
        if (entities.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (T entity : entities) {
            T existing = mapper.selectOne(uniqueKeyQuery.apply(entity).last("LIMIT 1"));
            if (existing == null) {
                mapper.insert(entity);
            } else {
                setId(entity, existing);
                mapper.updateById(entity);
            }
            count++;
        }
        return count;
    }

    public String toRawPayload(Map<String, Object> record) {
        try {
            return objectMapper.writeValueAsString(record);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private <T> void setId(T entity, T existing) {
        try {
            var idField = entity.getClass().getDeclaredField("id");
            idField.setAccessible(true);
            var existingIdField = existing.getClass().getDeclaredField("id");
            existingIdField.setAccessible(true);
            idField.set(entity, existingIdField.get(existing));
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("upsert 设置 id 失败", ex);
        }
    }
}
