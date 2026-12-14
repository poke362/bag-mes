package com.bagmes.wage.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单个员工某个工资月的汇总与明细。
 */
public record WageSummaryView(
        Long employeeId,
        String empNo,
        String employeeName,
        String wageMonth,
        int detailCount,
        int totalQualifiedQty,
        BigDecimal totalBaseAmount,
        BigDecimal totalAdjustmentAmount,
        BigDecimal totalPayableAmount,
        List<WageDetailView> details
) {
}
