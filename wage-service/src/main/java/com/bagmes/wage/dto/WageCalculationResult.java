package com.bagmes.wage.dto;

/**
 * 核算结果。newlyCalculated=false 表示命中幂等逻辑，直接返回已有结果。
 */
public record WageCalculationResult(WageSummaryView summary, boolean newlyCalculated) {
}
