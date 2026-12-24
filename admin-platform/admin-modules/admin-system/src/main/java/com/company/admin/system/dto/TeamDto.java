package com.company.admin.system.dto;

import com.company.admin.common.core.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 团队相关 DTO。
 */
public class TeamDto {

    @Data
    @EqualsAndHashCode(callSuper = true)
    public static class TeamQuery extends PageQuery {
        private String name;
        private String status;
        private Long leaderId;
    }

    @Data
    public static class TeamSaveReq {
        private String name;
        private String description;
        private Long leaderId;
        private String networkEnv;
        private String status;
    }

    @Data
    public static class TeamResp {
        private Long id;
        private String name;
        private String description;
        private Long leaderId;
        private String leaderName;
        private String networkEnv;
        private String status;
        private Long memberCount;
        private LocalDateTime createTime;
    }

    @Data
    public static class TeamMemberSaveReq {
        private List<Long> userIds;
        private String role;
    }

    @Data
    public static class TeamMemberRoleReq {
        private String role;
    }

    @Data
    public static class TeamMemberResp {
        private Long id;
        private Long teamId;
        private Long userId;
        private String username;
        private String nickname;
        private String role;
    }
}