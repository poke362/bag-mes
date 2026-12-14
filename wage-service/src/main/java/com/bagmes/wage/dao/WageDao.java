package com.bagmes.wage.dao;

import com.bagmes.wage.dto.EmployeeWageRow;
import com.bagmes.wage.dto.WageDetailView;
import com.bagmes.wage.entity.WageDetail;

import java.util.List;
import java.util.Optional;

public interface WageDao {

    boolean existsByEmployeeAndMonth(long employeeId, String wageMonth);

    int batchInsert(List<WageDetail> details);

    List<WageDetailView> findDetails(long employeeId, String wageMonth);

    Optional<WageDetailView> findDetailById(long id);

    List<EmployeeWageRow> summarizeMonth(String wageMonth);
}
