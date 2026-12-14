package com.bagmes.wage.dto;

import java.math.BigDecimal;

/**
 * 月度工资汇总中的一行员工数据。
 */
public record EmployeeWageRow(
        Long employeeId,
        String empNo,
        String employeeName,
        int detailCount,
        BigDecimal totalPayableAmount
) {
}
