package com.company.admin.collab.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 文档。status：0草稿 1已发布 2已归档；review_status：PENDING/APPROVED/REJECTED。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_document")
public class BizDocument extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private Long projectId;

    private String category;

    private String filePath;

    private Long fileSize;

    private String fileType;

    private String storageType;

    private String securityLevel;

    private Integer currentVersion;

    private Long uploaderId;

    private Integer status;

    private String reviewStatus;

    private String reviewComment;

    private Long reviewerId;

    private LocalDateTime reviewedAt;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}