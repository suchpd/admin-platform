package com.company.admin.meeting.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.meeting.domain.BizMeetingRoom;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BizMeetingRoomMapper extends BaseMapper<BizMeetingRoom> {

    /** 行锁：串行化同一会议室的并发预约校验 */
    @Select("SELECT * FROM biz_meeting_room WHERE id = #{id} AND del_flag = 0 FOR UPDATE")
    BizMeetingRoom selectByIdForUpdate(@Param("id") Long id);
}