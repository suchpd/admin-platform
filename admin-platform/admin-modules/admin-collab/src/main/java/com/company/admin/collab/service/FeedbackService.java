package com.company.admin.collab.service;

import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.domain.BizTrialFeedback;
import com.company.admin.common.core.PageResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 试运行反馈服务。
 */
public interface FeedbackService {

    PageResult<BizTrialFeedback> page(CollabDto.FeedbackQuery query);

    BizTrialFeedback detail(Long id);

    Long create(CollabDto.FeedbackSaveReq req);

    void update(Long id, CollabDto.FeedbackSaveReq req);

    void delete(Long id);

    void updateTrackStatus(Long id, String trackStatus, String handleStatus);

    long countPending();

    Map<String, Object> importExcel(MultipartFile file);

    byte[] exportExcel(CollabDto.FeedbackQuery query);
}