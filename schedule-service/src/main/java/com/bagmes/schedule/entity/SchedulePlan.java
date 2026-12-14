package com.bagmes.schedule.entity;

import java.time.LocalDateTime;

/**
 * 算法输出的单条工序安排，尚未持久化。
 */
public record SchedulePlan(
        Long workOrderId,
        Long workOrderProcessId,
        Long lineId,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer sequenceNo,
        Boolean conflict,
        String conflictReason
) {
}
