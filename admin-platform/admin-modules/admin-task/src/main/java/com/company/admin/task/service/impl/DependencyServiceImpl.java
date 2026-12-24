package com.company.admin.task.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.task.domain.BizCrossTeamDependency;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.domain.BizTaskDependency;
import com.company.admin.task.dto.WeightDto;
import com.company.admin.task.mapper.BizCrossTeamDependencyMapper;
import com.company.admin.task.mapper.BizTaskDependencyMapper;
import com.company.admin.task.mapper.BizTaskMapper;
import com.company.admin.task.mapper.TaskRefMapper;
import com.company.admin.task.service.DependencyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 任务依赖服务实现。
 */
@Service
@RequiredArgsConstructor
public class DependencyServiceImpl implements DependencyService {

    private final BizTaskMapper taskMapper;
    private final BizTaskDependencyMapper dependencyMapper;
    private final BizCrossTeamDependencyMapper crossMapper;
    private final TaskRefMapper refMapper;

    @Override
    public List<BizTaskDependency> listByTask(Long taskId) {
        return dependencyMapper.selectByTaskId(taskId);
    }

    @Override
    public List<BizTaskDependency> listByProject(Long projectId) {
        return dependencyMapper.selectByProjectId(projectId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(WeightDto.DependencyReq req) {
        if (Objects.equals(req.getTaskId(), req.getPredecessorId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "任务不能依赖自身");
        }
        BizTask task = taskMapper.selectById(req.getTaskId());
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        BizTask predecessor = taskMapper.selectById(req.getPredecessorId());
        BizException.notNull(predecessor, ResultCode.DATA_NOT_EXIST);

        long dup = dependencyMapper.selectCount(new LambdaQueryWrapper<BizTaskDependency>()
                .eq(BizTaskDependency::getTaskId, req.getTaskId())
                .eq(BizTaskDependency::getPredecessorId, req.getPredecessorId()));
        if (dup > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "该依赖关系已存在");
        }
        // 环路检测：predecessor 的下游链中不能出现 task
        if (wouldCycle(req.getTaskId(), req.getPredecessorId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "新增依赖会形成循环依赖");
        }
        BizTaskDependency dep = new BizTaskDependency();
        dep.setTaskId(req.getTaskId());
        dep.setPredecessorId(req.getPredecessorId());
        dep.setType(StringUtils.hasText(req.getType()) ? req.getType() : "FS");
        dep.setDelFlag(0);
        dependencyMapper.insert(dep);
        return dep.getId();
    }

    /**
     * 判断新增 taskId 依赖 predecessorId 后是否形成环：
     * 从 predecessorId 出发沿“被谁依赖”（即 predecessorId 作为某任务的 predecessor）能到达 taskId 则成环。
     */
    private boolean wouldCycle(Long taskId, Long predecessorId) {
        Set<Long> visited = new HashSet<>();
        List<Long> stack = new java.util.ArrayList<>();
        stack.add(predecessorId);
        while (!stack.isEmpty()) {
            Long cur = stack.remove(stack.size() - 1);
            if (!visited.add(cur)) {
                continue;
            }
            if (Objects.equals(cur, taskId)) {
                return true;
            }
            // 依赖 cur 的任务列表
            List<BizTaskDependency> next = dependencyMapper.selectList(new LambdaQueryWrapper<BizTaskDependency>()
                    .eq(BizTaskDependency::getPredecessorId, cur));
            for (BizTaskDependency d : next) {
                stack.add(d.getTaskId());
            }
        }
        return false;
    }

    @Override
    public void delete(Long id) {
        BizTaskDependency dep = dependencyMapper.selectById(id);
        BizException.notNull(dep, ResultCode.DATA_NOT_EXIST);
        dependencyMapper.deleteById(id);
    }

    @Override
    public List<BizCrossTeamDependency> crossList(Long projectId, String status, Long toTeamId) {
        return crossMapper.selectDetail(projectId, status, toTeamId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addCross(WeightDto.CrossDependencyReq req) {
        if (refMapper.countProject(req.getProjectId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "项目不存在");
        }
        BizTask task = taskMapper.selectById(req.getTaskId());
        BizException.notNull(task, ResultCode.DATA_NOT_EXIST);
        if (!Objects.equals(task.getProjectId(), req.getProjectId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "任务不属于当前项目");
        }
        if (refMapper.countTeam(req.getFromTeamId()) == 0 || refMapper.countTeam(req.getToTeamId()) == 0) {
            throw new BizException(ResultCode.DATA_NOT_EXIST, "团队不存在");
        }
        if (Objects.equals(req.getFromTeamId(), req.getToTeamId())) {
            throw new BizException(ResultCode.PARAM_ERROR, "来源团队与目标团队不能相同");
        }
        BizCrossTeamDependency dep = new BizCrossTeamDependency();
        dep.setProjectId(req.getProjectId());
        dep.setTaskId(req.getTaskId());
        dep.setFromTeamId(req.getFromTeamId());
        dep.setToTeamId(req.getToTeamId());
        dep.setDescription(req.getDescription());
        dep.setStatus("PENDING");
        dep.setDelFlag(0);
        crossMapper.insert(dep);
        return dep.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleCross(Long id, String status) {
        if (!"CONFIRMED".equals(status) && !"REJECTED".equals(status)) {
            throw new BizException(ResultCode.PARAM_ERROR, "处理结果只能为 CONFIRMED 或 REJECTED");
        }
        BizCrossTeamDependency dep = crossMapper.selectById(id);
        BizException.notNull(dep, ResultCode.DATA_NOT_EXIST);
        if (!"PENDING".equals(dep.getStatus())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该依赖已处理");
        }
        BizCrossTeamDependency update = new BizCrossTeamDependency();
        update.setId(id);
        update.setStatus(status);
        update.setHandledBy(LoginHelper.getUsername());
        update.setHandledAt(LocalDateTime.now());
        crossMapper.updateById(update);
    }

    @Override
    public void deleteCross(Long id) {
        BizCrossTeamDependency dep = crossMapper.selectById(id);
        BizException.notNull(dep, ResultCode.DATA_NOT_EXIST);
        crossMapper.deleteById(id);
    }
}