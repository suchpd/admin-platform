package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.task.domain.BizWeightConfig;
import com.company.admin.task.dto.WeightDto;
import com.company.admin.task.mapper.BizWeightConfigMapper;
import com.company.admin.task.service.PriorityConfigService;
import com.company.admin.task.service.WeightConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 权重配置服务实现。
 */
@Service
@RequiredArgsConstructor
public class WeightConfigServiceImpl implements WeightConfigService {

    private final BizWeightConfigMapper weightConfigMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public Map<String, List<WeightDto.WeightConfigItem>> groupedList() {
        Map<String, List<WeightDto.WeightConfigItem>> map = new LinkedHashMap<>();
        for (WeightDto.WeightConfigItem item : list(null)) {
            map.computeIfAbsent(item.getConfigType(), k -> new ArrayList<>()).add(item);
        }
        return map;
    }

    @Override
    public List<WeightDto.WeightConfigItem> list(String configType) {
        List<BizWeightConfig> list = weightConfigMapper.selectList(new LambdaQueryWrapper<BizWeightConfig>()
                .eq(StringUtils.hasText(configType), BizWeightConfig::getConfigType, configType)
                .orderByAsc(BizWeightConfig::getConfigType)
                .orderByAsc(BizWeightConfig::getId));
        return list.stream().map(c -> {
            WeightDto.WeightConfigItem item = new WeightDto.WeightConfigItem();
            item.setId(c.getId());
            item.setConfigType(c.getConfigType());
            item.setConfigKey(c.getConfigKey());
            item.setConfigValue(c.getConfigValue());
            item.setConfigLevel(c.getConfigLevel());
            item.setTargetId(c.getTargetId());
            item.setDescription(c.getDescription());
            return item;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSave(List<WeightDto.WeightConfigItem> items) {
        if (items == null || items.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "配置项不能为空");
        }
        for (WeightDto.WeightConfigItem item : items) {
            if (!StringUtils.hasText(item.getConfigType()) || !StringUtils.hasText(item.getConfigKey())
                    || !StringUtils.hasText(item.getConfigValue())) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置类型/键/值不能为空");
            }
            BigDecimal val;
            try {
                val = new BigDecimal(item.getConfigValue().trim());
            } catch (NumberFormatException e) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置值必须为数字: " + item.getConfigKey());
            }
            if (val.compareTo(BigDecimal.ZERO) < 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置值不能为负数: " + item.getConfigKey());
            }
            if ("PRIORITY_COEFF".equals(item.getConfigType()) && val.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "优先级系数必须大于 0");
            }
            if ("PROGRESS_WEIGHT".equals(item.getConfigType()) && val.compareTo(new BigDecimal("100")) > 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "进度权重占比不能超过 100");
            }
        }
        for (WeightDto.WeightConfigItem item : items) {
            String level = StringUtils.hasText(item.getConfigLevel()) ? item.getConfigLevel() : "GLOBAL";
            long targetId = item.getTargetId() == null ? 0L : item.getTargetId();
            BizWeightConfig exist = null;
            if (item.getId() != null) {
                exist = weightConfigMapper.selectById(item.getId());
            }
            if (exist == null) {
                exist = weightConfigMapper.selectOne(new LambdaQueryWrapper<BizWeightConfig>()
                        .eq(BizWeightConfig::getConfigType, item.getConfigType())
                        .eq(BizWeightConfig::getConfigKey, item.getConfigKey())
                        .eq(BizWeightConfig::getConfigLevel, level)
                        .eq(BizWeightConfig::getTargetId, targetId)
                        .last("LIMIT 1"));
            }
            if (exist != null) {
                BizWeightConfig update = new BizWeightConfig();
                update.setId(exist.getId());
                update.setConfigValue(item.getConfigValue().trim());
                if (item.getDescription() != null) {
                    update.setDescription(item.getDescription());
                }
                weightConfigMapper.updateById(update);
            } else {
                BizWeightConfig add = new BizWeightConfig();
                add.setConfigType(item.getConfigType());
                add.setConfigKey(item.getConfigKey());
                add.setConfigValue(item.getConfigValue().trim());
                add.setConfigLevel(level);
                add.setTargetId(targetId);
                add.setDescription(item.getDescription());
                add.setDelFlag(0);
                weightConfigMapper.insert(add);
            }
        }
        eventPublisher.publishEvent(new PriorityConfigService.WeightConfigChangedEvent());
    }

    /** 校验权重配置是否完整（三个进度占比之和为 100）——供前端保存后自检用 */
    public static boolean sumIsHundred(Map<String, BigDecimal> weights) {
        return Objects.equals(weights.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(new BigDecimal("100")), 0);
    }
}