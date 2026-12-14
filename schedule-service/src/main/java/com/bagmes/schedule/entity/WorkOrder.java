package com.bagmes.schedule.entity;

import java.time.LocalDateTime;

public record WorkOrder(
        Long id,
        String orderNo,
        String productName,
        Integer quantity,
        Integer priority,
        LocalDateTime dueDate,
        String status
) {
}
