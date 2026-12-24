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
 * 试运行反馈。track_status：未处理 / 处理中 / 已完成 / 已上线。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_trial_feedback")
public class BizTrialFeedback extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String feedbackNo;

    private Long projectId;

    private String appName;

    private String menuName;

    private String content;

    /** BUG / REQ */
    private String feedbackType;

    private String reporter;

    private String reportUnit;

    private LocalDateTime reportTime;

    private String handleStatus;

    private String trackStatus;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}