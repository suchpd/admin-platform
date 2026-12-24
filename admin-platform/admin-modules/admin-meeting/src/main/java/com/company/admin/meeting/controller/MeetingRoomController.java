package com.company.admin.meeting.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.meeting.domain.BizMeetingRoom;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.service.MeetingRoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 会议室管理接口。
 */
@Tag(name = "会议室管理")
@RestController
@RequestMapping("/pm/meeting/rooms")
@RequiredArgsConstructor
@Validated
public class MeetingRoomController {

    private final MeetingRoomService roomService;

    @Operation(summary = "会议室分页")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:list')")
    @GetMapping("/page")
    public R<PageResult<BizMeetingRoom>> page(@RequestParam(required = false) String name,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(defaultValue = "1") int pageNum,
                                              @RequestParam(defaultValue = "10") int pageSize) {
        return R.ok(roomService.page(name, status, pageNum, pageSize));
    }

    @Operation(summary = "启用中的会议室列表（下拉）")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:list') or @ss.hasPermi('pm:meeting:reservation:list')")
    @GetMapping("/active")
    public R<List<BizMeetingRoom>> active() {
        return R.ok(roomService.activeRooms());
    }

    @Operation(summary = "会议室详情")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:list')")
    @GetMapping("/{id}")
    public R<BizMeetingRoom> detail(@PathVariable Long id) {
        return R.ok(roomService.detail(id));
    }

    @Operation(summary = "新增会议室")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody MeetingDto.RoomSaveReq req) {
        return R.ok(roomService.create(req));
    }

    @Operation(summary = "编辑会议室")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody MeetingDto.RoomSaveReq req) {
        roomService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "删除会议室")
    @PreAuthorize("@ss.hasPermi('pm:meeting:room:remove')")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return R.ok();
    }
}