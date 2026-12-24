package com.company.admin.collab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.collab.domain.BizKnowledgeArticle;
import com.company.admin.collab.domain.BizKnowledgeCategory;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizKnowledgeArticleMapper;
import com.company.admin.collab.mapper.BizKnowledgeCategoryMapper;
import com.company.admin.collab.mapper.CollabRefMapper;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 知识库服务（分类 + 文章）。
 */
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final BizKnowledgeCategoryMapper categoryMapper;
    private final BizKnowledgeArticleMapper articleMapper;
    private final CollabRefMapper refMapper;

    // ==================== 分类 ====================

    public List<BizKnowledgeCategory> categories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<BizKnowledgeCategory>()
                .orderByAsc(BizKnowledgeCategory::getSortOrder).orderByAsc(BizKnowledgeCategory::getId));
    }

    public Long createCategory(CollabDto.CategorySaveReq req) {
        long dup = categoryMapper.selectCount(new LambdaQueryWrapper<BizKnowledgeCategory>()
                .eq(BizKnowledgeCategory::getName, req.getName()));
        if (dup > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "分类名称已存在");
        }
        BizKnowledgeCategory c = new BizKnowledgeCategory();
        c.setName(req.getName());
        c.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        c.setDelFlag(0);
        categoryMapper.insert(c);
        return c.getId();
    }

    public void updateCategory(Long id, CollabDto.CategorySaveReq req) {
        BizKnowledgeCategory exist = categoryMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        BizKnowledgeCategory update = new BizKnowledgeCategory();
        update.setId(id);
        update.setName(req.getName());
        if (req.getSortOrder() != null) {
            update.setSortOrder(req.getSortOrder());
        }
        categoryMapper.updateById(update);
    }

    public void deleteCategory(Long id) {
        BizKnowledgeCategory exist = categoryMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        long articles = articleMapper.selectCount(new LambdaQueryWrapper<BizKnowledgeArticle>()
                .eq(BizKnowledgeArticle::getCategoryId, id));
        if (articles > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "分类下存在文章，不能删除");
        }
        categoryMapper.deleteById(id);
    }

    // ==================== 文章 ====================

    public PageResult<BizKnowledgeArticle> articlePage(CollabDto.KnowledgeQuery query) {
        Page<BizKnowledgeArticle> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizKnowledgeArticle> wrapper = new LambdaQueryWrapper<BizKnowledgeArticle>()
                .eq(query.getCategoryId() != null, BizKnowledgeArticle::getCategoryId, query.getCategoryId())
                .eq(query.getStatus() != null, BizKnowledgeArticle::getStatus, query.getStatus())
                .like(StringUtils.hasText(query.getKeyword()), BizKnowledgeArticle::getTitle, query.getKeyword())
                .orderByDesc(BizKnowledgeArticle::getId);
        IPage<BizKnowledgeArticle> result = articleMapper.selectPage(page, wrapper);
        fill(result.getRecords());
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public BizKnowledgeArticle articleDetail(Long id) {
        BizKnowledgeArticle article = articleMapper.selectById(id);
        BizException.notNull(article, ResultCode.DATA_NOT_EXIST);
        articleMapper.incrementView(id);
        article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + 1);
        fill(List.of(article));
        return article;
    }

    public Long createArticle(CollabDto.ArticleSaveReq req) {
        BizKnowledgeArticle a = new BizKnowledgeArticle();
        a.setCategoryId(req.getCategoryId());
        a.setTitle(req.getTitle());
        a.setContent(req.getContent());
        a.setAuthorId(LoginHelper.getUserId());
        a.setLikeCount(0);
        a.setViewCount(0);
        a.setStatus(req.getStatus() == null ? 0 : req.getStatus());
        a.setDelFlag(0);
        articleMapper.insert(a);
        return a.getId();
    }

    public void updateArticle(Long id, CollabDto.ArticleSaveReq req) {
        BizKnowledgeArticle exist = articleMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        BizKnowledgeArticle update = new BizKnowledgeArticle();
        update.setId(id);
        update.setCategoryId(req.getCategoryId());
        update.setTitle(req.getTitle());
        update.setContent(req.getContent());
        if (req.getStatus() != null) {
            update.setStatus(req.getStatus());
        }
        articleMapper.updateById(update);
    }

    public void deleteArticle(Long id) {
        BizKnowledgeArticle exist = articleMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        articleMapper.deleteById(id);
    }

    public int like(Long id) {
        BizKnowledgeArticle exist = articleMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        articleMapper.incrementLike(id);
        return (exist.getLikeCount() == null ? 0 : exist.getLikeCount()) + 1;
    }

    private void fill(List<BizKnowledgeArticle> list) {
        if (list.isEmpty()) {
            return;
        }
        Map<Long, String> categories = new HashMap<>();
        categories().forEach(c -> categories.put(c.getId(), c.getName()));
        List<Long> authorIds = list.stream().map(BizKnowledgeArticle::getAuthorId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> authors = new HashMap<>();
        if (!authorIds.isEmpty()) {
            for (UserBasic u : refMapper.selectUserBasics(authorIds)) {
                authors.put(u.getUserId(), StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername());
            }
        }
        list.forEach(a -> {
            a.setCategoryName(categories.get(a.getCategoryId()));
            a.setAuthorName(authors.get(a.getAuthorId()));
        });
    }
}