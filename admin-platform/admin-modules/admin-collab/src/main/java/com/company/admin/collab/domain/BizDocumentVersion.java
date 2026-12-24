package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文档版本。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_document_version")
public class BizDocumentVersion extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    private Integer version;

    private String note;

    private String filePath;

    private Long fileSize;

    private String fileType;

    private String storageType;

    private Long uploaderId;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}