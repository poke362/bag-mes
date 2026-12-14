package com.bagmes.wage.dao;

import com.bagmes.wage.entity.Employee;

import java.util.Optional;

public interface EmployeeDao {

    Optional<Employee> findById(long employeeId);

    /**
     * 在事务内对员工行加排他锁，串行化同一员工的工资核算请求。
     */
    Optional<Employee> findByIdForUpdate(long employeeId);
}
