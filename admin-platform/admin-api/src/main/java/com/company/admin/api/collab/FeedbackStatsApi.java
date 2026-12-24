package com.company.admin.api.collab;

/**
 * 试运行反馈统计契约。由 admin-collab 实现。
 */
public interface FeedbackStatsApi {

    /** 未处理 + 处理中的反馈数 */
    long countPending();
}