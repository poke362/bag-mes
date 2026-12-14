package com.bagmes.wage.dao.impl;

import com.bagmes.wage.dao.WorkReportDao;
import com.bagmes.wage.entity.WorkReport;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcWorkReportDao implements WorkReportDao {

    private static final RowMapper<WorkReport> ROW_MAPPER = (rs, rowNum) -> new WorkReport(
            rs.getLong("id"),
            rs.getString("report_no"),
            rs.getLong("work_order_id"),
            rs.getLong("work_order_process_id"),
            rs.getLong("employee_id"),
            rs.getLong("process_id"),
            rs.getDate("report_date").toLocalDate(),
            rs.getString("report_month"),
            rs.getInt("qualified_qty"),
            rs.getInt("defect_qty"),
            rs.getBigDecimal("unit_price_snapshot"),
            rs.getBigDecimal("quality_coefficient"),
            rs.getBigDecimal("work_hours"),
            rs.getBigDecimal("wage_amount"),
            rs.getString("status")
    );

    /**
     * 仅查询 APPROVED 且未被工资明细引用的报工，NOT EXISTS 与唯一键共同保证不重复结算。
     */
    private static final String SETTLEABLE_SQL = """
            SELECT r.id, r.report_no, r.work_order_id, r.work_order_process_id,
                   r.employee_id, r.process_id, r.report_date, r.report_month,
                   r.qualified_qty, r.defect_qty, r.unit_price_snapshot,
                   r.quality_coefficient, r.work_hours, r.wage_amount, r.status
            FROM mes_work_report r
            WHERE r.employee_id = ?
              AND r.report_month = ?
              AND r.status = 'APPROVED'
              AND NOT EXISTS (
                  SELECT 1 FROM mes_wage_detail w WHERE w.work_report_id = r.id
              )
            ORDER BY r.report_date, r.id
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcWorkReportDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<WorkReport> findSettleable(long employeeId, String wageMonth) {
        return jdbcTemplate.query(SETTLEABLE_SQL, ROW_MAPPER, employeeId, wageMonth);
    }
}
