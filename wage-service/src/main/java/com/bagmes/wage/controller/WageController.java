package com.bagmes.wage.controller;

import com.bagmes.wage.common.ApiResponse;
import com.bagmes.wage.dto.WageCalculateRequest;
import com.bagmes.wage.dto.WageCalculationResult;
import com.bagmes.wage.dto.WageDetailView;
import com.bagmes.wage.dto.WageMonthSummaryView;
import com.bagmes.wage.dto.WageSummaryView;
import com.bagmes.wage.service.WageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人计件工资接口。
 * POST /api/v1/wages/calculate  核算
 * GET  /api/v1/wages            按员工+月份查询
 * GET  /api/v1/wages/summary    月度全员汇总
 * GET  /api/v1/wages/detail/{id} 单条工资明细
 */
@RestController
@RequestMapping("/api/v1/wages")
@Validated
public class WageController {

    private final WageService wageService;

    public WageController(WageService wageService) {
        this.wageService = wageService;
    }

    @PostMapping("/calculate")
    public ApiResponse<WageCalculationResult> calculate(@Valid @RequestBody WageCalculateRequest request) {
        WageCalculationResult result = wageService.calculate(request.employeeId(), request.wageMonth());
        String message = result.newlyCalculated()
                ? "工资核算成功，已生成计件工资明细"
                : "该员工当月工资已核算，返回已有结果（幂等）";
        return ApiResponse.ok(message, result);
    }

    @GetMapping
    public ApiResponse<WageSummaryView> query(
            @RequestParam @Min(value = 1, message = "employeeId 必须大于 0") long employeeId,
            @RequestParam @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "wageMonth 必须为 YYYY-MM") String wageMonth) {
        WageSummaryView summary = wageService.query(employeeId, wageMonth);
        String message = summary.detailCount() == 0 ? "该员工当月暂无工资明细" : "查询成功";
        return ApiResponse.ok(message, summary);
    }

    @GetMapping("/summary")
    public ApiResponse<WageMonthSummaryView> summary(
            @RequestParam @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "wageMonth 必须为 YYYY-MM") String wageMonth) {
        return ApiResponse.ok("月度工资汇总查询成功", wageService.queryMonth(wageMonth));
    }

    @GetMapping("/detail/{id}")
    public ApiResponse<WageDetailView> detail(@PathVariable @Min(1) long id) {
        return ApiResponse.ok("工资明细查询成功", wageService.detail(id));
    }
}
