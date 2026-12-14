package com.bagmes.schedule.entity;

public record ProductionLine(
        Long id,
        String lineCode,
        String lineName,
        String capabilityCode,
        Integer capacityPerHour
) {
}
