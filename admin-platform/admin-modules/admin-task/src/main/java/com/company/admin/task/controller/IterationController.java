package com.company.admin.task.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.task.domain.BizIteration;
import com.company.admin.task.domain.BizIterationProgressSnapshot;
import com.company.admin.task.domain.BizIterationTaskBaseline;
import com.company.admin.task.domain.BizIterationTaskCloseSnapshot;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.dto.IterationDto;
import com.company.admin.task.service.IterationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 迭代接口。
 */
@Tag(name = "迭代管理")
@RestController
@RequestMapping("/pm/iterations")
@RequiredArgsConstructor
@Validated
public class IterationController {

    private final IterationService iterationService;

    private static final String READ_PERM = "@ss.hasPermi('pm:project:list') or @ss.hasPermi('pm:task:list')";

    @Operation(summary = "迭代分页")
    @PreAuthorize(READ_PERM)
    @GetMapping("/page")
    public R<PageResult<BizIteration>> page(@Valid IterationDto.IterationQuery query) {
        return R.ok(iterationService.page(query));
    }

    @Operation(summary = "项目迭代列表")
    @PreAuthorize(READ_PERM)
    @GetMapping("/all")
    public R<List<BizIteration>> all(@RequestParam(required = false) Long projectId,
                                     @RequestParam(required = false) String status) {
        return R.ok(iterationService.listByProject(projectId, status));
    }

    @Operation(summary = "迭代详情")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}")
    public R<BizIteration> detail(@PathVariable Long id) {
        return R.ok(iterationService.detail(id));
    }

    @Operation(summary = "新建迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody IterationDto.IterationSaveReq req) {
        return R.ok(iterationService.create(req));
    }

    @Operation(summary = "编辑迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody IterationDto.IterationSaveReq req) {
        iterationService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        iterationService.delete(id);
        return R.ok();
    }

    @Operation(summary = "创建下一迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:add')")
    @PostMapping("/{id}/next")
    public R<Long> createNext(@PathVariable Long id, @RequestBody IterationDto.IterationSaveReq req) {
        return R.ok(iterationService.createNext(id, req));
    }

    @Operation(summary = "发布迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:publish')")
    @PostMapping("/{id}/publish")
    public R<Long> publish(@PathVariable Long id) {
        return R.ok(iterationService.publish(id));
    }

    @Operation(summary = "结案迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:close')")
    @PostMapping("/{id}/close")
    public R<Void> close(@PathVariable Long id) {
        iterationService.close(id);
        return R.ok();
    }

    @Operation(summary = "撤销发布")
    @PreAuthorize("@ss.hasPermi('pm:iteration:revoke')")
    @PostMapping("/{id}/revoke")
    public R<Void> revoke(@PathVariable Long id) {
        iterationService.revoke(id);
        return R.ok();
    }

    @Operation(summary = "迭代任务列表")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/tasks")
    public R<List<BizTask>> tasks(@PathVariable Long id, @RequestParam(required = false) String scope) {
        return R.ok(iterationService.tasks(id, scope));
    }

    @Operation(summary = "绑定任务到迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @PostMapping("/bind")
    public R<Void> bind(@Valid @RequestBody IterationDto.BindingReq req) {
        iterationService.bind(req);
        return R.ok();
    }

    @Operation(summary = "解除任务迭代绑定")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @DeleteMapping("/unbind/{taskId}")
    public R<Void> unbind(@PathVariable Long taskId) {
        iterationService.unbind(taskId);
        return R.ok();
    }

    @Operation(summary = "从迭代移除任务")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @DeleteMapping("/{id}/tasks/{taskId}")
    public R<Void> removeTask(@PathVariable Long id, @PathVariable Long taskId) {
        iterationService.removeTask(id, taskId);
        return R.ok();
    }

    @Operation(summary = "从来源迭代带入任务")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @PostMapping("/{id}/add-from-iteration")
    public R<Integer> addFromIteration(@PathVariable Long id, @Valid @RequestBody IterationDto.SourceTaskReq req) {
        return R.ok(iterationService.addFromIteration(id, req));
    }

    @Operation(summary = "未完成任务结转到下一迭代")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @PostMapping("/carry-over")
    public R<Integer> carryOver(@Valid @RequestBody IterationDto.CarryOverReq req) {
        return R.ok(iterationService.carryOver(req));
    }

    @Operation(summary = "批量更新计划进度")
    @PreAuthorize("@ss.hasPermi('pm:iteration:bind')")
    @PutMapping("/{id}/progress")
    public R<Void> updateProgress(@PathVariable Long id, @RequestBody IterationDto.ProgressUpdateReq req) {
        iterationService.updateProgress(id, req);
        return R.ok();
    }

    @Operation(summary = "迭代当前指标")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/current")
    public R<IterationDto.IterationMetrics> current(@PathVariable Long id) {
        return R.ok(iterationService.current(id));
    }

    @Operation(summary = "迭代预测指标")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/predicted")
    public R<IterationDto.IterationMetrics> predicted(@PathVariable Long id) {
        return R.ok(iterationService.predicted(id));
    }

    @Operation(summary = "迭代指标")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/metrics")
    public R<IterationDto.IterationMetrics> metrics(@PathVariable Long id) {
        return R.ok(iterationService.metrics(id));
    }

    @Operation(summary = "迭代报告列表（已结案）")
    @PreAuthorize(READ_PERM)
    @GetMapping("/reports")
    public R<List<IterationDto.IterationMetrics>> reports(@RequestParam(required = false) Long projectId) {
        return R.ok(iterationService.reportList(projectId));
    }

    @Operation(summary = "迭代报告详情")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/report")
    public R<IterationDto.ReportDetail> report(@PathVariable Long id) {
        return R.ok(iterationService.reportDetail(id));
    }

    @Operation(summary = "维度快照")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/snapshots")
    public R<List<BizIterationProgressSnapshot>> snapshots(@PathVariable Long id,
                                                           @RequestParam(required = false) String snapshotType,
                                                           @RequestParam(required = false) String dimensionType) {
        return R.ok(iterationService.snapshots(id, snapshotType, dimensionType));
    }

    @Operation(summary = "迭代基线任务")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/baseline")
    public R<List<BizIterationTaskBaseline>> baseline(@PathVariable Long id) {
        return R.ok(iterationService.baseline(id));
    }

    @Operation(summary = "迭代结案快照任务")
    @PreAuthorize(READ_PERM)
    @GetMapping("/{id}/close-snapshot")
    public R<List<BizIterationTaskCloseSnapshot>> closeSnapshot(@PathVariable Long id) {
        return R.ok(iterationService.closeSnapshot(id));
    }

    @Operation(summary = "导出迭代报告 Excel")
    @PreAuthorize("@ss.hasPermi('pm:iteration:reportExport') or @ss.hasPermi('pm:project:list')")
    @GetMapping("/{id}/report/export")
    public ResponseEntity<byte[]> export(@PathVariable Long id) {
        byte[] data = iterationService.exportReport(id);
        String filename = URLEncoder.encode("迭代报告_" + id + ".xlsx", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }
}