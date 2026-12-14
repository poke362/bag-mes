package com.bagmes.schedule.mapper.impl;

import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;
import com.bagmes.schedule.mapper.WorkOrderMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Repository
public class JdbcWorkOrderMapper implements WorkOrderMapper {

    private static final RowMapper<WorkOrder> ORDER_MAPPER = (rs, i) -> new WorkOrder(
            rs.getLong("id"), rs.getString("order_no"), rs.getString("product_name"),
            rs.getInt("quantity"), rs.getInt("priority"),
            rs.getTimestamp("due_date").toLocalDateTime(), rs.getString("status"));

    private static final RowMapper<WorkOrderOperation> OP_MAPPER = (rs, i) -> new WorkOrderOperation(
            rs.getLong("wop_id"), rs.getLong("work_order_id"), rs.getInt("seq_no"),
            rs.getString("process_code"), rs.getString("process_name"),
            rs.getString("capability_code"), rs.getBigDecimal("standard_minutes"),
            rs.getInt("plan_qty"));

    private final JdbcTemplate jdbc;

    public JdbcWorkOrderMapper(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<WorkOrder> findAll() {
        return jdbc.query("SELECT id, order_no, product_name, quantity, priority, due_date, status "
                + "FROM mes_work_order ORDER BY priority, due_date, id", ORDER_MAPPER);
    }

    @Override
    public Optional<WorkOrder> findById(long id) {
        return jdbc.query("SELECT id, order_no, product_name, quantity, priority, due_date, status "
                + "FROM mes_work_order WHERE id = ?", ORDER_MAPPER, id).stream().findFirst();
    }

    @Override
    public List<WorkOrder> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        String placeholders = String.join(",", Collections.nCopies(ids.size(), "?"));
        String sql = "SELECT id, order_no, product_name, quantity, priority, due_date, status "
                + "FROM mes_work_order WHERE id IN (" + placeholders + ")";
        return jdbc.query(sql, ORDER_MAPPER, ids.toArray());
    }

    @Override
    public long insert(WorkOrder order) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO mes_work_order(order_no, product_name, quantity, priority, due_date, status) "
                            + "VALUES (?, ?, ?, ?, ?, 'RELEASED')", Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, order.orderNo());
            ps.setString(2, order.productName());
            ps.setInt(3, order.quantity());
            ps.setInt(4, order.priority());
            ps.setObject(5, order.dueDate());
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    @Override
    public void insertDefaultOperations(long orderId, int quantity) {
        jdbc.update("""
                INSERT INTO mes_work_order_process(work_order_id, process_id, seq_no, plan_qty, status)
                SELECT ?, id,
                       CASE id WHEN 1 THEN 10 WHEN 2 THEN 20 WHEN 3 THEN 30 ELSE 40 END,
                       ?, 'PENDING'
                FROM mes_process WHERE id IN (1,2,3,4)
                """, orderId, quantity);
    }

    @Override
    public List<WorkOrderOperation> findOperations(long orderId) {
        return jdbc.query("""
                SELECT wop.id AS wop_id, wop.work_order_id, wop.seq_no,
                       p.process_code, p.process_name, p.capability_code,
                       p.standard_minutes, wop.plan_qty
                FROM mes_work_order_process wop
                JOIN mes_process p ON p.id = wop.process_id
                WHERE wop.work_order_id = ?
                ORDER BY wop.seq_no
                """, OP_MAPPER, orderId);
    }

    @Override
    public List<WorkOrderOperation> findOperationsByOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyList();
        }
        String placeholders = String.join(",", Collections.nCopies(orderIds.size(), "?"));
        String sql = """
                SELECT wop.id AS wop_id, wop.work_order_id, wop.seq_no,
                       p.process_code, p.process_name, p.capability_code,
                       p.standard_minutes, wop.plan_qty
                FROM mes_work_order_process wop
                JOIN mes_process p ON p.id = wop.process_id
                WHERE wop.work_order_id IN (%s)
                ORDER BY wop.work_order_id, wop.seq_no
                """.formatted(placeholders);
        return jdbc.query(sql, OP_MAPPER, orderIds.toArray());
    }

    @Override
    public void markScheduled(long orderId) {
        jdbc.update("UPDATE mes_work_order SET status = 'SCHEDULED' WHERE id = ?", orderId);
    }
}
