package com.company.admin.project.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.company.admin.api.task.ProgressRollupApi;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.common.util.TreeUtils;
import com.company.admin.project.domain.BizModule;
import com.company.admin.project.dto.ProjectDto;
import com.company.admin.project.mapper.BizModuleMapper;
import com.company.admin.project.mapper.BizProjectMapper;
import com.company.admin.project.service.ModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 模块树服务实现：最多 4 级，叶子节点才可挂任务。
 */
@Service
@RequiredArgsConstructor
public class ModuleServiceImpl implements ModuleService {

    private static final int MAX_LEVEL = 4;

    private final BizModuleMapper moduleMapper;
    private final BizProjectMapper projectMapper;
    private final ProgressRollupApi progressRollupApi;

    @Override
    public List<BizModule> tree(Long projectId) {
        List<BizModule> all = moduleMapper.selectList(new LambdaQueryWrapper<BizModule>()
                .eq(BizModule::getProjectId, projectId)
                .orderByAsc(BizModule::getSortOrder)
                .orderByAsc(BizModule::getId));
        return TreeUtils.build(all, BizModule::getId, BizModule::getParentId,
                BizModule::getChildren, BizModule::setChildren, 0L);
    }

    @Override
    public List<BizModule> leaves(Long projectId) {
        List<BizModule> all = moduleMapper.selectList(new LambdaQueryWrapper<BizModule>()
                .eq(BizModule::getProjectId, projectId)
                .orderByAsc(BizModule::getSortOrder)
                .orderByAsc(BizModule::getId));
        Set<Long> parentIds = new HashSet<>();
        all.forEach(m -> {
            if (m.getParentId() != null && m.getParentId() != 0L) {
                parentIds.add(m.getParentId());
            }
        });
        return all.stream().filter(m -> !parentIds.contains(m.getId())).toList();
    }

    @Override
    public BizModule detail(Long id) {
        BizModule module = moduleMapper.selectById(id);
        BizException.notNull(module, ResultCode.DATA_NOT_EXIST);
        return module;
    }

    @Override
    public boolean canAddChild(Long id) {
        BizModule module = moduleMapper.selectById(id);
        return module != null && module.getLevel() != null && module.getLevel() < MAX_LEVEL;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(ProjectDto.ModuleSaveReq req) {
        if (req.getProjectId() == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "项目不能为空");
        }
        BizException.notNull(projectMapper.selectById(req.getProjectId()), ResultCode.DATA_NOT_EXIST);
        if (!StringUtils.hasText(req.getName())) {
            throw new BizException(ResultCode.PARAM_ERROR, "模块名称不能为空");
        }
        long parentId = req.getParentId() == null ? 0L : req.getParentId();
        int level = 1;
        if (parentId != 0L) {
            BizModule parent = moduleMapper.selectById(parentId);
            BizException.notNull(parent, ResultCode.DATA_NOT_EXIST);
            if (!Objects.equals(parent.getProjectId(), req.getProjectId())) {
                throw new BizException(ResultCode.PARAM_ERROR, "父模块不属于当前项目");
            }
            if (parent.getLevel() >= MAX_LEVEL) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "模块层级最多 4 级，末级下不能再添加子模块");
            }
            long childCount = moduleMapper.selectCount(new LambdaQueryWrapper<BizModule>()
                    .eq(BizModule::getParentId, parentId));
            if (childCount == 0 && moduleMapper.countTasksByModule(parentId) > 0) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该模块下已挂任务，不能再添加子模块");
            }
            level = parent.getLevel() + 1;
        }
        long dup = moduleMapper.selectCount(new LambdaQueryWrapper<BizModule>()
                .eq(BizModule::getProjectId, req.getProjectId())
                .eq(BizModule::getParentId, parentId)
                .eq(BizModule::getName, req.getName()));
        if (dup > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "同级下已存在同名模块");
        }
        BizModule module = new BizModule();
        module.setProjectId(req.getProjectId());
        module.setParentId(parentId);
        module.setName(req.getName());
        module.setLevel(level);
        module.setPhase(req.getPhase());
        module.setDescription(req.getDescription());
        module.setSortOrder(req.getSortOrder() == null ? 0 : req.getSortOrder());
        module.setProgress(BigDecimal.ZERO);
        module.setTotalTasks(0);
        module.setCompletedTasks(0);
        module.setTotalHours(BigDecimal.ZERO);
        module.setCompletedHours(BigDecimal.ZERO);
        module.setDelFlag(0);
        moduleMapper.insert(module);
        return module.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, ProjectDto.ModuleSaveReq req) {
        BizModule exist = moduleMapper.selectById(id);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        BizModule update = new BizModule();
        update.setId(id);
        if (StringUtils.hasText(req.getName())) {
            update.setName(req.getName());
        }
        update.setPhase(req.getPhase());
        update.setDescription(req.getDescription());
        if (req.getSortOrder() != null) {
            update.setSortOrder(req.getSortOrder());
        }
        moduleMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void move(Long id, ProjectDto.ModuleMoveReq req) {
        BizModule module = moduleMapper.selectById(id);
        BizException.notNull(module, ResultCode.DATA_NOT_EXIST);
        long newParentId = req.getNewParentId() == null ? 0L : req.getNewParentId();
        if (newParentId == id) {
            throw new BizException(ResultCode.PARAM_ERROR, "不能移动到自身下面");
        }
        // 收集整棵子树
        List<BizModule> all = moduleMapper.selectList(new LambdaQueryWrapper<BizModule>()
                .eq(BizModule::getProjectId, module.getProjectId()));
        Map<Long, List<BizModule>> childMap = new HashMap<>();
        all.forEach(m -> childMap.computeIfAbsent(m.getParentId(), k -> new ArrayList<>()).add(m));
        List<Long> subtreeIds = new ArrayList<>();
        Deque<BizModule> queue = new ArrayDeque<>();
        queue.add(module);
        int maxSubLevel = module.getLevel();
        while (!queue.isEmpty()) {
            BizModule cur = queue.poll();
            subtreeIds.add(cur.getId());
            maxSubLevel = Math.max(maxSubLevel, cur.getLevel());
            List<BizModule> children = childMap.get(cur.getId());
            if (children != null) {
                queue.addAll(children);
            }
        }
        if (subtreeIds.contains(newParentId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "不能移动到自己的子模块下面");
        }
        int newLevel = 1;
        if (newParentId != 0L) {
            BizModule parent = moduleMapper.selectById(newParentId);
            BizException.notNull(parent, ResultCode.DATA_NOT_EXIST);
            if (!Objects.equals(parent.getProjectId(), module.getProjectId())) {
                throw new BizException(ResultCode.PARAM_ERROR, "目标父模块不属于当前项目");
            }
            long childCount = moduleMapper.selectCount(new LambdaQueryWrapper<BizModule>()
                    .eq(BizModule::getParentId, newParentId));
            if (childCount == 0 && moduleMapper.countTasksByModule(newParentId) > 0) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "目标模块下已挂任务，不能再添加子模块");
            }
            newLevel = parent.getLevel() + 1;
        }
        int delta = newLevel - module.getLevel();
        if (maxSubLevel + delta > MAX_LEVEL) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "移动后模块层级将超过 4 级");
        }
        BizModule update = new BizModule();
        update.setId(id);
        update.setParentId(newParentId);
        if (req.getSortOrder() != null) {
            update.setSortOrder(req.getSortOrder());
        }
        moduleMapper.updateById(update);
        if (delta != 0) {
            moduleMapper.shiftLevels(module.getProjectId(), subtreeIds, delta);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        BizModule module = moduleMapper.selectById(id);
        BizException.notNull(module, ResultCode.DATA_NOT_EXIST);
        long children = moduleMapper.selectCount(new LambdaQueryWrapper<BizModule>().eq(BizModule::getParentId, id));
        if (children > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "存在子模块，请先删除子模块");
        }
        if (moduleMapper.countTasksByModule(id) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该模块下还有任务，请先调整任务归属");
        }
        moduleMapper.deleteById(id);
    }

    @Override
    public void refreshStats(Long projectId) {
        progressRollupApi.refreshProject(projectId);
    }
}