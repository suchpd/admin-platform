package com.company.admin.collab.controller;

import com.company.admin.collab.domain.BizDocument;
import com.company.admin.collab.domain.BizDocumentChangeNotice;
import com.company.admin.collab.domain.BizDocumentVersion;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.service.DocumentService;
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
import java.util.List;

/**
 * 文档管理接口。
 */
@Tag(name = "文档管理")
@RestController
@RequestMapping("/pm/documents")
@RequiredArgsConstructor
@Validated
public class DocumentController {

    private final DocumentService documentService;

    @Operation(summary = "文档分页")
    @PreAuthorize("@ss.hasPermi('pm:document:list')")
    @GetMapping("/page")
    public R<PageResult<BizDocument>> page(@Valid CollabDto.DocumentQuery query) {
        return R.ok(documentService.page(query));
    }

    @Operation(summary = "文档详情")
    @PreAuthorize("@ss.hasPermi('pm:document:list')")
    @GetMapping("/{id}")
    public R<BizDocument> detail(@PathVariable Long id) {
        return R.ok(documentService.detail(id));
    }

    @Operation(summary = "新建文档（仅元数据）")
    @PreAuthorize("@ss.hasPermi('pm:document:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody CollabDto.DocumentSaveReq req) {
        return R.ok(documentService.createMeta(req));
    }

    @Operation(summary = "编辑文档元数据")
    @PreAuthorize("@ss.hasPermi('pm:document:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody CollabDto.DocumentSaveReq req) {
        documentService.updateMeta(id, req);
        return R.ok();
    }

    @Operation(summary = "删除文档")
    @PreAuthorize("@ss.hasPermi('pm:document:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        documentService.delete(id);
        return R.ok();
    }

    @Operation(summary = "上传新版本")
    @PreAuthorize("@ss.hasPermi('pm:document:upload')")
    @PostMapping("/{id}/versions")
    public R<BizDocumentVersion> uploadVersion(@PathVariable Long id,
                                               @RequestParam("file") MultipartFile file,
                                               @RequestParam(value = "note", required = false) String note) {
        return R.ok(documentService.uploadVersion(id, file, note));
    }

    @Operation(summary = "版本列表")
    @PreAuthorize("@ss.hasPermi('pm:document:list')")
    @GetMapping("/{id}/versions")
    public R<List<BizDocumentVersion>> versions(@PathVariable Long id) {
        return R.ok(documentService.versions(id));
    }

    @Operation(summary = "恢复历史版本")
    @PreAuthorize("@ss.hasPermi('pm:document:restore')")
    @PostMapping("/{id}/versions/{versionId}/restore")
    public R<BizDocumentVersion> restore(@PathVariable Long id, @PathVariable Long versionId) {
        return R.ok(documentService.restoreVersion(id, versionId));
    }

    @Operation(summary = "下载文档（不传 version 为当前版本）")
    @PreAuthorize("@ss.hasPermi('pm:document:download') or @ss.hasPermi('pm:document:list')")
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id,
                                           @RequestParam(required = false) Integer version) {
        DocumentService.FileDownload file = documentService.download(id, version);
        String filename = URLEncoder.encode(file.filename(), StandardCharsets.UTF_8).replace("+", "%20");
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + filename);
        try {
            MediaType mt = MediaType.parseMediaType(file.contentType());
            builder.contentType(mt);
        } catch (Exception e) {
            builder.contentType(MediaType.APPLICATION_OCTET_STREAM);
        }
        return builder.body(file.data());
    }

    @Operation(summary = "发布文档")
    @PreAuthorize("@ss.hasPermi('pm:document:edit')")
    @PutMapping("/{id}/publish")
    public R<Void> publish(@PathVariable Long id) {
        documentService.publish(id);
        return R.ok();
    }

    @Operation(summary = "归档文档")
    @PreAuthorize("@ss.hasPermi('pm:document:edit')")
    @PutMapping("/{id}/archive")
    public R<Void> archive(@PathVariable Long id) {
        documentService.archive(id);
        return R.ok();
    }

    @Operation(summary = "审核文档")
    @PreAuthorize("@ss.hasPermi('pm:document:review')")
    @PutMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id, @Valid @RequestBody CollabDto.ReviewReq req) {
        documentService.review(id, req);
        return R.ok();
    }

    @Operation(summary = "我的文档变更通知")
    @PreAuthorize("@ss.hasPermi('pm:document:list')")
    @GetMapping("/notices")
    public R<List<BizDocumentChangeNotice>> notices(@RequestParam(required = false) Long id) {
        return R.ok(documentService.notices(id));
    }

    @Operation(summary = "标记文档变更通知已读")
    @PreAuthorize("@ss.hasPermi('pm:document:list')")
    @PutMapping("/{id}/notices/read")
    public R<Void> markRead(@PathVariable Long id) {
        documentService.markNoticesRead(id);
        return R.ok();
    }
}