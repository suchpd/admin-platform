package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库文章。status：0草稿 1已发布。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_knowledge_article")
public class BizKnowledgeArticle extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long categoryId;

    private String title;

    private String content;

    private Long authorId;

    private Integer likeCount;

    private Integer viewCount;

    private Integer status;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String categoryName;

    @TableField(exist = false)
    private String authorName;
}