package com.bagmes.wage.entity;

import java.math.BigDecimal;

/**
 * 计件工资明细实体，金额字段全部使用 BigDecimal。
 */
public record WageDetail(
        Long id,
        String wageNo,
        Long employeeId,
        Long workReportId,
        Long workOrderId,
        Long processId,
        String wageMonth,
        Integer qualifiedQty,
        BigDecimal unitPrice,
        BigDecimal qualityCoefficient,
        BigDecimal skillCoefficient,
        BigDecimal baseAmount,
        BigDecimal adjustmentAmount,
        BigDecimal payableAmount,
        String status
) {
}
