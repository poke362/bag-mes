package com.bagmes.wage.service;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 生成工资明细业务单号。数据库 uk_wage_no 与 uk_wage_emp_report 提供双重唯一性兜底。
 */
@Component
public class WageNoGenerator {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private final AtomicInteger sequence = new AtomicInteger(0);

    public String next(String wageMonth) {
        String time = TIME_FORMAT.format(LocalDateTime.now(ZONE));
        int seq = Math.floorMod(sequence.getAndIncrement(), 1000);
        return "WG" + wageMonth.replace("-", "") + time + String.format("%03d", seq);
    }
}
