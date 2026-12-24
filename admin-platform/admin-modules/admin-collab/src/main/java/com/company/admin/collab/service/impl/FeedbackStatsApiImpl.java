package com.company.admin.collab.service.impl;

import com.company.admin.api.collab.FeedbackStatsApi;
import com.company.admin.collab.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 反馈统计契约实现。
 */
@Service
@RequiredArgsConstructor
public class FeedbackStatsApiImpl implements FeedbackStatsApi {

    private final FeedbackService feedbackService;

    @Override
    public long countPending() {
        return feedbackService.countPending();
    }
}