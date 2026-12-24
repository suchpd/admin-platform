package com.company.admin.meeting.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalTime;

/**
 * 会议室。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_meeting_room")
public class BizMeetingRoom extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Integer capacity;

    private String building;

    private String floor;

    private LocalTime openStart;

    private LocalTime openEnd;

    private String equipments;

    /** ACTIVE / INACTIVE */
    private String status;

    private String description;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}