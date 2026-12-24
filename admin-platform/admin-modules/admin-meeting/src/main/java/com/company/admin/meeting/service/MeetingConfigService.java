package com.company.admin.meeting.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.meeting.domain.BizMeetingConfig;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.mapper.BizMeetingConfigMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 会议室预约配置服务（内存缓存 + 保存后刷新）。
 */
@Service
@RequiredArgsConstructor
public class MeetingConfigService {

    private final BizMeetingConfigMapper configMapper;

    private volatile Map<String, Integer> cache = defaultCache();

    @PostConstruct
    public void init() {
        reload();
    }

    private static Map<String, Integer> defaultCache() {
        Map<String, Integer> m = new HashMap<>();
        m.put("GRANULARITY_MINUTES", 15);
        m.put("MIN_DURATION_MINUTES", 15);
        m.put("MAX_DURATION_HOURS", 24);
        m.put("BUFFER_MINUTES", 15);
        m.put("MAX_ADVANCE_DAYS", 5);
        m.put("MAX_ACTIVE_RESERVATIONS", 10);
        return m;
    }

    public synchronized void reload() {
        Map<String, Integer> map = defaultCache();
        List<BizMeetingConfig> list = configMapper.selectList(null);
        for (BizMeetingConfig c : list) {
            try {
                if (c.getConfigKey() != null && c.getConfigValue() != null) {
                    map.put(c.getConfigKey(), Integer.parseInt(c.getConfigValue().trim()));
                }
            } catch (NumberFormatException ignored) {
                // 忽略非法值，保留默认
            }
        }
        this.cache = map;
    }

    public int getInt(String key, int defaultValue) {
        Integer v = cache.get(key);
        return v == null ? defaultValue : v;
    }

    public List<BizMeetingConfig> list() {
        return configMapper.selectList(new LambdaQueryWrapper<BizMeetingConfig>().orderByAsc(BizMeetingConfig::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void save(MeetingDto.ConfigSaveReq req) {
        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "配置项不能为空");
        }
        for (MeetingDto.ConfigItem item : req.getItems()) {
            if (!StringUtils.hasText(item.getConfigKey()) || !StringUtils.hasText(item.getConfigValue())) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置键和配置值不能为空");
            }
            int val;
            try {
                val = Integer.parseInt(item.getConfigValue().trim());
            } catch (NumberFormatException e) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置值必须为整数：" + item.getConfigKey());
            }
            if (val < 0) {
                throw new BizException(ResultCode.PARAM_ERROR, "配置值不能为负数：" + item.getConfigKey());
            }
            if ("GRANULARITY_MINUTES".equals(item.getConfigKey())
                    || "MIN_DURATION_MINUTES".equals(item.getConfigKey())
                    || "MAX_DURATION_HOURS".equals(item.getConfigKey())
                    || "MAX_ACTIVE_RESERVATIONS".equals(item.getConfigKey())) {
                if (val <= 0) {
                    throw new BizException(ResultCode.PARAM_ERROR, "配置值必须大于 0：" + item.getConfigKey());
                }
            }
        }
        for (MeetingDto.ConfigItem item : req.getItems()) {
            BizMeetingConfig exist = configMapper.selectOne(new LambdaQueryWrapper<BizMeetingConfig>()
                    .eq(BizMeetingConfig::getConfigKey, item.getConfigKey()).last("LIMIT 1"));
            if (exist != null) {
                BizMeetingConfig update = new BizMeetingConfig();
                update.setId(exist.getId());
                update.setConfigValue(item.getConfigValue().trim());
                configMapper.updateById(update);
            } else {
                BizMeetingConfig add = new BizMeetingConfig();
                add.setConfigKey(item.getConfigKey());
                add.setConfigValue(item.getConfigValue().trim());
                add.setConfigName(item.getConfigName());
                add.setDescription(item.getDescription());
                add.setDelFlag(0);
                configMapper.insert(add);
            }
        }
        reload();
    }
}