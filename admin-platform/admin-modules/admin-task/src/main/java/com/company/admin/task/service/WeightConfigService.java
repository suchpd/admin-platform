package com.company.admin.task.service;

import com.company.admin.task.dto.WeightDto;

import java.util.List;
import java.util.Map;

/**
 * 权重配置服务。
 */
public interface WeightConfigService {

    /** 返回按 configType 分组的列表 */
    Map<String, List<WeightDto.WeightConfigItem>> groupedList();

    List<WeightDto.WeightConfigItem> list(String configType);

    void batchSave(List<WeightDto.WeightConfigItem> items);
}