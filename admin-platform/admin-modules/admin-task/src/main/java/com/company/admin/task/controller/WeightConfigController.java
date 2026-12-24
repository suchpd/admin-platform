package com.company.admin.task.controller;

import com.company.admin.common.core.R;
import com.company.admin.task.dto.WeightDto;
import com.company.admin.task.service.WeightConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 权重配置接口。
 */
@Tag(name = "权重配置")
@RestController
@RequestMapping("/pm/weight-configs")
@RequiredArgsConstructor
public class WeightConfigController {

    private final WeightConfigService weightConfigService;

    @Operation(summary = "全部配置（按类型分组）")
    @PreAuthorize("@ss.hasPermi('pm:weight:list')")
    @GetMapping
    public R<Map<String, List<WeightDto.WeightConfigItem>>> list() {
        return R.ok(weightConfigService.groupedList());
    }

    @Operation(summary = "按类型查询配置")
    @PreAuthorize("@ss.hasPermi('pm:weight:list')")
    @GetMapping("/list")
    public R<List<WeightDto.WeightConfigItem>> listByType(@RequestParam(required = false) String configType) {
        return R.ok(weightConfigService.list(configType));
    }

    @Operation(summary = "批量保存配置")
    @PreAuthorize("@ss.hasPermi('pm:weight:edit')")
    @PutMapping
    public R<Void> batchSave(@RequestBody List<WeightDto.WeightConfigItem> items) {
        weightConfigService.batchSave(items);
        return R.ok();
    }
}