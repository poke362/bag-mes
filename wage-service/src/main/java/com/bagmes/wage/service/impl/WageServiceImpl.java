package com.bagmes.wage.service.impl;

import com.bagmes.wage.common.BusinessException;
import com.bagmes.wage.dao.EmployeeDao;
import com.bagmes.wage.dao.WageDao;
import com.bagmes.wage.dao.WorkReportDao;
import com.bagmes.wage.dto.EmployeeWageRow;
import com.bagmes.wage.dto.WageCalculationResult;
import com.bagmes.wage.dto.WageDetailView;
import com.bagmes.wage.dto.WageMonthSummaryView;
import com.bagmes.wage.dto.WageSummaryView;
import com.bagmes.wage.entity.Employee;
import com.bagmes.wage.entity.WageDetail;
import com.bagmes.wage.entity.WorkReport;
import com.bagmes.wage.service.WageCalculator;
import com.bagmes.wage.service.WageNoGenerator;
import com.bagmes.wage.service.WageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
public class WageServiceImpl implements WageService {

    private static final Logger log = LoggerFactory.getLogger(WageServiceImpl.class);

    private final EmployeeDao employeeDao;
    private final WorkReportDao workReportDao;
    private final WageDao wageDao;
    private final WageCalculator wageCalculator;
    private final WageNoGenerator wageNoGenerator;

    public WageServiceImpl(EmployeeDao employeeDao,
                           WorkReportDao workReportDao,
                           WageDao wageDao,
                           WageCalculator wageCalculator,
                           WageNoGenerator wageNoGenerator) {
        this.employeeDao = employeeDao;
        this.workReportDao = workReportDao;
        this.wageDao = wageDao;
        this.wageCalculator = wageCalculator;
        this.wageNoGenerator = wageNoGenerator;
    }

    /**
     * 工资核算事务边界：锁定员工 → 查待结算报工 → 逐条计算 → 批量写工资明细。
     * 任一步失败都会回滚，不会出现“部分报工已结算”的半成品数据。
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED,
            rollbackFor = Exception.class,
            timeout = 30)
    public WageCalculationResult calculate(long employeeId, String wageMonth) {
        String month = normalizeMonth(wageMonth);

        // 行锁把同一员工的并发核算串行化；不同员工互不阻塞。
        Employee employee = employeeDao.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new BusinessException(40401, HttpStatus.NOT_FOUND, "员工不存在：" + employeeId));
        if (employee.status() == null || employee.status() != 1) {
            throw new BusinessException(40901, HttpStatus.CONFLICT, "员工已离职或停用，不能核算工资");
        }

        // 幂等：同一员工同一月份只生成一批工资明细，重复点击直接返回已有结果。
        if (wageDao.existsByEmployeeAndMonth(employeeId, month)) {
            log.info("工资已核算，返回已有结果 employeeId={}, month={}", employeeId, month);
            return new WageCalculationResult(buildSummary(employee, month), false);
        }

        List<WorkReport> reports = workReportDao.findSettleable(employeeId, month);
        if (reports.isEmpty()) {
            throw new BusinessException(40902, HttpStatus.CONFLICT,
                    "员工 " + employee.empName() + " 在 " + month + " 没有待结算的已审核报工");
        }

        List<WageDetail> details = reports.stream()
                .map(report -> wageCalculator.calculate(employee, report, wageNoGenerator.next(month)))
                .toList();

        int inserted = wageDao.batchInsert(details);
        if (inserted != details.size()) {
            // 触发运行时异常，交给 @Transactional 回滚整批插入。
            throw new IllegalStateException("工资明细写入数量不一致，期望 " + details.size() + "，实际 " + inserted);
        }

        log.info("工资核算成功 employeeId={}, month={}, details={}", employeeId, month, inserted);
        return new WageCalculationResult(buildSummary(employee, month), true);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public WageSummaryView query(long employeeId, String wageMonth) {
        String month = normalizeMonth(wageMonth);
        Employee employee = employeeDao.findById(employeeId)
                .orElseThrow(() -> new BusinessException(40401, HttpStatus.NOT_FOUND, "员工不存在：" + employeeId));
        return buildSummary(employee, month);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public WageMonthSummaryView queryMonth(String wageMonth) {
        String month = normalizeMonth(wageMonth);
        List<EmployeeWageRow> rows = wageDao.summarizeMonth(month);
        BigDecimal total = rows.stream()
                .map(EmployeeWageRow::totalPayableAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        return new WageMonthSummaryView(month, rows.size(), total, rows);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public WageDetailView detail(long id) {
        return wageDao.findDetailById(id)
                .orElseThrow(() -> new BusinessException(40402, HttpStatus.NOT_FOUND, "工资明细不存在：" + id));
    }

    private WageSummaryView buildSummary(Employee employee, String month) {
        List<WageDetailView> details = wageDao.findDetails(employee.id(), month);
        BigDecimal totalBase = details.stream()
                .map(WageDetailView::baseAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        BigDecimal totalAdjustment = details.stream()
                .map(WageDetailView::adjustmentAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        BigDecimal totalPayable = details.stream()
                .map(WageDetailView::payableAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
        int totalQualifiedQty = details.stream()
                .mapToInt(WageDetailView::qualifiedQty)
                .sum();

        return new WageSummaryView(
                employee.id(),
                employee.empNo(),
                employee.empName(),
                month,
                details.size(),
                totalQualifiedQty,
                totalBase,
                totalAdjustment,
                totalPayable,
                details
        );
    }

    private String normalizeMonth(String wageMonth) {
        try {
            return YearMonth.parse(wageMonth).toString();
        } catch (DateTimeParseException | NullPointerException ex) {
            throw new BusinessException(40003, HttpStatus.BAD_REQUEST, "wageMonth 必须为合法的 YYYY-MM");
        }
    }
}
