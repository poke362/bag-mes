package com.bagmes.wage.service;

import com.bagmes.wage.dto.WageCalculationResult;
import com.bagmes.wage.dto.WageDetailView;
import com.bagmes.wage.dto.WageMonthSummaryView;
import com.bagmes.wage.dto.WageSummaryView;

public interface WageService {

    WageCalculationResult calculate(long employeeId, String wageMonth);

    WageSummaryView query(long employeeId, String wageMonth);

    WageMonthSummaryView queryMonth(String wageMonth);

    WageDetailView detail(long id);
}
