package com.bagmes.schedule.mapper;

import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.Shift;

import java.util.List;

public interface ResourceMapper {

    List<ProductionLine> findActiveLines();

    List<Shift> findAllShifts();
}
