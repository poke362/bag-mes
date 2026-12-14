package com.bagmes.wage.service;

import com.bagmes.wage.entity.Employee;
import com.bagmes.wage.entity.WageDetail;
import com.bagmes.wage.entity.WorkReport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class WageCalculatorTest {

    private final WageCalculator calculator = new WageCalculator();

    @Test
    void shouldApplyQualityAndSkillCoefficientWithHalfUpRounding() {
        Employee employee = new Employee(1L, "E2023001", "张伟", 2L, "P4",
                new BigDecimal("1.0800"), 1);
        WorkReport report = new WorkReport(2L, "WR20261105001", 1L, 3L, 1L, 3L,
                LocalDate.of(2026, 11, 5), "2026-11", 80, 4,
                new BigDecimal("8.5000"), new BigDecimal("0.9800"),
                new BigDecimal("9.00"), new BigDecimal("666.40"), "APPROVED");

        WageDetail detail = calculator.calculate(employee, report, "WG2026110001");

        assertThat(detail.baseAmount()).isEqualByComparingTo("666.40");
        assertThat(detail.payableAmount()).isEqualByComparingTo("719.71");
        assertThat(detail.skillCoefficient()).isEqualByComparingTo("1.0800");
        assertThat(detail.adjustmentAmount()).isEqualByComparingTo("0.00");
    }

    @Test
    void shouldKeepZeroDefectReportAtFullQualityPrice() {
        Employee employee = new Employee(3L, "E2024003", "王强", 1L, "P2",
                new BigDecimal("1.0000"), 1);
        WorkReport report = new WorkReport(7L, "WR20261107001", 1L, 1L, 3L, 1L,
                LocalDate.of(2026, 11, 7), "2026-11", 200, 0,
                new BigDecimal("3.5000"), new BigDecimal("1.0000"),
                new BigDecimal("8.00"), new BigDecimal("700.00"), "APPROVED");

        WageDetail detail = calculator.calculate(employee, report, "WG2026110002");

        assertThat(detail.baseAmount()).isEqualByComparingTo("700.00");
        assertThat(detail.payableAmount()).isEqualByComparingTo("700.00");
    }
}
