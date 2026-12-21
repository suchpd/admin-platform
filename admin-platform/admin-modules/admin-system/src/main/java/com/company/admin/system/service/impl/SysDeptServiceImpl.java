package com.company.admin.system.service.impl;

import com.company.admin.common.constant.Constants;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.common.util.TreeUtils;
import com.company.admin.system.domain.SysDept;
import com.company.admin.system.dto.request.SysDeptSaveReq;
import com.company.admin.system.mapper.SysDeptMapper;
import com.company.admin.system.mapper.SysUserMapper;
import com.company.admin.system.service.SysDeptService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 部门服务实现。
 * <p>ancestors 是"本部门及以下"数据权限的查询依据，父级一变就必须级联重算子孙，
 * 这里所有写操作都保证该字段始终与 parent_id 链路一致。</p>
 */
@Service
@RequiredArgsConstructor
public class SysDeptServiceImpl implements SysDeptService {

    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<SysDept> tree() {
        return buildTree(deptMapper.selectAllDepts());
    }

    @Override
    public List<SysDept> list() {
        return deptMapper.selectAllDepts();
    }

    @Override
    public List<SysDept> treeAll() {
        return buildTree(deptMapper.selectAllIncludeDisabled());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysDeptSaveReq req) {
        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        String ancestors = resolveAncestors(parentId);

        if (deptMapper.countByParentAndName(parentId, req.getDeptName(), null) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "同级下已存在同名部门");
        }
        if (StringUtils.hasText(req.getDeptCode()) && deptMapper.countByCode(req.getDeptCode(), null) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "部门编码已被占用");
        }

        SysDept dept = new SysDept();
        dept.setParentId(parentId);
        dept.setAncestors(ancestors);
        apply(dept, req);
        deptMapper.insert(dept);
        return dept.getDeptId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long deptId, SysDeptSaveReq req) {
        SysDept exist = deptMapper.selectById(deptId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);

        Long parentId = req.getParentId() == null ? 0L : req.getParentId();
        if (Objects.equals(parentId, deptId)) {
            throw new BizException(ResultCode.PARAM_ERROR, "上级部门不能选择自己");
        }
        checkNotDescendant(parentId, deptId);
        String newAncestors = resolveAncestors(parentId);

        if (deptMapper.countByParentAndName(parentId, req.getDeptName(), deptId) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "同级下已存在同名部门");
        }
        if (StringUtils.hasText(req.getDeptCode()) && deptMapper.countByCode(req.getDeptCode(), deptId) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "部门编码已被占用");
        }

        SysDept dept = new SysDept();
        dept.setDeptId(deptId);
        dept.setParentId(parentId);
        dept.setAncestors(newAncestors);
        apply(dept, req);
        deptMapper.updateById(dept);

        // 父级变了：子孙的 ancestors 前缀整体替换，否则数据权限查出来的范围是错的
        String oldPrefix = joinPath(exist.getAncestors(), deptId);
        String newPrefix = joinPath(newAncestors, deptId);
        if (!oldPrefix.equals(newPrefix)) {
            deptMapper.updateDescendantAncestors(oldPrefix, newPrefix);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long deptId) {
        SysDept exist = deptMapper.selectById(deptId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);

        if (deptMapper.countChildren(deptId) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "存在下级部门，请先删除子级");
        }
        if (userMapper.countByDeptId(deptId) > 0) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "该部门下还有用户，请先调整用户归属");
        }
        deptMapper.deleteById(deptId);
    }

    // ==================== 私有方法 ====================

    private List<SysDept> buildTree(List<SysDept> all) {
        all.forEach(dept -> dept.setChildren(null));
        return TreeUtils.build(all,
                SysDept::getDeptId,
                SysDept::getParentId,
                SysDept::getChildren,
                SysDept::setChildren,
                0L);
    }

    /**
     * 计算子部门的 ancestors：根部门为 "0"，其余为「父的 ancestors + 父 ID」。
     */
    private String resolveAncestors(Long parentId) {
        if (parentId == null || parentId == 0L) {
            return "0";
        }
        SysDept parent = deptMapper.selectById(parentId);
        if (parent == null) {
            throw new BizException(ResultCode.PARAM_ERROR, "上级部门不存在");
        }
        return joinPath(parent.getAncestors(), parentId);
    }

    /** 把 ancestors 与一个 ID 拼成路径，避免出现 "0,,100" 这类空段 */
    private String joinPath(String ancestors, Long id) {
        String base = StringUtils.hasText(ancestors) ? ancestors : "0";
        return base + "," + id;
    }

    /**
     * 上级部门不能是自己的子孙，否则父子关系成环。
     */
    private void checkNotDescendant(Long parentId, Long selfId) {
        if (parentId == null || parentId == 0L) {
            return;
        }
        List<Long> visited = new ArrayList<>();
        Long cursor = parentId;
        while (cursor != null && cursor != 0L && !visited.contains(cursor)) {
            if (Objects.equals(cursor, selfId)) {
                throw new BizException(ResultCode.PARAM_ERROR, "上级部门不能选择自己的下级部门");
            }
            visited.add(cursor);
            SysDept node = deptMapper.selectById(cursor);
            cursor = node == null ? null : node.getParentId();
        }
    }

    private void apply(SysDept dept, SysDeptSaveReq req) {
        dept.setDeptName(req.getDeptName());
        dept.setDeptCode(StringUtils.hasText(req.getDeptCode()) ? req.getDeptCode() : null);
        dept.setOrderNum(req.getOrderNum() == null ? 0 : req.getOrderNum());
        dept.setLeader(req.getLeader());
        dept.setPhone(req.getPhone());
        dept.setEmail(req.getEmail());
        dept.setStatus(req.getStatus() == null ? Constants.STATUS_NORMAL : req.getStatus());
    }
}
