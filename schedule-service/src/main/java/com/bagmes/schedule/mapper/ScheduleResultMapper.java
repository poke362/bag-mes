package com.bagmes.schedule.mapper;

import com.bagmes.schedule.dto.ScheduleDetailView;
import com.bagmes.schedule.entity.SchedulePlan;
import com.bagmes.schedule.entity.ScheduleResult;

import java.util.List;
import java.util.Optional;

public interface ScheduleResultMapper {

    long insertResult(long taskId, String resultNo, int totalOrders, int scheduledOrders,
                      int conflictCount, int makespanMinutes, double avgUtilization);

    void batchInsertDetails(long resultId, long taskId, List<SchedulePlan> plans);

    Optional<ScheduleResult> findByTaskId(long taskId);

    List<ScheduleDetailView> findDetails(long taskId);
}
