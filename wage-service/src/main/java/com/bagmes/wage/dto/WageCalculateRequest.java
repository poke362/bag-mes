package com.bagmes.wage.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * 工资核算请求。wageMonth 形如 2026-11。
 */
public record WageCalculateRequest(
        @NotNull(message = "employeeId 不能为空")
        @Min(value = 1, message = "employeeId 必须大于 0")
        Long employeeId,

        @NotBlank(message = "wageMonth 不能为空")
        @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "wageMonth 必须为 YYYY-MM 格式")
        String wageMonth
) {
}
