package com.company.admin.collab.controller;

import com.company.admin.collab.domain.BizTrialFeedback;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.service.FeedbackService;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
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
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 试运行反馈接口。
 */
@Tag(name = "试运行反馈")
@RestController
@RequestMapping("/pm/feedbacks")
@RequiredArgsConstructor
@Validated
public class FeedbackController {

    private final FeedbackService feedbackService;

    @Operation(summary = "反馈分页")
    @PreAuthorize("@ss.hasPermi('pm:feedback:list')")
    @GetMapping("/page")
    public R<PageResult<BizTrialFeedback>> page(@Valid CollabDto.FeedbackQuery query) {
        return R.ok(feedbackService.page(query));
    }

    @Operation(summary = "反馈详情")
    @PreAuthorize("@ss.hasPermi('pm:feedback:list')")
    @GetMapping("/{id}")
    public R<BizTrialFeedback> detail(@PathVariable Long id) {
        return R.ok(feedbackService.detail(id));
    }

    @Operation(summary = "新增反馈")
    @PreAuthorize("@ss.hasPermi('pm:feedback:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody CollabDto.FeedbackSaveReq req) {
        return R.ok(feedbackService.create(req));
    }

    @Operation(summary = "编辑反馈")
    @PreAuthorize("@ss.hasPermi('pm:feedback:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CollabDto.FeedbackSaveReq req) {
        feedbackService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除反馈")
    @PreAuthorize("@ss.hasPermi('pm:feedback:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        feedbackService.delete(id);
        return R.ok();
    }

    @Operation(summary = "变更跟踪状态")
    @PreAuthorize("@ss.hasPermi('pm:feedback:handle')")
    @PutMapping("/{id}/track-status")
    public R<Void> trackStatus(@PathVariable Long id, @Valid @RequestBody CollabDto.TrackStatusReq req) {
        feedbackService.updateTrackStatus(id, req.getTrackStatus(), req.getHandleStatus());
        return R.ok();
    }

    @Operation(summary = "导入反馈")
    @PreAuthorize("@ss.hasPermi('pm:feedback:import')")
    @PostMapping("/import")
    public R<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file) {
        return R.ok(feedbackService.importExcel(file));
    }

    @Operation(summary = "导出反馈")
    @PreAuthorize("@ss.hasPermi('pm:feedback:export')")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(CollabDto.FeedbackQuery query) {
        byte[] data = feedbackService.exportExcel(query);
        String filename = URLEncoder.encode("试运行反馈.xlsx", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(data);
    }
}