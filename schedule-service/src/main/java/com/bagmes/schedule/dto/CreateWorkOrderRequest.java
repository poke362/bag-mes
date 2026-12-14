package com.bagmes.schedule.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record CreateWorkOrderRequest(
        @NotBlank(message = "orderNo 不能为空")
        String orderNo,

        @NotBlank(message = "productName 不能为空")
        String productName,

        @NotNull(message = "quantity 不能为空")
        @Min(value = 1, message = "quantity 必须大于 0")
        Integer quantity,

        @NotNull(message = "priority 不能为空")
        @Min(value = 1, message = "priority 从 1 开始")
        Integer priority,

        @NotNull(message = "dueDate 不能为空")
        @Future(message = "dueDate 必须晚于当前时间")
        LocalDateTime dueDate
) {
}
