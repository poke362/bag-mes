package com.bagmes.schedule.mapper;

import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;

import java.util.List;
import java.util.Optional;

public interface WorkOrderMapper {

    List<WorkOrder> findAll();

    Optional<WorkOrder> findById(long id);

    List<WorkOrder> findByIds(List<Long> ids);

    long insert(WorkOrder order);

    void insertDefaultOperations(long orderId, int quantity);

    List<WorkOrderOperation> findOperations(long orderId);

    List<WorkOrderOperation> findOperationsByOrderIds(List<Long> orderIds);

    void markScheduled(long orderId);
}
