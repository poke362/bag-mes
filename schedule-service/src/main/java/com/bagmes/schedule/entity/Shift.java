package com.bagmes.schedule.entity;

import java.time.LocalDateTime;

public record Shift(
        Long id,
        Long lineId,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
}
