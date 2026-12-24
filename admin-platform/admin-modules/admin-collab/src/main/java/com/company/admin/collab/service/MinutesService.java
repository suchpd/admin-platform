package com.company.admin.collab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.collab.domain.BizMeetingMinutes;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizMeetingMinutesMapper;
import com.company.admin.collab.mapper.CollabRefMapper;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 会议纪要服务。
 */
@Service
@RequiredArgsConstructor
public class MinutesService {

    private final BizMeetingMinutesMapper minutesMapper;
    private final CollabRefMapper refMapper;

    public PageResult<BizMeetingMinutes> page(CollabDto.MinutesQuery query) {
        Page<BizMeetingMinutes> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizMeetingMinutes> wrapper = new LambdaQueryWrapper<BizMeetingMinutes>()
                .eq(query.getProjectId() != null, BizMeetingMinutes::getProjectId, query.getProjectId())
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(BizMeetingMinutes::getTitle, query.getKeyword())
                        .or().like(BizMeetingMinutes::getContent, query.getKeyword())
                        .or().like(BizMeetingMinutes::getAttendees, query.getKeyword()))
                .ge(query.getDateFrom() != null, BizMeetingMinutes::getMeetingTime,
                        query.getDateFrom() == null ? null : query.getDateFrom().atStartOfDay())
                .le(query.getDateTo() != null, BizMeetingMinutes::getMeetingTime,
                        query.getDateTo() == null ? null : query.getDateTo().atTime(23, 59, 59))
                .orderByDesc(BizMeetingMinutes::getMeetingTime)
                .orderByDesc(BizMeetingMinutes::getId);
        IPage<BizMeetingMinutes> result = minutesMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public BizMeetingMinutes detail(Long id) {
        BizMeetingMinutes m = minutesMapper.selectById(id);
        BizException.notNull(m, ResultCode.DATA_NOT_EXIST);
        return m;
    }

    public Long create(CollabDto.MinutesSaveReq req) {
        if (req.getProjectId() != null && refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizMeetingMinutes m = new BizMeetingMinutes();
        m.setProjectId(req.getProjectId());
        m.setTitle(req.getTitle());
        m.setMeetingTime(req.getMeetingTime());
        m.setLocation(req.getLocation());
        m.setAttendees(req.getAttendees());
        m.setContent(req.getContent());
        m.setDecisions(req.getDecisions());
        m.setDelFlag(0);
        minutesMapper.insert(m);
        return m.getId();
    }

    public void update(Long id, CollabDto.MinutesSaveReq req) {
        detail(id);
        if (req.getProjectId() != null && refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizMeetingMinutes update = new BizMeetingMinutes();
        update.setId(id);
        update.setProjectId(req.getProjectId());
        update.setTitle(req.getTitle());
        update.setMeetingTime(req.getMeetingTime());
        update.setLocation(req.getLocation());
        update.setAttendees(req.getAttendees());
        update.setContent(req.getContent());
        update.setDecisions(req.getDecisions());
        minutesMapper.updateById(update);
    }

    public void delete(Long id) {
        detail(id);
        minutesMapper.deleteById(id);
    }
}