package com.bagmes.wage.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 工资明细查询视图，已聚合员工、工单、工序、报工单号，前端无需二次关联。
 */
public record WageDetailView(
        Long id,
        String wageNo,
        Long employeeId,
        String employeeName,
        String workOrderNo,
        String productName,
        String processName,
        String reportNo,
        String wageMonth,
        Integer qualifiedQty,
        BigDecimal unitPrice,
        BigDecimal qualityCoefficient,
        BigDecimal skillCoefficient,
        BigDecimal baseAmount,
        BigDecimal adjustmentAmount,
        BigDecimal payableAmount,
        String status,
        LocalDate reportDate
) {
}
