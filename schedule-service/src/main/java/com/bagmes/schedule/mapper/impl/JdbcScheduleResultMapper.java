package com.bagmes.schedule.mapper.impl;

import com.bagmes.schedule.dto.ScheduleDetailView;
import com.bagmes.schedule.entity.SchedulePlan;
import com.bagmes.schedule.entity.ScheduleResult;
import com.bagmes.schedule.mapper.ScheduleResultMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcScheduleResultMapper implements ScheduleResultMapper {

    private static final RowMapper<ScheduleResult> RESULT_MAPPER = (rs, i) -> new ScheduleResult(
            rs.getLong("id"), rs.getLong("task_id"), rs.getString("result_no"),
            rs.getInt("total_orders"), rs.getInt("scheduled_orders"),
            rs.getInt("conflict_count"), rs.getInt("makespan_minutes"),
            rs.getBigDecimal("avg_utilization"), rs.getString("status"));

    private final JdbcTemplate jdbc;

    public JdbcScheduleResultMapper(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insertResult(long taskId, String resultNo, int totalOrders, int scheduledOrders,
                             int conflictCount, int makespanMinutes, double avgUtilization) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO mes_schedule_result(task_id, result_no, total_orders, scheduled_orders, "
                            + "conflict_count, makespan_minutes, avg_utilization, status) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 'SUCCESS')",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, taskId);
            ps.setString(2, resultNo);
            ps.setInt(3, totalOrders);
            ps.setInt(4, scheduledOrders);
            ps.setInt(5, conflictCount);
            ps.setInt(6, makespanMinutes);
            ps.setDouble(7, avgUtilization);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    @Override
    public void batchInsertDetails(long resultId, long taskId, List<SchedulePlan> plans) {
        jdbc.batchUpdate("""
                INSERT INTO mes_schedule_detail(result_id, task_id, work_order_id, work_order_process_id,
                    line_id, start_time, end_time, sequence_no, conflict_flag, conflict_reason)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, plans, 100, (ps, plan) -> {
            ps.setLong(1, resultId);
            ps.setLong(2, taskId);
            ps.setLong(3, plan.workOrderId());
            ps.setLong(4, plan.workOrderProcessId());
            if (plan.lineId() == null) {
                ps.setObject(5, null);
            } else {
                ps.setLong(5, plan.lineId());
            }
            ps.setObject(6, plan.startTime());
            ps.setObject(7, plan.endTime());
            ps.setInt(8, plan.sequenceNo());
            ps.setBoolean(9, Boolean.TRUE.equals(plan.conflict()));
            ps.setString(10, plan.conflictReason());
        });
    }

    @Override
    public Optional<ScheduleResult> findByTaskId(long taskId) {
        return jdbc.query("SELECT id, task_id, result_no, total_orders, scheduled_orders, conflict_count, "
                + "makespan_minutes, avg_utilization, status FROM mes_schedule_result WHERE task_id = ?",
                RESULT_MAPPER, taskId).stream().findFirst();
    }

    @Override
    public List<ScheduleDetailView> findDetails(long taskId) {
        RowMapper<ScheduleDetailView> mapper = (rs, i) -> new ScheduleDetailView(
                rs.getLong("id"), rs.getLong("work_order_id"), rs.getString("order_no"),
                rs.getString("product_name"), rs.getString("process_name"), rs.getString("line_code"),
                rs.getTimestamp("start_time") == null ? null : rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("end_time") == null ? null : rs.getTimestamp("end_time").toLocalDateTime(),
                rs.getInt("sequence_no"), rs.getBoolean("conflict_flag"), rs.getString("conflict_reason"));
        return jdbc.query("""
                SELECT d.id, d.work_order_id, wo.order_no, wo.product_name, p.process_name,
                       l.line_code, d.start_time, d.end_time, d.sequence_no, d.conflict_flag, d.conflict_reason
                FROM mes_schedule_detail d
                JOIN mes_work_order wo ON wo.id = d.work_order_id
                JOIN mes_work_order_process wop ON wop.id = d.work_order_process_id
                JOIN mes_process p ON p.id = wop.process_id
                LEFT JOIN mes_production_line l ON l.id = d.line_id
                WHERE d.task_id = ?
                ORDER BY wo.priority, wo.due_date, d.work_order_id, d.sequence_no
                """, mapper, taskId);
    }
}
