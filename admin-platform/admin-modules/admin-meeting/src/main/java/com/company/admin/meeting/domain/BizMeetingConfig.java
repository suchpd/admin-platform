package com.company.admin.meeting.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.company.admin.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会议室预约配置。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("biz_meeting_config")
public class BizMeetingConfig extends BaseEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configKey;

    private String configValue;

    private String configName;

    private String description;

    @TableLogic(value = "0", delval = "2")
    private Integer delFlag;
}