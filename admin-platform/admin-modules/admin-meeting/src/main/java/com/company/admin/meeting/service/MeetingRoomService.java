package com.company.admin.meeting.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.meeting.domain.BizMeetingRoom;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.mapper.BizMeetingReservationMapper;
import com.company.admin.meeting.mapper.BizMeetingRoomMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 会议室服务。
 */
@Service
@RequiredArgsConstructor
public class MeetingRoomService {

    private static final LocalTime DEFAULT_OPEN_START = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_OPEN_END = LocalTime.of(23, 0);

    private final BizMeetingRoomMapper roomMapper;
    private final BizMeetingReservationMapper reservationMapper;

    public PageResult<BizMeetingRoom> page(String name, String status, int pageNum, int pageSize) {
        Page<BizMeetingRoom> page = new Page<>(Math.max(1, pageNum), Math.max(1, Math.min(pageSize, 100)));
        IPage<BizMeetingRoom> result = roomMapper.selectPage(page, new LambdaQueryWrapper<BizMeetingRoom>()
                .like(StringUtils.hasText(name), BizMeetingRoom::getName, name)
                .eq(StringUtils.hasText(status), BizMeetingRoom::getStatus, status)
                .orderByAsc(BizMeetingRoom::getId));
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public List<BizMeetingRoom> activeRooms() {
        return roomMapper.selectList(new LambdaQueryWrapper<BizMeetingRoom>()
                .eq(BizMeetingRoom::getStatus, "ACTIVE")
                .orderByAsc(BizMeetingRoom::getId));
    }

    public BizMeetingRoom detail(Long id) {
        BizMeetingRoom room = roomMapper.selectById(id);
        BizException.notNull(room, ResultCode.DATA_NOT_EXIST);
        return room;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(MeetingDto.RoomSaveReq req) {
        checkNameUnique(req.getName(), null);
        BizMeetingRoom room = new BizMeetingRoom();
        apply(room, req);
        room.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "ACTIVE");
        room.setDelFlag(0);
        roomMapper.insert(room);
        return room.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, MeetingDto.RoomSaveReq req) {
        detail(id);
        checkNameUnique(req.getName(), id);
        BizMeetingRoom room = new BizMeetingRoom();
        room.setId(id);
        apply(room, req);
        if (StringUtils.hasText(req.getStatus())) {
            room.setStatus(req.getStatus());
        }
        roomMapper.updateById(room);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        detail(id);
        long active = reservationMapper.countActiveByRoom(id, LocalDateTime.now());
        if (active > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该会议室存在未结束的预约，不能删除");
        }
        roomMapper.deleteById(id);
    }

    private void apply(BizMeetingRoom room, MeetingDto.RoomSaveReq req) {
        LocalTime start = req.getOpenStart() == null ? DEFAULT_OPEN_START : req.getOpenStart();
        LocalTime end = req.getOpenEnd() == null ? DEFAULT_OPEN_END : req.getOpenEnd();
        if (!start.isBefore(end)) {
            throw new BizException(ResultCode.PARAM_ERROR, "开放开始时间必须早于结束时间");
        }
        if (req.getCapacity() != null && req.getCapacity() <= 0) {
            throw new BizException(ResultCode.PARAM_ERROR, "容纳人数必须大于 0");
        }
        room.setName(req.getName());
        room.setCapacity(req.getCapacity());
        room.setBuilding(req.getBuilding());
        room.setFloor(req.getFloor());
        room.setOpenStart(start);
        room.setOpenEnd(end);
        room.setEquipments(req.getEquipments());
        room.setDescription(req.getDescription());
    }

    private void checkNameUnique(String name, Long excludeId) {
        long dup = roomMapper.selectCount(new LambdaQueryWrapper<BizMeetingRoom>()
                .eq(BizMeetingRoom::getName, name)
                .ne(excludeId != null, BizMeetingRoom::getId, excludeId));
        if (dup > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "会议室名称已存在");
        }
    }
}