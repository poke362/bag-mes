package com.bagmes.wage.common;

import java.time.OffsetDateTime;

/**
 * 统一 API 响应结构，前端只需要判断 code 是否为 0。
 */
public record ApiResponse<T>(int code, String message, T data, String timestamp) {

    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(0, message, data, OffsetDateTime.now().toString());
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null, OffsetDateTime.now().toString());
    }
}
