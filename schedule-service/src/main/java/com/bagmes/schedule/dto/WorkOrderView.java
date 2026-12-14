package com.bagmes.schedule.dto;

import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;

import java.util.List;

public record WorkOrderView(WorkOrder workOrder, List<WorkOrderOperation> operations) {
}
