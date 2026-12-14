package com.bagmes.wage.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 某工资月全员工资汇总，用于班组长/工资员查看。
 */
public record WageMonthSummaryView(
        String wageMonth,
        int employeeCount,
        BigDecimal totalPayableAmount,
        List<EmployeeWageRow> rows
) {
}
