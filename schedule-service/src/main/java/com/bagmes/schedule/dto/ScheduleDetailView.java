package com.bagmes.schedule.dto;

import java.time.LocalDateTime;

public record ScheduleDetailView(
        Long id,
        Long workOrderId,
        String orderNo,
        String productName,
        String processName,
        String lineCode,
        LocalDateTime startTime,
        LocalDateTime endTime,
        Integer sequenceNo,
        Boolean conflict,
        String conflictReason
) {
}
