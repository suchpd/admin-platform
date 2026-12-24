package com.company.admin.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.company.admin.api.project.ProjectStatsApi;
import com.company.admin.project.domain.BizProject;
import com.company.admin.project.mapper.BizProjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 项目统计契约实现。
 */
@Service
@RequiredArgsConstructor
public class ProjectStatsApiImpl implements ProjectStatsApi {

    private final BizProjectMapper projectMapper;

    @Override
    public long countAllProjects() {
        return projectMapper.selectCount(null);
    }

    @Override
    public long countActiveProjects() {
        return projectMapper.selectCount(new QueryWrapper<BizProject>().eq("status", "ACTIVE"));
    }

    @Override
    public List<ProjectStatusCount> countByStatus() {
        List<Map<String, Object>> rows = projectMapper.selectMaps(new QueryWrapper<BizProject>()
                .select("status", "COUNT(1) AS cnt").groupBy("status"));
        List<ProjectStatusCount> list = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            if (status != null) {
                long value = cnt instanceof Number n ? n.longValue() : 0L;
                list.add(new ProjectStatusCount(status.toString(), value));
            }
        }
        return list;
    }
}