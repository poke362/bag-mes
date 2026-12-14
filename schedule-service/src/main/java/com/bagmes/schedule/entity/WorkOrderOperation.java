package com.bagmes.schedule.entity;

import java.math.BigDecimal;

public record WorkOrderOperation(
        Long wopId,
        Long workOrderId,
        Integer seqNo,
        String processCode,
        String processName,
        String capabilityCode,
        BigDecimal standardMinutes,
        Integer planQty
) {
}
