package com.bagmes.schedule.controller;

import com.bagmes.schedule.common.ApiResponse;
import com.bagmes.schedule.dto.CreateTaskRequest;
import com.bagmes.schedule.dto.ScheduleResultView;
import com.bagmes.schedule.entity.ScheduleTask;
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
@RequestMapping("/api/v1/schedule/tasks")
@Validated
public class ScheduleController {

    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }

    @PostMapping
    public ApiResponse<ScheduleTask> createTask(@Valid @RequestBody CreateTaskRequest request) {
        return ApiResponse.ok("排产任务创建成功", scheduleService.createTask(request));
    }

    @GetMapping
    public ApiResponse<List<ScheduleTask>> listTasks() {
        return ApiResponse.ok("排产任务列表查询成功", scheduleService.listTasks());
    }

    @GetMapping("/{id}")
    public ApiResponse<ScheduleTask> getTask(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("排产任务查询成功", scheduleService.getTask(id));
    }

    @PostMapping("/{id}/run")
    public ApiResponse<ScheduleResultView> run(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("排产执行成功", scheduleService.runTask(id));
    }

    @GetMapping("/{id}/result")
    public ApiResponse<ScheduleResultView> result(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("排产结果查询成功", scheduleService.getResult(id));
    }
}
