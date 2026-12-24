package com.company.admin.system.service.impl;

import com.company.admin.api.team.TeamScopeApi;
import com.company.admin.system.domain.BizTeamMember;
import com.company.admin.system.mapper.BizTeamMapper;
import com.company.admin.system.mapper.BizTeamMemberMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 团队数据范围解析：团队负责人 → 所负责团队全部成员 + 本人；否则仅本人。
 */
@Service
@RequiredArgsConstructor
public class TeamScopeApiImpl implements TeamScopeApi {

    private final BizTeamMapper teamMapper;
    private final BizTeamMemberMapper teamMemberMapper;

    @Override
    public List<Long> resolveScopeUserIds(Long userId) {
        Set<Long> ids = new LinkedHashSet<>();
        if (userId == null) {
            return new ArrayList<>();
        }
        ids.add(userId);
        List<Long> teamIds = teamMapper.selectTeamIdsByLeader(userId);
        if (teamIds != null && !teamIds.isEmpty()) {
            List<BizTeamMember> members = teamMemberMapper.selectList(
                    new LambdaQueryWrapper<BizTeamMember>().in(BizTeamMember::getTeamId, teamIds));
            members.forEach(m -> ids.add(m.getUserId()));
        }
        return new ArrayList<>(ids);
    }

    @Override
    public boolean isTeamLeader(Long userId) {
        return userId != null && teamMapper.countByLeader(userId) > 0;
    }

    @Override
    public long countTeamMembers(Long userId) {
        if (userId == null) {
            return 0;
        }
        Long teamId = teamMemberMapper.selectLatestTeamId(userId);
        if (teamId == null) {
            return 0;
        }
        return teamMemberMapper.countByTeamId(teamId);
    }
}