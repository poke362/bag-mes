package com.bagmes.wage.entity;

import java.math.BigDecimal;

/**
 * 员工实体（只读主数据）。
 */
public record Employee(
        Long id,
        String empNo,
        String empName,
        Long teamId,
        String skillLevel,
        BigDecimal skillCoefficient,
        Integer status
) {
}
