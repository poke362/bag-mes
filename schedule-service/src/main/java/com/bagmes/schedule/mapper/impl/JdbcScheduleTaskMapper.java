package com.bagmes.schedule.mapper.impl;

import com.bagmes.schedule.entity.ScheduleTask;
import com.bagmes.schedule.mapper.ScheduleTaskMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JdbcScheduleTaskMapper implements ScheduleTaskMapper {

    private static final RowMapper<ScheduleTask> MAPPER = (rs, i) -> new ScheduleTask(
            rs.getLong("id"), rs.getString("task_no"), rs.getString("task_name"),
            rs.getString("strategy_type"), rs.getString("order_scope_json"),
            rs.getString("param_json"), rs.getString("status"),
            rs.getTimestamp("submitted_at").toLocalDateTime());

    private final JdbcTemplate jdbc;

    public JdbcScheduleTaskMapper(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long insertTask(String taskNo, String taskName, String strategyType,
                           String orderScopeJson, String paramJson) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO mes_schedule_task(task_no, task_name, strategy_type, order_scope_json, param_json, status) "
                            + "VALUES (?, ?, ?, CAST(? AS JSON), CAST(? AS JSON), 'CREATED')",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, taskNo);
            ps.setString(2, taskName);
            ps.setString(3, strategyType);
            ps.setString(4, orderScopeJson);
            ps.setString(5, paramJson);
            return ps;
        }, keyHolder);
        return keyHolder.getKey().longValue();
    }

    @Override
    public void insertParams(long taskId, Map<String, String> params) {
        params.forEach((key, value) -> jdbc.update(
                "INSERT INTO mes_schedule_strategy_param(task_id, param_key, param_value, data_type) "
                        + "VALUES (?, ?, ?, 'STRING')", taskId, key, value));
    }

    @Override
    public Optional<ScheduleTask> findById(long id) {
        return jdbc.query("SELECT id, task_no, task_name, strategy_type, order_scope_json, param_json, "
                + "status, submitted_at FROM mes_schedule_task WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public Optional<ScheduleTask> findForUpdate(long id) {
        return jdbc.query("SELECT id, task_no, task_name, strategy_type, order_scope_json, param_json, "
                + "status, submitted_at FROM mes_schedule_task WHERE id = ? FOR UPDATE", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<ScheduleTask> findAll() {
        return jdbc.query("SELECT id, task_no, task_name, strategy_type, order_scope_json, param_json, "
                + "status, submitted_at FROM mes_schedule_task ORDER BY id DESC", MAPPER);
    }

    @Override
    public void updateRunning(long id) {
        jdbc.update("UPDATE mes_schedule_task SET status = 'RUNNING', started_at = CURRENT_TIMESTAMP(3) WHERE id = ?", id);
    }

    @Override
    public void updateFinished(long id, String status) {
        jdbc.update("UPDATE mes_schedule_task SET status = ?, finished_at = CURRENT_TIMESTAMP(3) WHERE id = ?", status, id);
    }
}
