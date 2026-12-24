package com.company.admin.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.api.task.ProgressRollupApi;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.project.domain.BizMilestone;
import com.company.admin.project.domain.BizModule;
import com.company.admin.project.domain.BizProject;
import com.company.admin.project.domain.BizProjectMember;
import com.company.admin.project.dto.ProjectDto;
import com.company.admin.project.mapper.BizMilestoneMapper;
import com.company.admin.project.mapper.BizModuleMapper;
import com.company.admin.project.mapper.BizProjectMapper;
import com.company.admin.project.mapper.BizProjectMemberMapper;
import com.company.admin.project.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 项目服务实现。
 */
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final BizProjectMapper projectMapper;
    private final BizProjectMemberMapper memberMapper;
    private final BizMilestoneMapper milestoneMapper;
    private final BizModuleMapper moduleMapper;
    private final ProgressRollupApi progressRollupApi;

    @Override
    public PageResult<ProjectDto.ProjectResp> page(ProjectDto.ProjectQuery query) {
        Page<BizProject> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizProject> wrapper = new LambdaQueryWrapper<BizProject>()
                .like(StringUtils.hasText(query.getName()), BizProject::getName, query.getName())
                .like(StringUtils.hasText(query.getCode()), BizProject::getCode, query.getCode())
                .eq(StringUtils.hasText(query.getStatus()), BizProject::getStatus, query.getStatus())
                .eq(query.getManagerId() != null, BizProject::getManagerId, query.getManagerId())
                .orderByDesc(BizProject::getId);
        IPage<BizProject> result = projectMapper.selectPage(page, wrapper);
        List<ProjectDto.ProjectResp> rows = result.getRecords().stream().map(this::toResp).toList();
        fillManagerNames(rows);
        return PageResult.of(rows, result.getTotal());
    }

    @Override
    public List<ProjectDto.ProjectResp> all() {
        List<BizProject> list = projectMapper.selectList(new LambdaQueryWrapper<BizProject>().orderByDesc(BizProject::getId));
        List<ProjectDto.ProjectResp> rows = list.stream().map(this::toResp).toList();
        fillManagerNames(rows);
        return rows;
    }

    @Override
    public ProjectDto.ProjectResp detail(Long id) {
        BizProject project = projectMapper.selectById(id);
        BizException.notNull(project, ResultCode.DATA_NOT_EXIST);
        ProjectDto.ProjectResp resp = toResp(project);
        fillManagerNames(List.of(resp));
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ProjectDto.ProjectSaveReq req) {
        checkUniqueCode(req.getCode(), null);
        checkDates(req);
        BizProject project = new BizProject();
        project.setName(req.getName());
        project.setCode(req.getCode());
        project.setDescription(req.getDescription());
        project.setStartDate(req.getStartDate());
        project.setEndDate(req.getEndDate());
        project.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "PLANNING");
        project.setManagerId(req.getManagerId());
        project.setProgress(BigDecimal.ZERO);
        project.setTotalTasks(0);
        project.setCompletedTasks(0);
        project.setTotalHours(BigDecimal.ZERO);
        project.setCompletedHours(BigDecimal.ZERO);
        project.setDelFlag(0);
        projectMapper.insert(project);
        addManagerAsMember(project.getId(), project.getManagerId());
        return project.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProjectDto.ProjectSaveReq req) {
        BizProject exist = projectMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        checkUniqueCode(req.getCode(), id);
        checkDates(req);
        BizProject project = new BizProject();
        project.setId(id);
        project.setName(req.getName());
        project.setCode(req.getCode());
        project.setDescription(req.getDescription());
        project.setStartDate(req.getStartDate());
        project.setEndDate(req.getEndDate());
        if (StringUtils.hasText(req.getStatus())) {
            project.setStatus(req.getStatus());
        }
        project.setManagerId(req.getManagerId());
        projectMapper.updateById(project);
        addManagerAsMember(id, req.getManagerId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        BizProject exist = projectMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (projectMapper.countOngoingIterations(id) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "项目存在进行中的迭代，请先结案或撤销后再删除");
        }
        projectMapper.deleteById(id);
        memberMapper.delete(new LambdaQueryWrapper<BizProjectMember>().eq(BizProjectMember::getProjectId, id));
        milestoneMapper.delete(new LambdaQueryWrapper<BizMilestone>().eq(BizMilestone::getProjectId, id));
        moduleMapper.delete(new LambdaQueryWrapper<BizModule>().eq(BizModule::getProjectId, id));
    }

    @Override
    public Map<String, Object> stats(Long id) {
        BizProject project = projectMapper.selectById(id);
        BizException.notNull(project, ResultCode.DATA_NOT_EXIST);
        progressRollupApi.refreshProject(id);
        BizProject fresh = projectMapper.selectById(id);
        Map<String, Object> map = new LinkedHashMap<>();
        ProjectDto.ProjectResp resp = toResp(fresh);
        fillManagerNames(List.of(resp));
        map.put("project", resp);
        Map<String, Long> statusCounts = new LinkedHashMap<>();
        projectMapper.countTaskByStatus(id).forEach(row -> {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            if (status != null && cnt != null) {
                statusCounts.put(status.toString(), Long.valueOf(cnt.toString()));
            }
        });
        map.put("taskStatusCounts", statusCounts);
        return map;
    }

    @Override
    public List<ProjectDto.MemberResp> members(Long projectId) {
        BizProject project = projectMapper.selectById(projectId);
        BizException.notNull(project, ResultCode.DATA_NOT_EXIST);
        List<BizProjectMember> members = memberMapper.selectList(new LambdaQueryWrapper<BizProjectMember>()
                .eq(BizProjectMember::getProjectId, projectId).orderByAsc(BizProjectMember::getId));
        Map<Long, UserBasic> users = userMap(members.stream().map(BizProjectMember::getUserId).toList());
        return members.stream().map(m -> {
            ProjectDto.MemberResp resp = new ProjectDto.MemberResp();
            resp.setId(m.getId());
            resp.setProjectId(m.getProjectId());
            resp.setUserId(m.getUserId());
            resp.setRole(m.getRole());
            resp.setJoinedAt(m.getJoinedAt());
            UserBasic u = users.get(m.getUserId());
            if (u != null) {
                resp.setUsername(u.getUsername());
                resp.setNickname(u.getNickname());
            }
            return resp;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMembers(Long projectId, ProjectDto.MemberAddReq req) {
        BizProject project = projectMapper.selectById(projectId);
        BizException.notNull(project, ResultCode.DATA_NOT_EXIST);
        if (req.getUserIds() == null || req.getUserIds().isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择成员");
        }
        String role = StringUtils.hasText(req.getRole()) ? req.getRole() : "MEMBER";
        for (Long userId : req.getUserIds().stream().distinct().toList()) {
            if (userMap(List.of(userId)).isEmpty()) {
                throw new BizException(ResultCode.DATA_NOT_EXIST, "用户不存在: " + userId);
            }
            long exists = memberMapper.selectCount(new LambdaQueryWrapper<BizProjectMember>()
                    .eq(BizProjectMember::getProjectId, projectId)
                    .eq(BizProjectMember::getUserId, userId));
            if (exists > 0) {
                continue;
            }
            BizProjectMember member = new BizProjectMember();
            member.setProjectId(projectId);
            member.setUserId(userId);
            member.setRole(Objects.equals(project.getManagerId(), userId) ? "MANAGER" : role);
            member.setJoinedAt(LocalDateTime.now());
            member.setDelFlag(0);
            memberMapper.insert(member);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeMemberRole(Long projectId, Long userId, String role) {
        BizProjectMember member = memberMapper.selectOne(new LambdaQueryWrapper<BizProjectMember>()
                .eq(BizProjectMember::getProjectId, projectId)
                .eq(BizProjectMember::getUserId, userId)
                .last("LIMIT 1"));
        BizException.notNull(member, ResultCode.DATA_NOT_EXIST);
        BizProjectMember update = new BizProjectMember();
        update.setId(member.getId());
        update.setRole(StringUtils.hasText(role) ? role : "MEMBER");
        memberMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long projectId, Long userId) {
        memberMapper.delete(new LambdaQueryWrapper<BizProjectMember>()
                .eq(BizProjectMember::getProjectId, projectId)
                .eq(BizProjectMember::getUserId, userId));
    }

    @Override
    public List<BizMilestone> milestones(Long projectId) {
        return milestoneMapper.selectList(new LambdaQueryWrapper<BizMilestone>()
                .eq(BizMilestone::getProjectId, projectId)
                .orderByAsc(BizMilestone::getSortOrder)
                .orderByAsc(BizMilestone::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMilestone(ProjectDto.MilestoneSaveReq req) {
        if (req.getProjectId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "项目不能为空");
        }
        BizProject project = projectMapper.selectById(req.getProjectId());
        BizException.notNull(project, ResultCode.DATA_NOT_EXIST);
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "里程碑名称不能为空");
        }
        BizMilestone ms = new BizMilestone();
        ms.setProjectId(req.getProjectId());
        ms.setName(req.getName());
        ms.setDescription(req.getDescription());
        ms.setPlannedDate(req.getPlannedDate());
        ms.setActualDate(req.getActualDate());
        ms.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "PENDING");
        ms.setWeight(req.getWeight() == null ? BigDecimal.ZERO : req.getWeight());
        ms.setProgress(BigDecimal.ZERO);
        ms.setTotalTasks(0);
        ms.setCompletedTasks(0);
        ms.setTotalHours(BigDecimal.ZERO);
        ms.setCompletedHours(BigDecimal.ZERO);
        ms.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        ms.setDelFlag(0);
        milestoneMapper.insert(ms);
        return ms.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMilestone(Long id, ProjectDto.MilestoneSaveReq req) {
        BizMilestone exist = milestoneMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        BizMilestone ms = new BizMilestone();
        ms.setId(id);
        ms.setName(req.getName());
        ms.setDescription(req.getDescription());
        ms.setPlannedDate(req.getPlannedDate());
        ms.setActualDate(req.getActualDate());
        if (StringUtils.hasText(req.getStatus())) {
            ms.setStatus(req.getStatus());
        }
        if (req.getWeight() != null) {
            ms.setWeight(req.getWeight());
        }
        if (req.getSortOrder() != null) {
            ms.setSortOrder(req.getSortOrder());
        }
        milestoneMapper.updateById(ms);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMilestone(Long id) {
        BizMilestone exist = milestoneMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        milestoneMapper.deleteById(id);
    }

    // ==================== 私有方法 ====================

    private void checkUniqueCode(String code, Long excludeId) {
        long count = projectMapper.selectCount(new LambdaQueryWrapper<BizProject>()
                .eq(BizProject::getCode, code)
                .ne(excludeId != null, BizProject::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "项目编码已存在");
        }
    }

    private void checkDates(ProjectDto.ProjectSaveReq req) {
        if (req.getStartDate() != null && req.getEndDate() != null
                && req.getStartDate().isAfter(req.getEndDate())) {
            throw new BizException(ResultCode.PARAM_ERROR, "结束日期不能早于开始日期");
        }
    }

    private void addManagerAsMember(Long projectId, Long managerId) {
        if (managerId == null) {
            return;
        }
        if (userMap(List.of(managerId)).isEmpty()) {
            return;
        }
        long exists = memberMapper.selectCount(new LambdaQueryWrapper<BizProjectMember>()
                .eq(BizProjectMember::getProjectId, projectId)
                .eq(BizProjectMember::getUserId, managerId));
        if (exists > 0) {
            return;
        }
        BizProjectMember member = new BizProjectMember();
        member.setProjectId(projectId);
        member.setUserId(managerId);
        member.setRole("MANAGER");
        member.setJoinedAt(LocalDateTime.now());
        member.setDelFlag(0);
        memberMapper.insert(member);
    }

    private Map<Long, UserBasic> userMap(List<Long> ids) {
        List<Long> clean = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (clean.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, UserBasic> map = new HashMap<>();
        for (UserBasic u : projectMapper.selectUserBasics(clean)) {
            map.put(u.getUserId(), u);
        }
        return map;
    }

    private void fillManagerNames(List<ProjectDto.ProjectResp> rows) {
        if (rows.isEmpty()) {
            return;
        }
        Map<Long, UserBasic> users = userMap(rows.stream().map(ProjectDto.ProjectResp::getManagerId).toList());
        rows.forEach(r -> {
            UserBasic u = users.get(r.getManagerId());
            if (u != null) {
                r.setManagerName(u.getNickname());
            }
        });
    }

    private ProjectDto.ProjectResp toResp(BizProject p) {
        ProjectDto.ProjectResp resp = new ProjectDto.ProjectResp();
        resp.setId(p.getId());
        resp.setName(p.getName());
        resp.setCode(p.getCode());
        resp.setDescription(p.getDescription());
        resp.setStartDate(p.getStartDate());
        resp.setEndDate(p.getEndDate());
        resp.setStatus(p.getStatus());
        resp.setManagerId(p.getManagerId());
        resp.setProgress(p.getProgress());
        resp.setTotalTasks(p.getTotalTasks());
        resp.setCompletedTasks(p.getCompletedTasks());
        resp.setTotalHours(p.getTotalHours());
        resp.setCompletedHours(p.getCompletedHours());
        resp.setCreateTime(p.getCreateTime());
        return resp;
    }
}