package com.company.admin.api.project;

import java.util.List;

/**
 * 项目统计契约。由 admin-project 实现。
 */
public interface ProjectStatsApi {

    long countAllProjects();

    long countActiveProjects();

    List<ProjectStatusCount> countByStatus();

    record ProjectStatusCount(String status, long count) {
    }
}