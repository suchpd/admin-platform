package com.company.admin.meeting.config;

import com.company.admin.meeting.service.MeetingReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 会议预约状态同步定时任务：每分钟执行一次。
 */
@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class MeetingSchedulingConfig {

    private final MeetingReservationService reservationService;

    @Scheduled(cron = "0 * * * * *")
    public void syncReservationStatus() {
        try {
            reservationService.syncStatus();
        } catch (Exception e) {
            log.warn("同步会议室预约状态失败: {}", e.getMessage());
        }
    }
}