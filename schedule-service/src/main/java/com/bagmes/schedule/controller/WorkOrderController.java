package com.bagmes.schedule.controller;

import com.bagmes.schedule.common.ApiResponse;
import com.bagmes.schedule.dto.CreateWorkOrderRequest;
import com.bagmes.schedule.dto.WorkOrderView;
import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.service.ScheduleService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Validated
public class WorkOrderController {

    private final ScheduleService scheduleService;

    public WorkOrderController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @GetMapping("/work-orders")
    public ApiResponse<List<WorkOrder>> listOrders() {
        return ApiResponse.ok("工单列表查询成功", scheduleService.listOrders());
    }

    @GetMapping("/work-orders/{id}")
    public ApiResponse<WorkOrderView> getOrder(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("工单详情查询成功", scheduleService.getOrder(id));
    }

    @PostMapping("/work-orders")
    public ApiResponse<WorkOrderView> createOrder(@Valid @RequestBody CreateWorkOrderRequest request) {
        return ApiResponse.ok("工单创建成功，已生成标准工序", scheduleService.createOrder(request));
    }

    @GetMapping("/lines")
    public ApiResponse<List<ProductionLine>> listLines() {
        return ApiResponse.ok("产线列表查询成功", scheduleService.listLines());
    }
}
