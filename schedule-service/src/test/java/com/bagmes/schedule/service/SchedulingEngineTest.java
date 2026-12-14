package com.bagmes.schedule.service;

import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.Shift;
import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulingEngineTest {

    private final SchedulingEngine engine = new SchedulingEngine();

    @Test
    void shouldScheduleOperationsInSequenceAndRespectCapacity() {
        WorkOrder order = new WorkOrder(1L, "WO1", "双肩包", 10, 1,
                LocalDateTime.of(2026, 11, 21, 18, 0), "RELEASED");
        WorkOrderOperation cut = new WorkOrderOperation(11L, 1L, 10, "CUT", "裁断", "CUT",
                new BigDecimal("2.00"), 10);
        WorkOrderOperation sew = new WorkOrderOperation(12L, 1L, 20, "SEW", "缝制", "SEW",
                new BigDecimal("5.00"), 10);
        ProductionLine cutLine = new ProductionLine(1L, "L1", "裁断线", "CUT", 20);
        ProductionLine sewLine = new ProductionLine(2L, "L2", "缝制线", "SEW", 8);
        Shift shift = new Shift(1L, 1L,
                LocalDateTime.of(2026, 11, 20, 8, 0),
                LocalDateTime.of(2026, 11, 20, 17, 0));

        SchedulingEngine.ScheduleOutcome out = engine.run(
                "HYBRID_EDD", Map.of("setupPenaltyMinutes", "15"), List.of(order),
                Map.of(1L, List.of(cut, sew)), List.of(cutLine, sewLine),
                Map.of(1L, List.of(shift), 2L, List.of(
                        new Shift(2L, 2L, shift.startTime(), shift.endTime()))));

        assertThat(out.totalOrders()).isEqualTo(1);
        assertThat(out.scheduledOrders()).isEqualTo(1);
        assertThat(out.conflictCount()).isZero();
        assertThat(out.plans()).hasSize(2);
        assertThat(out.plans().get(0).endTime()).isBeforeOrEqualTo(out.plans().get(1).startTime());
    }

    @Test
    void shouldFlagOrderThatExceedsDueDate() {
        WorkOrder order = new WorkOrder(2L, "WO2", "腰包", 50, 1,
                LocalDateTime.of(2026, 11, 20, 9, 0), "RELEASED");
        WorkOrderOperation cut = new WorkOrderOperation(21L, 2L, 10, "CUT", "裁断", "CUT",
                new BigDecimal("10.00"), 50);
        ProductionLine line = new ProductionLine(1L, "L1", "裁断线", "CUT", 20);
        Shift shift = new Shift(1L, 1L,
                LocalDateTime.of(2026, 11, 20, 8, 0),
                LocalDateTime.of(2026, 11, 20, 17, 0));

        SchedulingEngine.ScheduleOutcome out = engine.run(
                "HYBRID_EDD", Map.of(), List.of(order), Map.of(2L, List.of(cut)),
                List.of(line), Map.of(1L, List.of(shift)));

        assertThat(out.conflictCount()).isEqualTo(1);
        assertThat(out.plans().get(0).conflict()).isTrue();
        assertThat(out.plans().get(0).conflictReason()).contains("超出交期");
    }
}
