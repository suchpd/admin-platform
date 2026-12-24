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
 * 站内通知。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_notification")
public class BizNotification extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String title;

    private String content;

    /** SYSTEM / TASK / DOCUMENT / WEEKLY / RESERVATION / MEETING */
    private String type;

    private String bizType;

    private Long bizId;

    private String link;

    private Integer isRead;

    private LocalDateTime readTime;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}