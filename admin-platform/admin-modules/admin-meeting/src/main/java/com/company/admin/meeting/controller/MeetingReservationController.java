package com.company.admin.meeting.controller;

import com.company.admin.common.core.PageResult;
import com.company.admin.common.core.R;
import com.company.admin.meeting.domain.BizMeetingReservation;
import com.company.admin.meeting.dto.MeetingDto;
import com.company.admin.meeting.service.MeetingReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDate;
import java.util.List;

/**
 * 会议室预约接口。
 */
@Tag(name = "会议室预约")
@RestController
@RequestMapping("/pm/meeting/reservations")
@RequiredArgsConstructor
@Validated
public class MeetingReservationController {

    private final MeetingReservationService reservationService;

    @Operation(summary = "预约分页")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:list')")
    @GetMapping("/page")
    public R<PageResult<BizMeetingReservation>> page(@Valid MeetingDto.ReservationQuery query) {
        return R.ok(reservationService.page(query));
    }

    @Operation(summary = "预约详情")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:list')")
    @GetMapping("/{id}")
    public R<BizMeetingReservation> detail(@PathVariable Long id) {
        return R.ok(reservationService.detail(id));
    }

    @Operation(summary = "会议室某日预约时间表")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:list')")
    @GetMapping("/schedule")
    public R<List<BizMeetingReservation>> schedule(@RequestParam Long roomId,
                                                   @RequestParam(required = false)
                                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(reservationService.schedule(roomId, date));
    }

    @Operation(summary = "新建预约")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:add')")
    @PostMapping
    public R<Long> create(@Valid @RequestBody MeetingDto.ReservationSaveReq req) {
        return R.ok(reservationService.create(req));
    }

    @Operation(summary = "修改预约")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:edit')")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody MeetingDto.ReservationSaveReq req) {
        reservationService.update(id, req);
        return R.ok();
    }

    @Operation(summary = "取消预约")
    @PreAuthorize("@ss.hasPermi('pm:meeting:reservation:cancel')")
    @PutMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        reservationService.cancel(id);
        return R.ok();
    }
}