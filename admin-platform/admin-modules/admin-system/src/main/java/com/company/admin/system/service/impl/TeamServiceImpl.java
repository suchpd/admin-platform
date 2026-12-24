package com.company.admin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.system.domain.BizTeam;
import com.company.admin.system.domain.BizTeamMember;
import com.company.admin.system.domain.SysUser;
import com.company.admin.system.dto.TeamDto;
import com.company.admin.system.mapper.BizTeamMapper;
import com.company.admin.system.mapper.BizTeamMemberMapper;
import com.company.admin.system.mapper.SysUserMapper;
import com.company.admin.system.service.TeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 团队管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final BizTeamMapper teamMapper;
    private final BizTeamMemberMapper teamMemberMapper;
    private final SysUserMapper userMapper;

    @Override
    public PageResult<TeamDto.TeamResp> page(TeamDto.TeamQuery query) {
        Page<BizTeam> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizTeam> wrapper = new LambdaQueryWrapper<BizTeam>()
                .like(StringUtils.hasText(query.getName()), BizTeam::getName, query.getName())
                .eq(StringUtils.hasText(query.getStatus()), BizTeam::getStatus, query.getStatus())
                .eq(query.getLeaderId() != null, BizTeam::getLeaderId, query.getLeaderId())
                .orderByAsc(BizTeam::getId);
        IPage<BizTeam> result = teamMapper.selectPage(page, wrapper);
        List<TeamDto.TeamResp> rows = result.getRecords().stream().map(this::toResp).toList();
        fillExtra(rows);
        return PageResult.of(rows, result.getTotal());
    }

    @Override
    public List<TeamDto.TeamResp> all() {
        List<BizTeam> teams = teamMapper.selectList(new LambdaQueryWrapper<BizTeam>().orderByAsc(BizTeam::getId));
        List<TeamDto.TeamResp> rows = teams.stream().map(this::toResp).toList();
        fillExtra(rows);
        return rows;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(TeamDto.TeamSaveReq req) {
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "团队名称不能为空");
        }
        if (teamMapper.countByName(req.getName().trim(), null) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "团队名称已存在");
        }
        checkLeader(req.getLeaderId());
        BizTeam team = new BizTeam();
        team.setName(req.getName().trim());
        team.setDescription(req.getDescription());
        team.setLeaderId(req.getLeaderId());
        team.setNetworkEnv(req.getNetworkEnv());
        team.setStatus(StringUtils.hasText(req.getStatus()) ? req.getStatus() : "ACTIVE");
        team.setDelFlag(0);
        teamMapper.insert(team);
        return team.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, TeamDto.TeamSaveReq req) {
        BizTeam exist = teamMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "团队名称不能为空");
        }
        if (teamMapper.countByName(req.getName().trim(), id) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "团队名称已存在");
        }
        checkLeader(req.getLeaderId());
        BizTeam team = new BizTeam();
        team.setId(id);
        team.setName(req.getName().trim());
        team.setDescription(req.getDescription());
        team.setLeaderId(req.getLeaderId());
        team.setNetworkEnv(req.getNetworkEnv());
        if (StringUtils.hasText(req.getStatus())) {
            team.setStatus(req.getStatus());
        }
        teamMapper.updateById(team);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        BizTeam exist = teamMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        teamMapper.deleteById(id);
        teamMemberMapper.delete(new LambdaQueryWrapper<BizTeamMember>().eq(BizTeamMember::getTeamId, id));
    }

    @Override
    public List<TeamDto.TeamMemberResp> members(Long teamId) {
        BizTeam team = teamMapper.selectById(teamId);
        BizException.notNull(team, ResultCode.DATA_NOT_EXIST);
        List<BizTeamMember> members = teamMemberMapper.selectList(
                new LambdaQueryWrapper<BizTeamMember>().eq(BizTeamMember::getTeamId, teamId).orderByAsc(BizTeamMember::getId));
        Map<Long, SysUser> userMap = new HashMap<>();
        List<Long> userIds = members.stream().map(BizTeamMember::getUserId).distinct().toList();
        if (!userIds.isEmpty()) {
            userMapper.selectBatchIds(userIds).forEach(u -> userMap.put(u.getUserId(), u));
        }
        return members.stream().map(m -> {
            TeamDto.TeamMemberResp resp = new TeamDto.TeamMemberResp();
            resp.setId(m.getId());
            resp.setTeamId(m.getTeamId());
            resp.setUserId(m.getUserId());
            resp.setRole(m.getRole());
            SysUser u = userMap.get(m.getUserId());
            if (u != null) {
                resp.setUsername(u.getUsername());
                resp.setNickname(u.getNickname());
            }
            return resp;
        }).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addMembers(Long teamId, TeamDto.TeamMemberSaveReq req) {
        BizTeam team = teamMapper.selectById(teamId);
        BizException.notNull(team, ResultCode.DATA_NOT_EXIST);
        if (req.getUserIds() == null || req.getUserIds().isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择成员");
        }
        String role = StringUtils.hasText(req.getRole()) ? req.getRole() : "MEMBER";
        for (Long userId : req.getUserIds()) {
            SysUser user = userMapper.selectById(userId);
            if (user == null) {
                throw new BizException(ResultCode.DATA_NOT_EXIST, "用户不存在: " + userId);
            }
            if (teamMemberMapper.countByTeamAndUser(teamId, userId) > 0) {
                continue;
            }
            BizTeamMember member = new BizTeamMember();
            member.setTeamId(teamId);
            member.setUserId(userId);
            member.setRole(Objects.equals(team.getLeaderId(), userId) ? "LEADER" : role);
            member.setDelFlag(0);
            teamMemberMapper.insert(member);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeMemberRole(Long teamId, Long userId, String role) {
        BizTeamMember member = teamMemberMapper.selectOne(new LambdaQueryWrapper<BizTeamMember>()
                .eq(BizTeamMember::getTeamId, teamId)
                .eq(BizTeamMember::getUserId, userId)
                .last("LIMIT 1"));
        BizException.notNull(member, ResultCode.DATA_NOT_EXIST);
        BizTeamMember update = new BizTeamMember();
        update.setId(member.getId());
        update.setRole(StringUtils.hasText(role) ? role : "MEMBER");
        teamMemberMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeMember(Long teamId, Long userId) {
        BizTeam team = teamMapper.selectById(teamId);
        BizException.notNull(team, ResultCode.DATA_NOT_EXIST);
        if (Objects.equals(team.getLeaderId(), userId)) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "团队负责人不能移除，请先更换负责人");
        }
        teamMemberMapper.delete(new LambdaQueryWrapper<BizTeamMember>()
                .eq(BizTeamMember::getTeamId, teamId)
                .eq(BizTeamMember::getUserId, userId));
    }

    private void checkLeader(Long leaderId) {
        if (leaderId == null) {
            return;
        }
        SysUser leader = userMapper.selectById(leaderId);
        if (leader == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "团队负责人不存在");
        }
    }

    private void fillExtra(List<TeamDto.TeamResp> rows) {
        if (rows.isEmpty()) {
            return;
        }
        List<Long> leaderIds = rows.stream().map(TeamDto.TeamResp::getLeaderId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (!leaderIds.isEmpty()) {
            userMapper.selectBatchIds(leaderIds).forEach(u -> names.put(u.getUserId(), u.getNickname()));
        }
        List<Long> teamIds = rows.stream().map(TeamDto.TeamResp::getId).toList();
        Map<Long, Long> counts = new HashMap<>();
        teamMemberMapper.countGroupByTeamIds(teamIds).forEach(row -> {
            Object tid = row.get("team_id");
            Object cnt = row.get("cnt");
            if (tid != null && cnt != null) {
                counts.put(Long.valueOf(tid.toString()), Long.valueOf(cnt.toString()));
            }
        });
        rows.forEach(r -> {
            if (r.getLeaderId() != null) {
                r.setLeaderName(names.get(r.getLeaderId()));
            }
            r.setMemberCount(counts.getOrDefault(r.getId(), 0L));
        });
    }

    private TeamDto.TeamResp toResp(BizTeam team) {
        TeamDto.TeamResp resp = new TeamDto.TeamResp();
        resp.setId(team.getId());
        resp.setName(team.getName());
        resp.setDescription(team.getDescription());
        resp.setLeaderId(team.getLeaderId());
        resp.setNetworkEnv(team.getNetworkEnv());
        resp.setStatus(team.getStatus());
        resp.setCreateTime(team.getCreateTime());
        return resp;
    }
}