package com.company.admin.collab.controller;

import com.company.admin.collab.domain.BizKnowledgeArticle;
import com.company.admin.collab.domain.BizKnowledgeCategory;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.service.KnowledgeService;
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

import java.util.List;

/**
 * 知识库接口。
 */
@Tag(name = "知识库")
@RestController
@RequestMapping("/pm/knowledge")
@RequiredArgsConstructor
@Validated
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @Operation(summary = "分类列表")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:list')")
    @GetMapping("/categories")
    public R<List<BizKnowledgeCategory>> categories() {
        return R.ok(knowledgeService.categories());
    }

    @Operation(summary = "新增分类")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:add')")
    @PostMapping("/categories")
    public R<Long> createCategory(@Valid @RequestBody CollabDto.CategorySaveReq req) {
        return R.ok(knowledgeService.createCategory(req));
    }

    @Operation(summary = "编辑分类")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:edit')")
    @PutMapping("/categories/{id}")
    public R<Void> updateCategory(@PathVariable Long id, @Valid @RequestBody CollabDto.CategorySaveReq req) {
        knowledgeService.updateCategory(id, req);
        return R.ok();
    }

    @Operation(summary = "删除分类")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:remove')")
    @DeleteMapping("/categories/{id}")
    public R<Void> deleteCategory(@PathVariable Long id) {
        knowledgeService.deleteCategory(id);
        return R.ok();
    }

    @Operation(summary = "文章分页")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:list')")
    @GetMapping("/articles/page")
    public R<PageResult<BizKnowledgeArticle>> articlePage(@Valid CollabDto.KnowledgeQuery query) {
        return R.ok(knowledgeService.articlePage(query));
    }

    @Operation(summary = "文章详情（浏览数+1）")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:list')")
    @GetMapping("/articles/{id}")
    public R<BizKnowledgeArticle> articleDetail(@PathVariable Long id) {
        return R.ok(knowledgeService.articleDetail(id));
    }

    @Operation(summary = "新增文章")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:add')")
    @PostMapping("/articles")
    public R<Long> createArticle(@Valid @RequestBody CollabDto.ArticleSaveReq req) {
        return R.ok(knowledgeService.createArticle(req));
    }

    @Operation(summary = "编辑文章")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:edit')")
    @PutMapping("/articles/{id}")
    public R<Void> updateArticle(@PathVariable Long id, @Valid @RequestBody CollabDto.ArticleSaveReq req) {
        knowledgeService.updateArticle(id, req);
        return R.ok();
    }

    @Operation(summary = "删除文章")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:remove')")
    @DeleteMapping("/articles/{id}")
    public R<Void> deleteArticle(@PathVariable Long id) {
        knowledgeService.deleteArticle(id);
        return R.ok();
    }

    @Operation(summary = "点赞文章")
    @PreAuthorize("@ss.hasPermi('pm:knowledge:list')")
    @PostMapping("/articles/{id}/like")
    public R<Integer> like(@PathVariable Long id) {
        return R.ok(knowledgeService.like(id));
    }
}