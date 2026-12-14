package com.bagmes.wage.dao.impl;

import com.bagmes.wage.dao.WageDao;
import com.bagmes.wage.dto.EmployeeWageRow;
import com.bagmes.wage.dto.WageDetailView;
import com.bagmes.wage.entity.WageDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcWageDao implements WageDao {

    private static final RowMapper<WageDetailView> DETAIL_VIEW_MAPPER = (rs, rowNum) -> new WageDetailView(
            rs.getLong("id"),
            rs.getString("wage_no"),
            rs.getLong("employee_id"),
            rs.getString("employee_name"),
            rs.getString("order_no"),
            rs.getString("product_name"),
            rs.getString("process_name"),
            rs.getString("report_no"),
            rs.getString("wage_month"),
            rs.getInt("qualified_qty"),
            rs.getBigDecimal("unit_price"),
            rs.getBigDecimal("quality_coefficient"),
            rs.getBigDecimal("skill_coefficient"),
            rs.getBigDecimal("base_amount"),
            rs.getBigDecimal("adjustment_amount"),
            rs.getBigDecimal("payable_amount"),
            rs.getString("status"),
            rs.getDate("report_date").toLocalDate()
    );

    private static final String DETAIL_SELECT = """
            SELECT w.id, w.wage_no, w.employee_id, e.emp_name AS employee_name,
                   wo.order_no, wo.product_name, p.process_name, r.report_no,
                   w.wage_month, w.qualified_qty, w.unit_price, w.quality_coefficient,
                   w.skill_coefficient, w.base_amount, w.adjustment_amount,
                   w.payable_amount, w.status, r.report_date
            FROM mes_wage_detail w
            JOIN mes_employee e ON e.id = w.employee_id
            JOIN mes_work_order wo ON wo.id = w.work_order_id
            JOIN mes_process p ON p.id = w.process_id
            JOIN mes_work_report r ON r.id = w.work_report_id
            """;

    private static final String INSERT_SQL = """
            INSERT INTO mes_wage_detail
                (wage_no, employee_id, work_report_id, work_order_id, process_id,
                 wage_month, qualified_qty, unit_price, quality_coefficient,
                 skill_coefficient, base_amount, adjustment_amount, payable_amount, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcWageDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public boolean existsByEmployeeAndMonth(long employeeId, String wageMonth) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM mes_wage_detail
                WHERE employee_id = ? AND wage_month = ? AND status <> 'VOID'
                """, Integer.class, employeeId, wageMonth);
        return count != null && count > 0;
    }

    @Override
    public int batchInsert(List<WageDetail> details) {
        int[][] affected = jdbcTemplate.batchUpdate(INSERT_SQL, details, 200, (ps, detail) -> {
            ps.setString(1, detail.wageNo());
            ps.setLong(2, detail.employeeId());
            ps.setLong(3, detail.workReportId());
            ps.setLong(4, detail.workOrderId());
            ps.setLong(5, detail.processId());
            ps.setString(6, detail.wageMonth());
            ps.setInt(7, detail.qualifiedQty());
            ps.setBigDecimal(8, detail.unitPrice());
            ps.setBigDecimal(9, detail.qualityCoefficient());
            ps.setBigDecimal(10, detail.skillCoefficient());
            ps.setBigDecimal(11, detail.baseAmount());
            ps.setBigDecimal(12, detail.adjustmentAmount());
            ps.setBigDecimal(13, detail.payableAmount());
            ps.setString(14, detail.status());
        });
        int total = 0;
        for (int[] batch : affected) {
            for (int rows : batch) {
                total += rows;
            }
        }
        return total;
    }

    @Override
    public List<WageDetailView> findDetails(long employeeId, String wageMonth) {
        return jdbcTemplate.query(
                DETAIL_SELECT + """
                         WHERE w.employee_id = ? AND w.wage_month = ? AND w.status <> 'VOID'
                         ORDER BY r.report_date, w.id
                        """,
                DETAIL_VIEW_MAPPER, employeeId, wageMonth);
    }

    @Override
    public Optional<WageDetailView> findDetailById(long id) {
        List<WageDetailView> rows = jdbcTemplate.query(
                DETAIL_SELECT + " WHERE w.id = ?",
                DETAIL_VIEW_MAPPER, id);
        return rows.stream().findFirst();
    }

    @Override
    public List<EmployeeWageRow> summarizeMonth(String wageMonth) {
        return jdbcTemplate.query("""
                SELECT w.employee_id, e.emp_no, e.emp_name,
                       COUNT(*) AS detail_count,
                       SUM(w.payable_amount) AS total_payable
                FROM mes_wage_detail w
                JOIN mes_employee e ON e.id = w.employee_id
                WHERE w.wage_month = ? AND w.status <> 'VOID'
                GROUP BY w.employee_id, e.emp_no, e.emp_name
                ORDER BY total_payable DESC, w.employee_id
                """, (rs, rowNum) -> new EmployeeWageRow(
                rs.getLong("employee_id"),
                rs.getString("emp_no"),
                rs.getString("emp_name"),
                rs.getInt("detail_count"),
                rs.getBigDecimal("total_payable")
        ), wageMonth);
    }
}
