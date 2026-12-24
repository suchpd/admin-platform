package com.company.admin.meeting.controller;

import com.company.admin.common.core.R;
import com.company.admin.meeting.domain.BizMeetingConfig;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.service.MeetingConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 会议室预约配置接口。
 */
@Tag(name = "预约配置")
@RestController
@RequestMapping("/pm/meeting/config")
@RequiredArgsConstructor
public class MeetingConfigController {

    private final MeetingConfigService configService;

    @Operation(summary = "配置列表")
    @PreAuthorize("@ss.hasPermi('pm:meeting:config:view')")
    @GetMapping
    public R<List<BizMeetingConfig>> list() {
        return R.ok(configService.list());
    }

    @Operation(summary = "批量保存配置")
    @PreAuthorize("@ss.hasPermi('pm:meeting:config:edit')")
    @PutMapping
    public R<Void> save(@RequestBody MeetingDto.ConfigSaveReq req) {
        configService.save(req);
        return R.ok();
    }
}