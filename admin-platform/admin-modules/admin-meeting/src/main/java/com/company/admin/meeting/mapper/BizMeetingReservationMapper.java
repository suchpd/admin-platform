package com.company.admin.meeting.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.meeting.domain.BizMeetingReservation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BizMeetingReservationMapper extends BaseMapper<BizMeetingReservation> {

    @Select("""
            SELECT COUNT(1) FROM biz_meeting_reservation
            WHERE room_id = #{roomId} AND del_flag = 0 AND status IN ('CONFIRMED', 'IN_PROGRESS')
              AND start_time < #{endTime} AND end_time > #{startTime}
              AND (#{excludeId} IS NULL OR id != #{excludeId})
            """)
    long countOverlap(@Param("roomId") Long roomId, @Param("startTime") LocalDateTime startTime,
                      @Param("endTime") LocalDateTime endTime, @Param("excludeId") Long excludeId);

    @Select("""
            SELECT COUNT(1) FROM biz_meeting_reservation
            WHERE room_id = #{roomId} AND del_flag = 0 AND status IN ('CONFIRMED', 'IN_PROGRESS') AND end_time > #{now}
            """)
    long countActiveByRoom(@Param("roomId") Long roomId, @Param("now") LocalDateTime now);
}