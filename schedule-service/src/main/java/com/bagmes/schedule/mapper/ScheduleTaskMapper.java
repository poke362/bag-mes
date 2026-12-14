package com.bagmes.schedule.mapper;

import com.bagmes.schedule.entity.ScheduleTask;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ScheduleTaskMapper {

    long insertTask(String taskNo, String taskName, String strategyType,
                    String orderScopeJson, String paramJson);

    void insertParams(long taskId, Map<String, String> params);

    Optional<ScheduleTask> findById(long id);

    Optional<ScheduleTask> findForUpdate(long id);

    List<ScheduleTask> findAll();

    void updateRunning(long id);

    void updateFinished(long id, String status);
}
