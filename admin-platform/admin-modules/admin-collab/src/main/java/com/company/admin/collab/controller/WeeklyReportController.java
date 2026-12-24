package com.company.admin.collab.controller;

import com.company.admin.collab.domain.BizWeeklyReport;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.service.WeeklyReportService;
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
 * 周报接口。
 */
@Tag(name = "周报管理")
@RestController
@RequestMapping("/pm/weekly-reports")
@RequiredArgsConstructor
@Validated
public class WeeklyReportController {

    private final WeeklyReportService weeklyReportService;

    @Operation(summary = "周报分页")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:list')")
    @GetMapping("/page")
    public R<PageResult<BizWeeklyReport>> page(@Valid CollabDto.WeeklyQuery query) {
        return R.ok(weeklyReportService.page(query));
    }

    @Operation(summary = "周报详情")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:list')")
    @GetMapping("/{id}")
    public R<BizWeeklyReport> detail(@PathVariable Long id) {
        return R.ok(weeklyReportService.detail(id));
    }

    @Operation(summary = "新建周报")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody CollabDto.WeeklySaveReq req) {
        return R.ok(weeklyReportService.create(req));
    }

    @Operation(summary = "编辑周报")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CollabDto.WeeklySaveReq req) {
        weeklyReportService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除周报")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        weeklyReportService.delete(id);
        return R.ok();
    }

    @Operation(summary = "提交周报")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:edit') or @ss.hasPermi('pm:report:weekly:add')")
    @PutMapping("/{id}/submit")
    public R<Void> submit(@PathVariable Long id) {
        weeklyReportService.submit(id);
        return R.ok();
    }

    @Operation(summary = "审批周报")
    @PreAuthorize("@ss.hasPermi('pm:report:weekly:approve')")
    @PutMapping("/{id}/approve")
    public R<Void> approve(@PathVariable Long id, @Valid @RequestBody CollabDto.ApproveReq req) {
        weeklyReportService.approve(id, req);
        return R.ok();
    }
}