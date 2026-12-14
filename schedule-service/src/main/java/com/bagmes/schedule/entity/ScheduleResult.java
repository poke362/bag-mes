package com.bagmes.schedule.entity;

import java.math.BigDecimal;

public record ScheduleResult(
        Long id,
        Long taskId,
        String resultNo,
        Integer totalOrders,
        Integer scheduledOrders,
        Integer conflictCount,
        Integer makespanMinutes,
        BigDecimal avgUtilization,
        String status
) {
}
