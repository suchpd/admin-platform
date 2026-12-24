package com.company.admin.meeting.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.meeting.domain.BizMeetingConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BizMeetingConfigMapper extends BaseMapper<BizMeetingConfig> {

    @Select("SELECT nickname FROM sys_user WHERE user_id = #{userId} LIMIT 1")
    String selectNickname(@Param("userId") Long userId);
}