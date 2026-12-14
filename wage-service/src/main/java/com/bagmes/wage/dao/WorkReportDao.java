package com.bagmes.wage.dao;

import com.bagmes.wage.entity.WorkReport;

import java.util.List;

public interface WorkReportDao {

    /**
     * 查询员工指定月份内“已审核且尚未结算”的报工记录。
     */
    List<WorkReport> findSettleable(long employeeId, String wageMonth);
}
