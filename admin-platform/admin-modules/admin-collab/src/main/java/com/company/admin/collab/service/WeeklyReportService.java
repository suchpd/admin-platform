package com.company.admin.collab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.api.common.UserBasic;
import com.company.admin.collab.domain.BizWeeklyReport;
import com.company.admin.collab.dto.CollabDto;
import com.company.admin.collab.mapper.BizWeeklyReportMapper;
import com.company.admin.collab.mapper.CollabRefMapper;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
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
 * 周报服务。状态：DRAFT（草稿）→ SUBMITTED（已提交）→ APPROVED（已通过）/ REJECTED（已驳回，可修改后重新提交）。
 */
@Service
@RequiredArgsConstructor
public class WeeklyReportService {

    private final BizWeeklyReportMapper reportMapper;
    private final CollabRefMapper refMapper;
    private final NotificationService notificationService;

    public PageResult<BizWeeklyReport> page(CollabDto.WeeklyQuery query) {
        Page<BizWeeklyReport> page = new Page<>(query.getPageNum(), query.getPageSize());
        LambdaQueryWrapper<BizWeeklyReport> wrapper = new LambdaQueryWrapper<BizWeeklyReport>()
                .eq(query.getProjectId() != null, BizWeeklyReport::getProjectId, query.getProjectId())
                .eq(query.getUserId() != null, BizWeeklyReport::getUserId, query.getUserId())
                .eq(StringUtils.hasText(query.getStatus()), BizWeeklyReport::getStatus, query.getStatus())
                .ge(query.getWeekStartFrom() != null, BizWeeklyReport::getWeekStart, query.getWeekStartFrom())
                .le(query.getWeekStartTo() != null, BizWeeklyReport::getWeekStart, query.getWeekStartTo())
                .orderByDesc(BizWeeklyReport::getWeekStart)
                .orderByDesc(BizWeeklyReport::getId);
        IPage<BizWeeklyReport> result = reportMapper.selectPage(page, wrapper);
        fill(result.getRecords());
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    public BizWeeklyReport detail(Long id) {
        BizWeeklyReport r = get(id);
        fill(List.of(r));
        return r;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long create(CollabDto.WeeklySaveReq req) {
        validate(req);
        if (refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        Long userId = LoginHelper.getUserId();
        long dup = reportMapper.selectCount(new LambdaQueryWrapper<BizWeeklyReport>()
                .eq(BizWeeklyReport::getProjectId, req.getProjectId())
                .eq(BizWeeklyReport::getUserId, userId)
                .eq(BizWeeklyReport::getWeekStart, req.getWeekStart()));
        if (dup > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "本周已提交过该项目的周报");
        }
        BizWeeklyReport r = new BizWeeklyReport();
        r.setProjectId(req.getProjectId());
        r.setUserId(userId);
        r.setWeekStart(req.getWeekStart());
        r.setWeekEnd(req.getWeekEnd());
        r.setContent(req.getContent());
        r.setPlanContent(req.getPlanContent());
        r.setRiskContent(req.getRiskContent());
        r.setStatus("DRAFT");
        r.setDelFlag(0);
        reportMapper.insert(r);
        return r.getId();
    }

    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, CollabDto.WeeklySaveReq req) {
        BizWeeklyReport exist = get(id);
        checkOwner(exist);
        if (!"DRAFT".equals(exist.getStatus()) && !"REJECTED".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅草稿或已驳回的周报可以编辑");
        }
        validate(req);
        BizWeeklyReport update = new BizWeeklyReport();
        update.setId(id);
        update.setContent(req.getContent());
        update.setPlanContent(req.getPlanContent());
        update.setRiskContent(req.getRiskContent());
        update.setWeekStart(req.getWeekStart());
        update.setWeekEnd(req.getWeekEnd());
        reportMapper.updateById(update);
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        BizWeeklyReport exist = get(id);
        checkOwner(exist);
        if ("APPROVED".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "已通过的周报不可删除");
        }
        reportMapper.deleteById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void submit(Long id) {
        BizWeeklyReport exist = get(id);
        checkOwner(exist);
        if (!"DRAFT".equals(exist.getStatus()) && !"REJECTED".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅草稿或已驳回的周报可以提交");
        }
        BizWeeklyReport update = new BizWeeklyReport();
        update.setId(id);
        update.setStatus("SUBMITTED");
        reportMapper.updateById(update);
        Long managerId = refMapper.selectProjectManagerId(exist.getProjectId());
        if (managerId != null && !Objects.equals(managerId, exist.getUserId())) {
            notificationService.send(managerId, "周报待审批", "有新的周报待审批（项目ID：" + exist.getProjectId() + "）",
                    "WEEKLY", "WEEKLY_REPORT", id, "/report/weekly");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void approve(Long id, CollabDto.ApproveReq req) {
        BizWeeklyReport exist = get(id);
        if (!"SUBMITTED".equals(exist.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "仅已提交的周报可以审批");
        }
        if (!"APPROVED".equals(req.getStatus()) && !"REJECTED".equals(req.getStatus())) {
            throw new BizException(ResultCode.PARAM_ERROR, "审批结果只能为 APPROVED 或 REJECTED");
        }
        if (Objects.equals(exist.getUserId(), LoginHelper.getUserId()) && !LoginHelper.isAdmin()) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "不能审批自己的周报");
        }
        BizWeeklyReport update = new BizWeeklyReport();
        update.setId(id);
        update.setStatus(req.getStatus());
        update.setApprovedBy(LoginHelper.getUsername());
        update.setApprovedAt(LocalDateTime.now());
        update.setApproveComment(req.getComment());
        reportMapper.updateById(update);
        notificationService.send(exist.getUserId(), "周报审批结果",
                "APPROVED".equals(req.getStatus()) ? "您的周报已通过审批" : "您的周报被驳回：" + (req.getComment() == null ? "" : req.getComment()),
                "WEEKLY", "WEEKLY_REPORT", id, "/report/weekly");
    }

    private void validate(CollabDto.WeeklySaveReq req) {
        if (req.getWeekStart() == null || req.getWeekEnd() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "周起止日期不能为空");
        }
        if (req.getWeekStart().isAfter(req.getWeekEnd())) {
            throw new BizException(ResultCode.PARAM_ERROR, "周结束日期不能早于开始日期");
        }
    }

    private BizWeeklyReport get(Long id) {
        BizWeeklyReport r = reportMapper.selectById(id);
        BizException.notNull(r, ResultCode.DATA_NOT_EXIST);
        return r;
    }

    private void checkOwner(BizWeeklyReport r) {
        if (!Objects.equals(r.getUserId(), LoginHelper.getUserId()) && !LoginHelper.isAdmin()) {
            throw new BizException(ResultCode.DATA_SCOPE_DENIED, "仅本人可以操作自己的周报");
        }
    }

    private void fill(List<BizWeeklyReport> list) {
        if (list.isEmpty()) {
            return;
        }
        List<Long> userIds = list.stream().map(BizWeeklyReport::getUserId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (UserBasic u : refMapper.selectUserBasics(userIds)) {
                names.put(u.getUserId(), StringUtils.hasText(u.getNickname()) ? u.getNickname() : u.getUsername());
            }
        }
        Map<Long, String> projects = new HashMap<>();
        refMapper.selectAllProjects().forEach(p -> {
            if (p.get("id") != null) {
                projects.put(Long.valueOf(p.get("id").toString()), String.valueOf(p.get("name")));
            }
        });
        list.forEach(r -> {
            r.setUserName(names.get(r.getUserId()));
            r.setProjectName(projects.get(r.getProjectId()));
        });
    }
}