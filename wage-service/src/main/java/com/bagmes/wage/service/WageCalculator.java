package com.bagmes.wage.service;

import com.bagmes.wage.entity.Employee;
import com.bagmes.wage.entity.WageDetail;
import com.bagmes.wage.entity.WorkReport;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 纯计算组件：不访问数据库，便于单元测试和复用。
 *
 * 公式：
 *   计件基数 = 合格数量 × 工序单价快照 × 质量系数
 *   应付金额 = 计件基数 × 员工技能系数 + 调整金额
 * 每个报工明细先四舍五入到分，再按明细求和，保证工资条可逐行核对。
 */
@Component
public class WageCalculator {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    public WageDetail calculate(Employee employee, WorkReport report, String wageNo) {
        BigDecimal baseAmount = report.unitPriceSnapshot()
                .multiply(BigDecimal.valueOf(report.qualifiedQty()))
                .multiply(report.qualityCoefficient())
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal payableAmount = baseAmount
                .multiply(employee.skillCoefficient())
                .add(ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        return new WageDetail(
                null,
                wageNo,
                employee.id(),
                report.id(),
                report.workOrderId(),
                report.processId(),
                report.reportMonth(),
                report.qualifiedQty(),
                report.unitPriceSnapshot(),
                report.qualityCoefficient(),
                employee.skillCoefficient(),
                baseAmount,
                ZERO,
                payableAmount,
                "CALCULATED"
        );
    }
}
