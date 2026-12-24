package com.company.admin.task.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskComment;
import com.company.admin.task.domain.BizTaskLog;
import com.company.admin.task.domain.BizTaskProgressLog;
import com.company.admin.task.dto.TaskDto;
import com.company.admin.task.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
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

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 任务接口。
 */
@Tag(name = "任务管理")
@RestController
@RequestMapping("/pm/tasks")
@RequiredArgsConstructor
@Validated
public class TaskController {

    private final TaskService taskService;

    @Operation(summary = "任务分页")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/page")
    public R<PageResult<BizTask>> page(@Valid TaskDto.TaskQuery query) {
        return R.ok(taskService.page(query));
    }

    @Operation(summary = "我的待办任务分页")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/my")
    public R<PageResult<BizTask>> my(@Valid TaskDto.TaskQuery query) {
        query.setAssigneeId(LoginHelper.getUserId());
        return R.ok(taskService.page(query));
    }

    @Operation(summary = "甘特图数据")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/gantt")
    public R<List<TaskDto.GanttRow>> gantt(@RequestParam Long projectId) {
        return R.ok(taskService.gantt(projectId));
    }

    @Operation(summary = "下载导入模板")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/import-template")
    public ResponseEntity<byte[]> importTemplate() throws Exception {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("任务导入模板");
            String[] headers = {"标题", "描述", "优先级", "预估工时", "开始日期", "截止日期", "负责人"};
            Row header = sheet.createRow(0);
            CellStyle style = wb.createCellStyle();
            Font font = wb.createFont();
            font.setBold(true);
            style.setFont(font);
            for (int i = 0; i < headers.length; i++) {
                var cell = header.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(style);
                sheet.setColumnWidth(i, 18 * 256);
            }
            Row sample = sheet.createRow(1);
            sample.createCell(0).setCellValue("示例：登录功能开发");
            sample.createCell(1).setCellValue("填写任务描述");
            sample.createCell(2).setCellValue("MEDIUM");
            sample.createCell(3).setCellValue("8");
            sample.createCell(4).setCellValue("2026-01-01");
            sample.createCell(5).setCellValue("2026-01-05");
            sample.createCell(6).setCellValue("");
            wb.write(out);
            String filename = URLEncoder.encode("任务导入模板.xlsx", StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(out.toByteArray());
        }
    }

    @Operation(summary = "任务详情")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}")
    public R<BizTask> detail(@PathVariable Long id) {
        return R.ok(taskService.detail(id));
    }

    @Operation(summary = "新建任务")
    @PreAuthorize("@ss.hasPermi('pm:task:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody TaskDto.TaskSaveReq req) {
        return R.ok(taskService.create(req));
    }

    @Operation(summary = "编辑任务")
    @PreAuthorize("@ss.hasPermi('pm:task:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody TaskDto.TaskSaveReq req) {
        taskService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除任务")
    @PreAuthorize("@ss.hasPermi('pm:task:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        taskService.delete(id);
        return R.ok();
    }

    @Operation(summary = "变更任务状态")
    @PreAuthorize("@ss.hasPermi('pm:task:status')")
    @PutMapping("/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @Valid @RequestBody TaskDto.TaskStatusReq req) {
        taskService.changeStatus(id, req.getStatus());
        return R.ok();
    }

    @Operation(summary = "更新任务进度")
    @PreAuthorize("@ss.hasPermi('pm:task:edit') or @ss.hasPermi('pm:task:batchProgress')")
    @PutMapping("/{id}/progress")
    public R<Void> changeProgress(@PathVariable Long id, @Valid @RequestBody TaskDto.TaskProgressReq req) {
        taskService.changeProgress(id, req.getProgress(), req.getRemark());
        return R.ok();
    }

    @Operation(summary = "指派负责人")
    @PreAuthorize("@ss.hasPermi('pm:task:edit') or @ss.hasPermi('pm:task:batchAssign')")
    @PutMapping("/{id}/assign")
    public R<Void> assign(@PathVariable Long id, @RequestBody TaskDto.TaskAssignReq req) {
        taskService.assign(id, req.getAssigneeId());
        return R.ok();
    }

    @Operation(summary = "批量操作（status/priority/assignee/iteration/delete）")
    @PreAuthorize("@ss.hasPermi('pm:task:edit') or @ss.hasPermi('pm:task:remove') or @ss.hasPermi('pm:task:batchProgress') or @ss.hasPermi('pm:task:batchAssign')")
    @PutMapping("/batch")
    public R<Void> batch(@Valid @RequestBody TaskDto.TaskBatchReq req) {
        taskService.batch(req);
        return R.ok();
    }

    @Operation(summary = "任务评论列表")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/comments")
    public R<List<BizTaskComment>> comments(@PathVariable Long id) {
        return R.ok(taskService.comments(id));
    }

    @Operation(summary = "添加任务评论")
    @PreAuthorize("@ss.hasPermi('pm:task:comment')")
    @PostMapping("/{id}/comments")
    public R<Void> addComment(@PathVariable Long id, @Valid @RequestBody TaskDto.CommentReq req) {
        taskService.addComment(id, req.getContent());
        return R.ok();
    }

    @Operation(summary = "删除评论")
    @PreAuthorize("@ss.hasPermi('pm:task:comment')")
    @DeleteMapping("/comments/{commentId}")
    public R<Void> deleteComment(@PathVariable Long commentId) {
        taskService.deleteComment(commentId);
        return R.ok();
    }

    @Operation(summary = "任务操作日志")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/logs")
    public R<List<BizTaskLog>> logs(@PathVariable Long id) {
        return R.ok(taskService.logs(id));
    }

    @Operation(summary = "任务进度日志")
    @PreAuthorize("@ss.hasPermi('pm:task:list')")
    @GetMapping("/{id}/progress-logs")
    public R<List<BizTaskProgressLog>> progressLogs(@PathVariable Long id) {
        return R.ok(taskService.progressLogs(id));
    }

    @Operation(summary = "Excel 导入任务")
    @PreAuthorize("@ss.hasPermi('pm:task:import')")
    @PostMapping("/import")
    public R<Map<String, Object>> importExcel(@RequestParam("file") MultipartFile file,
                                              @RequestParam Long projectId) {
        return R.ok(taskService.importExcel(file, projectId));
    }
}