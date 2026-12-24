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
 * 会议纪要。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_meeting_minutes")
public class BizMeetingMinutes extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String title;

    private LocalDateTime meetingTime;

    private String location;

    private String attendees;

    private String content;

    private String decisions;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}