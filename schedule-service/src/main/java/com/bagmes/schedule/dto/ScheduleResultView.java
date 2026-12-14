package com.bagmes.schedule.dto;

import com.bagmes.schedule.entity.ScheduleResult;
import com.bagmes.schedule.entity.ScheduleTask;

import java.util.List;

public record ScheduleResultView(
        ScheduleTask task,
        ScheduleResult result,
        List<ScheduleDetailView> details
) {
}
