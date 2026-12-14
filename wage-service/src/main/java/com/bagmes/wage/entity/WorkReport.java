package com.bagmes.wage.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 已审核报工记录，是计件工资核算的唯一数据源。
 */
public record WorkReport(
        Long id,
        String reportNo,
        Long workOrderId,
        Long workOrderProcessId,
        Long employeeId,
        Long processId,
        LocalDate reportDate,
        String reportMonth,
        Integer qualifiedQty,
        Integer defectQty,
        BigDecimal unitPriceSnapshot,
        BigDecimal qualityCoefficient,
        BigDecimal workHours,
        BigDecimal wageAmount,
        String status
) {
}
