package com.company.admin.meeting.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.meeting.domain.BizMeetingReservation;
import com.company.admin.meeting.domain.BizMeetingRoom;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.mapper.BizMeetingConfigMapper;
import com.company.admin.meeting.mapper.BizMeetingReservationMapper;
import com.company.admin.meeting.mapper.BizMeetingRoomMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 会议室预约服务：9 条校验 + 会议室行锁防并发。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeetingReservationService {

    private final BizMeetingReservationMapper reservationMapper;
    private final BizMeetingRoomMapper roomMapper;
    private final BizMeetingConfigMapper configMapperHelper;
    private final MeetingConfigService configService;

    public PageResult<BizMeetingReservation> page(MeetingDto.ReservationQuery query) {
        Page<BizMeetingReservation> page = new Page<>(query.getPageNum(), query.getPageSize());
        Long userIdFilter = Boolean.TRUE.equals(query.getOnlyMine()) ? LoginHelper.getUserId() : query.getUserId();
        LambdaQueryWrapper<BizMeetingReservation> wrapper = new LambdaQueryWrapper<BizMeetingReservation>()
                .eq(query.getRoomId() != null, BizMeetingReservation::getRoomId, query.getRoomId())
                .eq(userIdFilter != null, BizMeetingReservation::getUserId, userIdFilter)
                .eq(StringUtils.hasText(query.getStatus()), BizMeetingReservation::getStatus, query.getStatus())
                .like(StringUtils.hasText(query.getKeyword()), BizMeetingReservation::getSubject, query.getKeyword())
                .ge(query.getDateFrom() != null, BizMeetingReservation::getStartTime,
                        query.getDateFrom() == null ? null : query.getDateFrom().atStartOfDay())
                .lt(query.getDateTo() != null, BizMeetingReservation::getStartTime,
                        query.getDateTo() == null ? null : query.getDateTo().plusDays(1).atStartOfDay())
                .orderByDesc(BizMeetingReservation::getStartTime);
        IPage<BizMeetingReservation> result = reservationMapper.selectPage(page, wrapper);
        fill(result.getRecords());
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public BizMeetingReservation detail(Long id) {
        BizMeetingReservation r = reservationMapper.selectById(id);
        BizException.notNull(r, ResultCode.DATA_NOT_EXIST);
        fill(List.of(r));
        return r;
    }

    public List<BizMeetingReservation> schedule(Long roomId, LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<BizMeetingReservation> list = reservationMapper.selectList(new LambdaQueryWrapper<BizMeetingReservation>()
                .eq(BizMeetingReservation::getRoomId, roomId)
                .in(BizMeetingReservation::getStatus, List.of("CONFIRMED", "IN_PROGRESS", "COMPLETED"))
                .ge(BizMeetingReservation::getStartTime, day.atStartOfDay())
                .lt(BizMeetingReservation::getEndTime, day.plusDays(1).atStartOfDay())
                .orderByAsc(BizMeetingReservation::getStartTime));
        fill(list);
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(MeetingDto.ReservationSaveReq req) {
        // 行锁锁定会议室，串行化并发预约
        BizMeetingRoom room = roomMapper.selectByIdForUpdate(req.getRoomId());
        BizException.notNull(room, ResultCode.DATA_NOT_EXIST);
        Long userId = LoginHelper.getUserId();
        LocalDateTime now = LocalDateTime.now();
        validate(room, req, now, null, userId, true);
        BizMeetingReservation r = new BizMeetingReservation();
        r.setRoomId(req.getRoomId());
        r.setUserId(userId);
        r.setStartTime(req.getStartTime());
        r.setEndTime(req.getEndTime());
        r.setSubject(req.getSubject());
        r.setAttendees(req.getAttendees());
        r.setRemark(req.getRemark());
        r.setStatus("CONFIRMED");
        r.setDelFlag(0);
        reservationMapper.insert(r);
        return r.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, MeetingDto.ReservationSaveReq req) {
        BizMeetingReservation exist = reservationMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (!"CONFIRMED".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅待开始的预约可以修改");
        }
        Long current = LoginHelper.getUserId();
        if (!Objects.equals(exist.getUserId(), current) && !LoginHelper.isAdmin()) {
            throw new BizException(ResultCode.DATA_SCOPE_DENIED, "仅预约人可以修改预约");
        }
        BizMeetingRoom room = roomMapper.selectByIdForUpdate(req.getRoomId());
        BizException.notNull(room, ResultCode.DATA_NOT_EXIST);
        validate(room, req, LocalDateTime.now(), id, exist.getUserId(), false);
        BizMeetingReservation update = new BizMeetingReservation();
        update.setId(id);
        update.setRoomId(req.getRoomId());
        update.setStartTime(req.getStartTime());
        update.setEndTime(req.getEndTime());
        update.setSubject(req.getSubject());
        update.setAttendees(req.getAttendees());
        update.setRemark(req.getRemark());
        reservationMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id) {
        BizMeetingReservation exist = reservationMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (!"CONFIRMED".equals(exist.getStatus()) && !"IN_PROGRESS".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅待开始或进行中的预约可以取消");
        }
        Long current = LoginHelper.getUserId();
        if (!Objects.equals(exist.getUserId(), current) && !LoginHelper.isAdmin()) {
            throw new BizException(ResultCode.DATA_SCOPE_DENIED, "仅预约人可以取消预约");
        }
        if (LoginHelper.isAdmin() && !Objects.equals(exist.getUserId(), current)) {
            // 管理员代取消：不改变预约人，仅记录取消操作人
        }
        BizMeetingReservation update = new BizMeetingReservation();
        update.setId(id);
        update.setStatus("CANCELLED");
        update.setCancelledBy(LoginHelper.getUsername());
        update.setCancelledAt(LocalDateTime.now());
        reservationMapper.updateById(update);
    }

    /**
     * 定时任务：每分钟同步预约状态。
     * CONFIRMED 且已开始 → IN_PROGRESS；CONFIRMED/IN_PROGRESS 且已结束 → COMPLETED。
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncStatus() {
        LocalDateTime now = LocalDateTime.now();
        List<BizMeetingReservation> confirmed = reservationMapper.selectList(new LambdaQueryWrapper<BizMeetingReservation>()
                .eq(BizMeetingReservation::getStatus, "CONFIRMED"));
        for (BizMeetingReservation r : confirmed) {
            if (r.getEndTime() != null && !r.getEndTime().isAfter(now)) {
                updateStatus(r.getId(), "COMPLETED");
            } else if (r.getStartTime() != null && !r.getStartTime().isAfter(now)) {
                updateStatus(r.getId(), "IN_PROGRESS");
            }
        }
        List<BizMeetingReservation> ongoing = reservationMapper.selectList(new LambdaQueryWrapper<BizMeetingReservation>()
                .eq(BizMeetingReservation::getStatus, "IN_PROGRESS"));
        for (BizMeetingReservation r : ongoing) {
            if (r.getEndTime() != null && !r.getEndTime().isAfter(now)) {
                updateStatus(r.getId(), "COMPLETED");
            }
        }
    }

    private void updateStatus(Long id, String status) {
        BizMeetingReservation update = new BizMeetingReservation();
        update.setId(id);
        update.setStatus(status);
        reservationMapper.updateById(update);
    }

    // ==================== 9 条校验 ====================

    private void validate(BizMeetingRoom room, MeetingDto.ReservationSaveReq req, LocalDateTime now,
                          Long excludeId, Long userId, boolean checkActiveCount) {
        // 1. 会议室启用
        if (!"ACTIVE".equals(room.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "会议室已停用，不可预约");
        }
        LocalDateTime start = req.getStartTime();
        LocalDateTime end = req.getEndTime();
        // 2. 开始早于结束
        if (!start.isBefore(end)) {
            throw new BizException(ResultCode.PARAM_ERROR, "结束时间必须晚于开始时间");
        }
        int granularity = configService.getInt("GRANULARITY_MINUTES", 15);
        int minDuration = configService.getInt("MIN_DURATION_MINUTES", 15);
        int maxDurationHours = configService.getInt("MAX_DURATION_HOURS", 24);
        int buffer = configService.getInt("BUFFER_MINUTES", 15);
        int maxAdvanceDays = configService.getInt("MAX_ADVANCE_DAYS", 5);
        int maxActive = configService.getInt("MAX_ACTIVE_RESERVATIONS", 10);

        // 3. 时间粒度：分钟数为粒度整数倍且秒/纳秒为 0
        if (start.getSecond() != 0 || start.getNano() != 0 || end.getSecond() != 0 || end.getNano() != 0
                || start.getMinute() % granularity != 0 || end.getMinute() % granularity != 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "预约时间必须为 " + granularity + " 分钟的整数倍且秒为 0");
        }
        // 4. 最短时长
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < minDuration) {
            throw new BizException(ResultCode.PARAM_ERROR, "预约时长不能少于 " + minDuration + " 分钟");
        }
        // 5. 最长时长
        if (minutes > maxDurationHours * 60L) {
            throw new BizException(ResultCode.PARAM_ERROR, "预约时长不能超过 " + maxDurationHours + " 小时");
        }
        // 6. 提前预约缓冲：开始时间 > 当前时间 + 缓冲
        if (!start.isAfter(now.plusMinutes(buffer))) {
            throw new BizException(ResultCode.PARAM_ERROR, "开始时间必须晚于当前时间 " + buffer + " 分钟");
        }
        // 7. 最大提前预约天数
        LocalDate today = now.toLocalDate();
        if (start.toLocalDate().isAfter(today.plusDays(maxAdvanceDays))) {
            throw new BizException(ResultCode.PARAM_ERROR, "最多可提前 " + maxAdvanceDays + " 天预约");
        }
        // 8. 必须在同一自然日且位于会议室开放时段内
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BizException(ResultCode.PARAM_ERROR, "预约必须为同一天内的连续时段");
        }
        LocalTime openStart = room.getOpenStart() == null ? LocalTime.of(8, 0) : room.getOpenStart();
        LocalTime openEnd = room.getOpenEnd() == null ? LocalTime.of(23, 0) : room.getOpenEnd();
        if (start.toLocalTime().isBefore(openStart) || end.toLocalTime().isAfter(openEnd)
                || (end.toLocalTime().equals(LocalTime.MIDNIGHT) && !openEnd.equals(LocalTime.MIDNIGHT))) {
            throw new BizException(ResultCode.PARAM_ERROR, "预约时间必须在会议室开放时段 "
                    + openStart.truncatedTo(ChronoUnit.MINUTES) + " ~ " + openEnd.truncatedTo(ChronoUnit.MINUTES) + " 内");
        }
        // 9. 时间段冲突（同一会议室 CONFIRMED + IN_PROGRESS 不能重叠）
        long overlap = reservationMapper.countOverlap(room.getId(), start, end, excludeId);
        if (overlap > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该时间段已被预约，请选择其他时间");
        }
        // 10. 单个用户活跃预约数限制
        if (checkActiveCount) {
            long active = reservationMapper.selectCount(new LambdaQueryWrapper<BizMeetingReservation>()
                    .eq(BizMeetingReservation::getUserId, userId)
                    .in(BizMeetingReservation::getStatus, List.of("CONFIRMED", "IN_PROGRESS"))
                    .gt(BizMeetingReservation::getEndTime, now));
            if (active >= maxActive) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "最多同时保留 " + maxActive + " 个有效预约，请先取消部分预约");
            }
        }
    }

    private void fill(List<BizMeetingReservation> list) {
        if (list.isEmpty()) {
            return;
        }
        Map<Long, String> rooms = new HashMap<>();
        roomMapper.selectList(null).forEach(r -> rooms.put(r.getId(), r.getName()));
        Map<Long, String> users = new HashMap<>();
        list.stream().map(BizMeetingReservation::getUserId).filter(Objects::nonNull).distinct().forEach(uid -> {
            String nickname = configMapperHelper.selectNickname(uid);
            users.put(uid, nickname);
        });
        list.forEach(r -> {
            r.setRoomName(rooms.get(r.getRoomId()));
            r.setUserName(users.get(r.getUserId()));
        });
    }
}