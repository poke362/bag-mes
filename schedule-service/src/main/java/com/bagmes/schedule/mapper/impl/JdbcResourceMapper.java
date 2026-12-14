package com.bagmes.schedule.mapper.impl;

import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.Shift;
import com.bagmes.schedule.mapper.ResourceMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class JdbcResourceMapper implements ResourceMapper {

    private final JdbcTemplate jdbc;

    public JdbcResourceMapper(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ProductionLine> findActiveLines() {
        RowMapper<ProductionLine> mapper = (rs, i) -> new ProductionLine(
                rs.getLong("id"), rs.getString("line_code"), rs.getString("line_name"),
                rs.getString("capability_code"), rs.getInt("capacity_per_hour"));
        return jdbc.query("SELECT id, line_code, line_name, capability_code, capacity_per_hour "
                + "FROM mes_production_line WHERE status = 1 ORDER BY id", mapper);
    }

    @Override
    public List<Shift> findAllShifts() {
        RowMapper<Shift> mapper = (rs, i) -> new Shift(
                rs.getLong("id"), rs.getLong("line_id"),
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("end_time").toLocalDateTime());
        return jdbc.query("SELECT id, line_id, start_time, end_time FROM mes_shift "
                + "ORDER BY line_id, start_time", mapper);
    }
}
