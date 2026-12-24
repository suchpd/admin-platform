package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档变更通知。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_document_change_notice")
public class BizDocumentChangeNotice extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    private Integer version;

    private Long userId;

    private Integer isRead;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}