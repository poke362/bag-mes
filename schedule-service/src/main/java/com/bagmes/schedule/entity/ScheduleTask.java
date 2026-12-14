package com.bagmes.schedule.entity;

import java.time.LocalDateTime;

public record ScheduleTask(
        Long id,
        String taskNo,
        String taskName,
        String strategyType,
        String orderScopeJson,
        String paramJson,
        String status,
        LocalDateTime submittedAt
) {
}
