package com.bagmes.schedule.service;

import com.bagmes.schedule.dto.CreateTaskRequest;
import com.bagmes.schedule.dto.CreateWorkOrderRequest;
import com.bagmes.schedule.dto.ScheduleResultView;
import com.bagmes.schedule.dto.WorkOrderView;
import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.ScheduleTask;
import com.bagmes.schedule.entity.WorkOrder;

import java.util.List;

public interface ScheduleService {

    List<WorkOrder> listOrders();

    WorkOrderView getOrder(long id);

    WorkOrderView createOrder(CreateWorkOrderRequest request);

    List<ProductionLine> listLines();

    ScheduleTask createTask(CreateTaskRequest request);

    List<ScheduleTask> listTasks();

    ScheduleTask getTask(long id);

    ScheduleResultView runTask(long id);

    ScheduleResultView getResult(long id);
}
