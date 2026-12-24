package com.company.admin.project.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.project.domain.BizMilestone;
import com.company.admin.project.dto.ProjectDto;

import java.util.List;
import java.util.Map;

/**
 * 项目服务：项目、成员、里程碑、项目统计。
 */
public interface ProjectService {

    PageResult<ProjectDto.ProjectResp> page(ProjectDto.ProjectQuery query);

    List<ProjectDto.ProjectResp> all();

    ProjectDto.ProjectResp detail(Long id);

    Long create(ProjectDto.ProjectSaveReq req);

    void update(Long id, ProjectDto.ProjectSaveReq req);

    void remove(Long id);

    Map<String, Object> stats(Long id);

    List<ProjectDto.MemberResp> members(Long projectId);

    void addMembers(Long projectId, ProjectDto.MemberAddReq req);

    void changeMemberRole(Long projectId, Long userId, String role);

    void removeMember(Long projectId, Long userId);

    List<BizMilestone> milestones(Long projectId);

    Long createMilestone(ProjectDto.MilestoneSaveReq req);

    void updateMilestone(Long id, ProjectDto.MilestoneSaveReq req);

    void deleteMilestone(Long id);
}