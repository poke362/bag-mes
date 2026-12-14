package com.bagmes.schedule.service.impl;

import com.bagmes.schedule.common.BusinessException;
import com.bagmes.schedule.dto.CreateTaskRequest;
import com.bagmes.schedule.dto.CreateWorkOrderRequest;
import com.bagmes.schedule.dto.ScheduleDetailView;
import com.bagmes.schedule.dto.ScheduleResultView;
import com.bagmes.schedule.dto.WorkOrderView;
import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.ScheduleResult;
import com.bagmes.schedule.entity.ScheduleTask;
import com.bagmes.schedule.entity.Shift;
import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;
import com.bagmes.schedule.mapper.ResourceMapper;
import com.bagmes.schedule.mapper.ScheduleResultMapper;
import com.bagmes.schedule.mapper.ScheduleTaskMapper;
import com.bagmes.schedule.mapper.WorkOrderMapper;
import com.bagmes.schedule.service.ScheduleService;
import com.bagmes.schedule.service.SchedulingEngine;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class ScheduleServiceImpl implements ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleServiceImpl.class);
    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WorkOrderMapper workOrderMapper;
    private final ResourceMapper resourceMapper;
    private final ScheduleTaskMapper taskMapper;
    private final ScheduleResultMapper resultMapper;
    private final SchedulingEngine engine;
    private final ObjectMapper objectMapper;

    public ScheduleServiceImpl(WorkOrderMapper workOrderMapper,
                               ResourceMapper resourceMapper,
                               ScheduleTaskMapper taskMapper,
                               ScheduleResultMapper resultMapper,
                               SchedulingEngine engine,
                               ObjectMapper objectMapper) {
        this.workOrderMapper = workOrderMapper;
        this.resourceMapper = resourceMapper;
        this.taskMapper = taskMapper;
        this.resultMapper = resultMapper;
        this.engine = engine;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<WorkOrder> listOrders() {
        return workOrderMapper.findAll();
    }

    @Override
    public WorkOrderView getOrder(long id) {
        WorkOrder order = workOrderMapper.findById(id)
                .orElseThrow(() -> new BusinessException(40401, HttpStatus.NOT_FOUND, "工单不存在：" + id));
        return new WorkOrderView(order, workOrderMapper.findOperations(id));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = Exception.class)
    public WorkOrderView createOrder(CreateWorkOrderRequest request) {
        WorkOrder order = new WorkOrder(null, request.orderNo(), request.productName(),
                request.quantity(), request.priority(), request.dueDate(), "RELEASED");
        long id = workOrderMapper.insert(order);
        workOrderMapper.insertDefaultOperations(id, request.quantity());
        return getOrder(id);
    }

    @Override
    public List<ProductionLine> listLines() {
        return resourceMapper.findActiveLines();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = Exception.class)
    public ScheduleTask createTask(CreateTaskRequest request) {
        List<Long> orderIds = request.orderIds().stream().distinct().toList();
        List<WorkOrder> found = workOrderMapper.findByIds(orderIds);
        if (found.size() != orderIds.size()) {
            throw new BusinessException(40010, HttpStatus.BAD_REQUEST, "存在无效工单 ID，请检查 orderIds");
        }
        Map<String, String> params = defaultParams(request.params());
        String taskNo = "SCH" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
        String scopeJson;
        String paramJson;
        try {
            scopeJson = objectMapper.writeValueAsString(Map.of("orderIds", orderIds));
            paramJson = objectMapper.writeValueAsString(params);
        } catch (Exception ex) {
            throw new BusinessException(40011, HttpStatus.BAD_REQUEST, "策略参数无法序列化");
        }
        long id = taskMapper.insertTask(taskNo, request.taskName(), request.strategyType(), scopeJson, paramJson);
        taskMapper.insertParams(id, params);
        log.info("创建排产任务 taskNo={}, strategy={}, orders={}", taskNo, request.strategyType(), orderIds.size());
        return taskMapper.findById(id).orElseThrow();
    }

    @Override
    public List<ScheduleTask> listTasks() {
        return taskMapper.findAll();
    }

    @Override
    public ScheduleTask getTask(long id) {
        return taskMapper.findById(id)
                .orElseThrow(() -> new BusinessException(40402, HttpStatus.NOT_FOUND, "排产任务不存在：" + id));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED,
            isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class, timeout = 30)
    public ScheduleResultView runTask(long id) {
        ScheduleTask task = taskMapper.findForUpdate(id)
                .orElseThrow(() -> new BusinessException(40402, HttpStatus.NOT_FOUND, "排产任务不存在：" + id));
        if (!"CREATED".equals(task.status())) {
            throw new BusinessException(40910, HttpStatus.CONFLICT,
                    "任务状态为 " + task.status() + "，不能重复执行");
        }
        taskMapper.updateRunning(id);

        List<Long> orderIds = readOrderIds(task.orderScopeJson());
        List<WorkOrder> orders = workOrderMapper.findByIds(orderIds);
        if (orders.isEmpty()) {
            throw new BusinessException(40911, HttpStatus.CONFLICT, "任务没有可排产的工单");
        }
        List<WorkOrderOperation> allOps = workOrderMapper.findOperationsByOrderIds(orderIds);
        Map<Long, List<WorkOrderOperation>> opsByOrder = allOps.stream()
                .collect(Collectors.groupingBy(WorkOrderOperation::workOrderId, LinkedHashMap::new, Collectors.toList()));
        List<ProductionLine> lines = resourceMapper.findActiveLines();
        if (lines.isEmpty()) {
            throw new BusinessException(40912, HttpStatus.CONFLICT, "没有可用产线");
        }
        Map<Long, List<Shift>> shiftsByLine = resourceMapper.findAllShifts().stream()
                .collect(Collectors.groupingBy(Shift::lineId, LinkedHashMap::new, Collectors.toList()));
        Map<String, String> params = readParams(task.paramJson());

        SchedulingEngine.ScheduleOutcome outcome = engine.run(
                task.strategyType(), params, orders, opsByOrder, lines, shiftsByLine);
        if (outcome.plans().isEmpty()) {
            throw new BusinessException(40913, HttpStatus.CONFLICT, "未生成任何排产明细");
        }

        String resultNo = "RES" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
        long resultId = resultMapper.insertResult(id, resultNo, outcome.totalOrders(),
                outcome.scheduledOrders(), outcome.conflictCount(), outcome.makespanMinutes(),
                outcome.utilization());
        resultMapper.batchInsertDetails(resultId, id, outcome.plans());
        orders.forEach(order -> workOrderMapper.markScheduled(order.id()));
        taskMapper.updateFinished(id, "SUCCESS");
        log.info("排产完成 taskNo={}, orders={}, conflicts={}, makespan={}min",
                task.taskNo(), outcome.totalOrders(), outcome.conflictCount(), outcome.makespanMinutes());
        return getResult(id);
    }

    @Override
    public ScheduleResultView getResult(long id) {
        ScheduleTask task = getTask(id);
        ScheduleResult result = resultMapper.findByTaskId(id)
                .orElseThrow(() -> new BusinessException(40403, HttpStatus.NOT_FOUND, "任务尚未生成排产结果"));
        List<ScheduleDetailView> details = resultMapper.findDetails(id);
        return new ScheduleResultView(task, result, details);
    }

    private List<Long> readOrderIds(String json) {
        try {
            Map<String, List<Long>> scope = objectMapper.readValue(json, new TypeReference<>() {
            });
            return scope.getOrDefault("orderIds", List.of());
        } catch (Exception ex) {
            throw new BusinessException(50010, HttpStatus.INTERNAL_SERVER_ERROR, "工单范围解析失败");
        }
    }

    private Map<String, String> readParams(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    private Map<String, String> defaultParams(Map<String, String> input) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("priorityWeight", "0.6");
        params.put("dueDateWeight", "0.4");
        params.put("setupPenaltyMinutes", "15");
        params.put("allowOvertime", "false");
        if (input != null) {
            input.forEach((k, v) -> {
                if (v != null && !v.isBlank()) {
                    params.put(k, v);
                }
            });
        }
        return params;
    }
}
