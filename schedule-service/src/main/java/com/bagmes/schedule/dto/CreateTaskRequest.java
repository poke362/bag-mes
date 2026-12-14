package com.bagmes.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;
import java.util.Map;

public record CreateTaskRequest(
        @NotBlank(message = "taskName 不能为空")
        String taskName,

        @NotBlank(message = "strategyType 不能为空")
        @Pattern(regexp = "HYBRID_EDD|EDD|SPT", message = "strategyType 仅支持 HYBRID_EDD/EDD/SPT")
        String strategyType,

        @NotEmpty(message = "orderIds 不能为空")
        List<Long> orderIds,

        Map<String, String> params
) {
}
