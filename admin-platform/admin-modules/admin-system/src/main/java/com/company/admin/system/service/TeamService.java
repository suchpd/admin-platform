package com.company.admin.system.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.system.dto.TeamDto;

import java.util.List;

/**
 * 团队管理服务。
 */
public interface TeamService {

    PageResult<TeamDto.TeamResp> page(TeamDto.TeamQuery query);

    List<TeamDto.TeamResp> all();

    Long create(TeamDto.TeamSaveReq req);

    void update(Long id, TeamDto.TeamSaveReq req);

    void remove(Long id);

    List<TeamDto.TeamMemberResp> members(Long teamId);

    void addMembers(Long teamId, TeamDto.TeamMemberSaveReq req);

    void changeMemberRole(Long teamId, Long userId, String role);

    void removeMember(Long teamId, Long userId);
}