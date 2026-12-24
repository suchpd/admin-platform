package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 知识库分类。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_knowledge_category")
public class BizKnowledgeCategory extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Integer sortOrder;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}