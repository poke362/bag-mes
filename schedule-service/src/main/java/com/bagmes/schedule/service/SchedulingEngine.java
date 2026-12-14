package com.bagmes.schedule.service;

import com.bagmes.schedule.entity.ProductionLine;
import com.bagmes.schedule.entity.SchedulePlan;
import com.bagmes.schedule.entity.Shift;
import com.bagmes.schedule.entity.WorkOrder;
import com.bagmes.schedule.entity.WorkOrderOperation;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 混合排产算法：优先级 + 最早交期（EDD）+ 有限产能贪心。
 *
 * 算法不直接访问数据库，输入为工单、工序、产线和班次，输出为每条工序的
 * 工单/工序/产线/起止时间，便于实验三替换为更复杂的策略时复用。
 */
@Component
public class SchedulingEngine {

    public ScheduleOutcome run(String strategyType,
                               Map<String, String> params,
                               List<WorkOrder> orders,
                               Map<Long, List<WorkOrderOperation>> operationsByOrder,
                               List<ProductionLine> lines,
                               Map<Long, List<Shift>> shiftsByLine) {
        List<WorkOrder> sorted = new ArrayList<>(orders);
        sorted.sort(orderComparator(strategyType, operationsByOrder));

        int setupMinutes = intParam(params, "setupPenaltyMinutes", 15);
        Map<Long, LocalDateTime> lineCursor = new HashMap<>();
        Map<Long, Long> lastOrderOnLine = new HashMap<>();
        List<SchedulePlan> plans = new ArrayList<>();
        int scheduledOrders = 0;
        int conflictCount = 0;

        for (WorkOrder order : sorted) {
            List<WorkOrderOperation> ops = operationsByOrder.getOrDefault(order.id(), List.of());
            LocalDateTime previousEnd = null;
            boolean orderConflict = false;
            Long lastLineId = null;

            for (WorkOrderOperation op : ops) {
                long duration = durationMinutes(op);
                Candidate best = null;

                for (ProductionLine line : lines) {
                    if (!line.capabilityCode().equals(op.capabilityCode())) {
                        continue;
                    }
                    LocalDateTime base = max(previousEnd, lineCursor.get(line.id()));
                    if (lastOrderOnLine.containsKey(line.id())
                            && !lastOrderOnLine.get(line.id()).equals(order.id())) {
                        base = max(base, lineCursor.get(line.id()).plusMinutes(setupMinutes));
                    }
                    Candidate candidate = earliestSlot(line, base, duration, shiftsByLine.get(line.id()));
                    if (candidate != null && (best == null || candidate.end().isBefore(best.end()))) {
                        best = candidate;
                    }
                }

                if (best == null) {
                    plans.add(new SchedulePlan(order.id(), op.wopId(), null, null, null,
                            op.seqNo(), true, "无满足能力与班次窗口的产线"));
                    orderConflict = true;
                    break;
                }

                plans.add(new SchedulePlan(order.id(), op.wopId(), best.line().id(),
                        best.start(), best.end(), op.seqNo(), false, null));
                previousEnd = best.end();
                lineCursor.put(best.line().id(), best.end());
                lastOrderOnLine.put(best.line().id(), order.id());
                lastLineId = best.line().id();
            }

            if (!orderConflict && previousEnd != null && previousEnd.isAfter(order.dueDate())) {
                long lateMinutes = ChronoUnit.MINUTES.between(order.dueDate(), previousEnd);
                SchedulePlan last = plans.get(plans.size() - 1);
                plans.set(plans.size() - 1, new SchedulePlan(last.workOrderId(), last.workOrderProcessId(),
                        last.lineId(), last.startTime(), last.endTime(), last.sequenceNo(), true,
                        "超出交期 " + lateMinutes + " 分钟"));
                orderConflict = true;
            }
            if (!orderConflict) {
                scheduledOrders++;
            } else {
                conflictCount++;
            }
        }

        int totalMinutes = plans.stream()
                .filter(p -> p.startTime() != null && p.endTime() != null)
                .mapToInt(p -> (int) Duration.between(p.startTime(), p.endTime()).toMinutes())
                .sum();
        LocalDateTime minStart = plans.stream().map(SchedulePlan::startTime).filter(t -> t != null)
                .min(LocalDateTime::compareTo).orElse(null);
        LocalDateTime maxEnd = plans.stream().map(SchedulePlan::endTime).filter(t -> t != null)
                .max(LocalDateTime::compareTo).orElse(null);
        int makespan = (minStart == null || maxEnd == null) ? 0
                : (int) ChronoUnit.MINUTES.between(minStart, maxEnd);
        double utilization = (makespan == 0 || lines.isEmpty()) ? 0
                : Math.min(100, totalMinutes * 100.0 / (makespan * lines.size()));

        return new ScheduleOutcome(orders.size(), scheduledOrders, conflictCount,
                makespan, Math.round(utilization * 100.0) / 100.0, plans);
    }

    private Comparator<WorkOrder> orderComparator(String strategyType,
                                                  Map<Long, List<WorkOrderOperation>> operationsByOrder) {
        Comparator<WorkOrder> due = Comparator.comparing(WorkOrder::dueDate);
        Comparator<WorkOrder> priority = Comparator.comparing(WorkOrder::priority);
        Comparator<WorkOrder> id = Comparator.comparing(WorkOrder::id);
        return switch (strategyType) {
            case "EDD" -> due.thenComparing(priority).thenComparing(id);
            case "SPT" -> Comparator.comparingInt((WorkOrder o) -> totalMinutes(operationsByOrder.get(o.id())))
                    .thenComparing(due).thenComparing(id);
            default -> priority.thenComparing(due).thenComparing(id);
        };
    }

    private int totalMinutes(List<WorkOrderOperation> ops) {
        if (ops == null) {
            return 0;
        }
        return ops.stream().mapToInt(op -> (int) durationMinutes(op)).sum();
    }

    private long durationMinutes(WorkOrderOperation op) {
        return (long) Math.ceil(op.planQty() * op.standardMinutes().doubleValue());
    }

    private Candidate earliestSlot(ProductionLine line, LocalDateTime base, long duration, List<Shift> shifts) {
        if (shifts == null) {
            return null;
        }
        for (Shift shift : shifts) {
            LocalDateTime start = max(shift.startTime(), base);
            LocalDateTime end = start.plusMinutes(duration);
            if (!start.isBefore(shift.startTime()) && !end.isAfter(shift.endTime())) {
                return new Candidate(line, start, end);
            }
        }
        return null;
    }

    private LocalDateTime max(LocalDateTime a, LocalDateTime b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.isAfter(b) ? a : b;
    }

    private int intParam(Map<String, String> params, String key, int defaultValue) {
        if (params == null || params.get(key) == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(params.get(key));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private record Candidate(ProductionLine line, LocalDateTime start, LocalDateTime end) {
    }

    public record ScheduleOutcome(
            int totalOrders,
            int scheduledOrders,
            int conflictCount,
            int makespanMinutes,
            double utilization,
            List<SchedulePlan> plans
    ) {
    }
}
