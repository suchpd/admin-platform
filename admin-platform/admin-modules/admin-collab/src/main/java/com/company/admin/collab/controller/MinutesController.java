package com.company.admin.collab.controller;

import com.company.admin.collab.domain.BizMeetingMinutes;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.service.MinutesService;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 会议纪要接口。
 */
@Tag(name = "会议纪要")
@RestController
@RequestMapping("/pm/minutes")
@RequiredArgsConstructor
@Validated
public class MinutesController {

    private final MinutesService minutesService;

    @Operation(summary = "纪要分页")
    @PreAuthorize("@ss.hasPermi('pm:report:minutes:list')")
    @GetMapping("/page")
    public R<PageResult<BizMeetingMinutes>> page(@Valid CollabDto.MinutesQuery query) {
        return R.ok(minutesService.page(query));
    }

    @Operation(summary = "纪要详情")
    @PreAuthorize("@ss.hasPermi('pm:report:minutes:list')")
    @GetMapping("/{id}")
    public R<BizMeetingMinutes> detail(@PathVariable Long id) {
        return R.ok(minutesService.detail(id));
    }

    @Operation(summary = "新增纪要")
    @PreAuthorize("@ss.hasPermi('pm:report:minutes:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody CollabDto.MinutesSaveReq req) {
        return R.ok(minutesService.create(req));
    }

    @Operation(summary = "编辑纪要")
    @PreAuthorize("@ss.hasPermi('pm:report:minutes:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CollabDto.MinutesSaveReq req) {
        minutesService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除纪要")
    @PreAuthorize("@ss.hasPermi('pm:report:minutes:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        minutesService.delete(id);
        return R.ok();
    }
}