package com.company.admin.meeting.dto;

import com.company.admin.common.core.PageQuery;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 会议域 DTO。
 */
public class MeetingDto {

    @Data
    public static class RoomSaveReq {
        @NotBlank(message = "会议室名称不能为空")
        private String name;
        private Integer capacity;
        private String building;
        private String floor;
        private LocalTime openStart;
        private LocalTime openEnd;
        private String equipments;
        private String status;
        private String description;
    }

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class ReservationQuery extends PageQuery {
        private Long roomId;
        private Long userId;
        private String status;
        private String keyword;
        private LocalDate dateFrom;
        private LocalDate dateTo;
        private Boolean onlyMine;
    }

    @Data
    public static class ReservationSaveReq {
        @NotNull(message = "会议室不能为空")
        private Long roomId;
        @NotNull(message = "开始时间不能为空")
        private LocalDateTime startTime;
        @NotNull(message = "结束时间不能为空")
        private LocalDateTime endTime;
        @NotBlank(message = "会议主题不能为空")
        private String subject;
        private String attendees;
        private String remark;
    }

    @Data
    public static class ConfigItem {
        private String configKey;
        private String configValue;
        private String configName;
        private String description;
    }

    @Data
    public static class ConfigSaveReq {
        private List<ConfigItem> items;
    }
}