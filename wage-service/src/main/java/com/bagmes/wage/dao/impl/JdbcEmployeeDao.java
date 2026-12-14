package com.bagmes.wage.dao.impl;

import com.bagmes.wage.dao.EmployeeDao;
import com.bagmes.wage.entity.Employee;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class JdbcEmployeeDao implements EmployeeDao {

    private static final RowMapper<Employee> ROW_MAPPER = (rs, rowNum) -> new Employee(
            rs.getLong("id"),
            rs.getString("emp_no"),
            rs.getString("emp_name"),
            rs.getObject("team_id", Long.class),
            rs.getString("skill_level"),
            rs.getBigDecimal("skill_coefficient"),
            rs.getInt("status")
    );

    private static final String BASE_SQL = """
            SELECT id, emp_no, emp_name, team_id, skill_level, skill_coefficient, status
            FROM mes_employee
            WHERE id = ?
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcEmployeeDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Employee> findById(long employeeId) {
        List<Employee> rows = jdbcTemplate.query(BASE_SQL, ROW_MAPPER, employeeId);
        return rows.stream().findFirst();
    }

    @Override
    public Optional<Employee> findByIdForUpdate(long employeeId) {
        List<Employee> rows = jdbcTemplate.query(BASE_SQL + " FOR UPDATE", ROW_MAPPER, employeeId);
        return rows.stream().findFirst();
    }
}
