package com.company.admin.task.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.task.domain.BizWeightConfig;
import com.company.admin.task.mapper.BizWeightConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 权重配置内存缓存：启动加载，配置变更事件触发热刷新。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PriorityConfigService {

    private final BizWeightConfigMapper weightConfigMapper;

    private volatile Map<String, BigDecimal> coeffs = defaultCoeffs();
    private volatile BigDecimal baseHours = new BigDecimal("0.50");
    private volatile BigDecimal hoursPercent = new BigDecimal("60");
    private volatile BigDecimal countPercent = new BigDecimal("25");
    private volatile BigDecimal weightPercent = new BigDecimal("15");

    public static class WeightConfigChangedEvent {
    }

    @PostConstruct
    public void init() {
        reload();
    }

    @EventListener
    public void onConfigChanged(WeightConfigChangedEvent event) {
        reload();
    }

    public synchronized void reload() {
        List<BizWeightConfig> list = weightConfigMapper.selectList(new LambdaQueryWrapper<BizWeightConfig>()
                .eq(BizWeightConfig::getConfigLevel, "GLOBAL"));
        Map<String, BigDecimal> newCoeffs = defaultCoeffs();
        BigDecimal newBase = baseHours;
        BigDecimal h = hoursPercent;
        BigDecimal c = countPercent;
        BigDecimal w = weightPercent;
        for (BizWeightConfig cfg : list) {
            try {
                BigDecimal val = new BigDecimal(cfg.getConfigValue().trim());
                if ("PRIORITY_COEFF".equals(cfg.getConfigType()) && cfg.getConfigKey() != null) {
                    newCoeffs.put(cfg.getConfigKey(), val);
                } else if ("PROGRESS_CALC".equals(cfg.getConfigType()) && "BASE_HOURS".equals(cfg.getConfigKey())) {
                    newBase = val;
                } else if ("PROGRESS_WEIGHT".equals(cfg.getConfigType())) {
                    if ("ESTIMATED_HOURS_PERCENT".equals(cfg.getConfigKey())) {
                        h = val;
                    } else if ("TASK_COUNT_PERCENT".equals(cfg.getConfigKey())) {
                        c = val;
                    } else if ("WEIGHT_PERCENT".equals(cfg.getConfigKey())) {
                        w = val;
                    }
                }
            } catch (Exception e) {
                log.warn("忽略非法权重配置: {}={}", cfg.getConfigKey(), cfg.getConfigValue());
            }
        }
        this.coeffs = newCoeffs;
        this.baseHours = newBase;
        this.hoursPercent = h;
        this.countPercent = c;
        this.weightPercent = w;
    }

    private static Map<String, BigDecimal> defaultCoeffs() {
        Map<String, BigDecimal> map = new HashMap<>();
        map.put("URGENT", new BigDecimal("1.50"));
        map.put("HIGH", new BigDecimal("1.20"));
        map.put("MEDIUM", new BigDecimal("1.00"));
        map.put("LOW", new BigDecimal("0.70"));
        return map;
    }

    public BigDecimal coeff(String priority) {
        if (priority == null) {
            return new BigDecimal("1.00");
        }
        return coeffs.getOrDefault(priority, new BigDecimal("1.00"));
    }

    public BigDecimal getBaseHours() {
        return baseHours;
    }

    public BigDecimal getHoursPercent() {
        return hoursPercent;
    }

    public BigDecimal getCountPercent() {
        return countPercent;
    }

    public BigDecimal getWeightPercent() {
        return weightPercent;
    }

    public static BigDecimal nvl(BigDecimal v) {
        return Objects.requireNonNullElse(v, BigDecimal.ZERO);
    }
}