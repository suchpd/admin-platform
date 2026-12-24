package com.company.admin.task.service;

import com.company.admin.task.domain.BizTask;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * 加权进度计算器。
 * <p>
 * 加权进度 = Σ(有效工时 × 优先级系数 × 单任务进度) / Σ(有效工时 × 优先级系数) × 100。
 * 有效工时：estimated_hours 为空或 ≤0 时使用基准工时（默认 0.50）。
 */
@Component
@RequiredArgsConstructor
public class WeightCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final PriorityConfigService config;

    /** 任务权重 = 有效工时 × 优先级系数 */
    public BigDecimal taskWeight(BizTask task) {
        BigDecimal hours = task.getEstimatedHours();
        if (hours == null || hours.compareTo(BigDecimal.ZERO) <= 0) {
            hours = config.getBaseHours();
        }
        BigDecimal weight = hours.multiply(config.coeff(task.getPriority())).setScale(4, RoundingMode.HALF_UP);
        // 兜底：系数配置为 0 时保持可计算的极小权重
        if (weight.compareTo(BigDecimal.ZERO) <= 0) {
            weight = new BigDecimal("0.0001");
        }
        return weight;
    }

    /** 单任务有效进度（0~1）。DONE 视为 100%。 */
    public BigDecimal effectiveProgress(BizTask task) {
        if ("DONE".equals(task.getStatus())) {
            return BigDecimal.ONE;
        }
        BigDecimal p = task.getProgress() == null ? BigDecimal.ZERO : task.getProgress();
        if (p.compareTo(BigDecimal.ZERO) < 0) {
            p = BigDecimal.ZERO;
        }
        if (p.compareTo(HUNDRED) > 0) {
            p = HUNDRED;
        }
        return p.divide(HUNDRED, 6, RoundingMode.HALF_UP);
    }

    /** 一组任务的加权进度（返回 0~100，保留 2 位）。空集合返回 0。 */
    public BigDecimal weightedProgress(Collection<BizTask> tasks) {
        return weightedProgress(tasks, task -> effectiveProgress(task).multiply(HUNDRED));
    }

    /**
     * 按给定的单任务进度（0~100）计算加权进度。
     */
    public BigDecimal weightedProgress(Collection<BizTask> tasks, Function<BizTask, BigDecimal> progressPercentFn) {
        if (tasks == null || tasks.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal sumWeight = BigDecimal.ZERO;
        BigDecimal sumValue = BigDecimal.ZERO;
        for (BizTask task : tasks) {
            BigDecimal weight = taskWeight(task);
            BigDecimal percent = progressPercentFn.apply(task);
            if (percent == null) {
                percent = BigDecimal.ZERO;
            }
            if (percent.compareTo(BigDecimal.ZERO) < 0) {
                percent = BigDecimal.ZERO;
            }
            if (percent.compareTo(HUNDRED) > 0) {
                percent = HUNDRED;
            }
            sumWeight = sumWeight.add(weight);
            sumValue = sumValue.add(weight.multiply(percent));
        }
        if (sumWeight.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return sumValue.divide(sumWeight, 2, RoundingMode.HALF_UP);
    }

    /** 汇总：总工时（有效工时的合计）、已完成工时（DONE 任务的有效工时合计） */
    public BigDecimal[] hoursSummary(Collection<BizTask> tasks) {
        BigDecimal total = BigDecimal.ZERO;
        BigDecimal completed = BigDecimal.ZERO;
        if (tasks != null) {
            for (BizTask t : tasks) {
                BigDecimal h = t.getEstimatedHours();
                if (h == null || h.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                total = total.add(h);
                if ("DONE".equals(t.getStatus())) {
                    completed = completed.add(h);
                }
            }
        }
        return new BigDecimal[]{total.setScale(2, RoundingMode.HALF_UP), completed.setScale(2, RoundingMode.HALF_UP)};
    }

    public static int completedCount(List<BizTask> tasks) {
        if (tasks == null) {
            return 0;
        }
        return (int) tasks.stream().filter(t -> "DONE".equals(t.getStatus())).count();
    }
}