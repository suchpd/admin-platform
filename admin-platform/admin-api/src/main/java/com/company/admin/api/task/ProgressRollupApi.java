package com.company.admin.api.task;

/**
 * 项目/模块/里程碑统计刷新契约。由 admin-task 实现（加权进度计算归属任务域）。
 */
public interface ProgressRollupApi {

    /** 重算项目、里程碑、模块的任务数/工时/加权进度缓存字段 */
    void refreshProject(Long projectId);
}