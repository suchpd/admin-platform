package com.company.admin.meeting.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 会议室预约。状态：CONFIRMED / IN_PROGRESS / COMPLETED / CANCELLED。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_meeting_reservation")
public class BizMeetingReservation extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long roomId;

    private Long userId;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private String subject;

    private String attendees;

    private String remark;

    private String status;

    private String cancelledBy;

    private LocalDateTime cancelledAt;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;

    @TableField(exist = false)
    private String roomName;

    @TableField(exist = false)
    private String userName;
}