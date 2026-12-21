package com.company.admin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.constant.Constants;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.DataScopeType;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.TokenService;
import com.company.admin.system.domain.SysRole;
import com.company.admin.system.dto.request.SysRoleQueryReq;
import com.company.admin.system.dto.request.SysRoleSaveReq;
import com.company.admin.system.dto.response.SysRoleResp;
import com.company.admin.system.mapper.SysRoleMapper;
import com.company.admin.system.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * 角色服务实现。
 *
 * <p>三条硬约束：超级管理员角色不可改不可删；角色下有用户不可删；
 * 权限变更后必须让关联用户重新登录，否则旧会话使用的还是老权限。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {

    private final SysRoleMapper roleMapper;
    private final TokenService tokenService;

    @Override
    public PageResult<SysRoleResp> page(SysRoleQueryReq req) {
        Page<SysRole> page = new Page<>(req.getPageNum(), req.getPageSize());
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .like(StringUtils.hasText(req.getRoleName()), SysRole::getRoleName, req.getRoleName())
                .like(StringUtils.hasText(req.getRoleKey()), SysRole::getRoleKey, req.getRoleKey())
                .eq(req.getStatus() != null, SysRole::getStatus, req.getStatus())
                .orderByAsc(SysRole::getRoleSort)
                .orderByAsc(SysRole::getRoleId);
        IPage<SysRole> result = roleMapper.selectPage(page, wrapper);
        List<SysRoleResp> rows = result.getRecords().stream().map(this::toResp).toList();
        return PageResult.of(rows, result.getTotal());
    }

    @Override
    public SysRoleResp detail(Long roleId) {
        SysRole role = roleMapper.selectById(roleId);
        BizException.notNull(role, ResultCode.DATA_NOT_EXIST);
        SysRoleResp resp = toResp(role);
        resp.setMenuIds(roleMapper.selectMenuIdsByRoleId(roleId));
        resp.setDeptIds(roleMapper.selectDeptIdsByRoleId(roleId));
        return resp;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysRoleSaveReq req) {
        checkUnique(req, null);

        SysRole role = new SysRole();
        apply(role, req);
        role.setDelFlag(Constants.DEL_FLAG_NORMAL);
        roleMapper.insert(role);

        saveRelations(role.getRoleId(), req);
        log.info("新增角色成功: roleId={}, roleKey={}", role.getRoleId(), req.getRoleKey());
        return role.getRoleId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long roleId, SysRoleSaveReq req) {
        SysRole exist = roleMapper.selectById(roleId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        checkAdminRole(exist);
        checkUnique(req, roleId);

        SysRole role = new SysRole();
        role.setRoleId(roleId);
        apply(role, req);
        roleMapper.updateById(role);

        roleMapper.deleteRoleMenus(roleId);
        roleMapper.deleteRoleDepts(roleId);
        saveRelations(roleId, req);

        int kicked = tokenService.kickUsersByRoleId(roleId);
        log.info("修改角色: roleId={}, 强制下线会话数={}", roleId, kicked);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(List<Long> roleIds) {
        for (Long roleId : roleIds) {
            SysRole role = roleMapper.selectById(roleId);
            if (role == null) {
                continue;
            }
            checkAdminRole(role);
            if (roleMapper.countUserByRoleId(roleId) > 0) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED,
                        String.format("角色[%s]下还有用户，请先解除关联", role.getRoleName()));
            }
            roleMapper.deleteById(roleId);
            roleMapper.deleteRoleMenus(roleId);
            roleMapper.deleteRoleDepts(roleId);
            tokenService.kickUsersByRoleId(roleId);
        }
    }

    @Override
    public List<SysRoleResp> listEnabled() {
        List<SysRole> roles = roleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getStatus, Constants.STATUS_NORMAL)
                .orderByAsc(SysRole::getRoleSort));
        return roles.stream().map(this::toResp).toList();
    }

    // ==================== 私有方法 ====================

    /** 超级管理员角色是兜底角色，不允许改权限或删除，否则可能把自己锁在门外 */
    private void checkAdminRole(SysRole role) {
        if (Objects.equals(role.getRoleId(), 1L)
                || Constants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey())) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "超级管理员角色不允许修改或删除");
        }
    }

    private void checkUnique(SysRoleSaveReq req, Long excludeId) {
        if (roleMapper.countByRoleName(req.getRoleName(), excludeId) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "角色名称已存在");
        }
        if (roleMapper.countByRoleKey(req.getRoleKey(), excludeId) > 0) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "角色标识已存在");
        }
    }

    private void apply(SysRole role, SysRoleSaveReq req) {
        role.setRoleName(req.getRoleName());
        role.setRoleKey(req.getRoleKey());
        role.setRoleSort(req.getRoleSort() == null ? 0 : req.getRoleSort());
        role.setDataScope(req.getDataScope() == null ? DataScopeType.SELF.getCode() : req.getDataScope());
        role.setStatus(req.getStatus() == null ? Constants.STATUS_NORMAL : req.getStatus());
        role.setRemark(req.getRemark());
    }

    private void saveRelations(Long roleId, SysRoleSaveReq req) {
        if (req.getMenuIds() != null && !req.getMenuIds().isEmpty()) {
            roleMapper.insertRoleMenus(roleId, req.getMenuIds().stream().distinct().toList());
        }
        // 只有"自定义"数据范围才需要部门明细，其他范围留着是脏数据
        boolean custom = Objects.equals(req.getDataScope(), DataScopeType.CUSTOM.getCode());
        if (custom && req.getDeptIds() != null && !req.getDeptIds().isEmpty()) {
            roleMapper.insertRoleDepts(roleId, req.getDeptIds().stream().distinct().toList());
        }
    }

    private SysRoleResp toResp(SysRole role) {
        SysRoleResp resp = new SysRoleResp();
        resp.setRoleId(role.getRoleId());
        resp.setRoleName(role.getRoleName());
        resp.setRoleKey(role.getRoleKey());
        resp.setRoleSort(role.getRoleSort());
        resp.setDataScope(role.getDataScope());
        resp.setDataScopeDesc(DataScopeType.of(role.getDataScope()).getDesc());
        resp.setStatus(role.getStatus());
        resp.setRemark(role.getRemark());
        resp.setCreateTime(role.getCreateTime());
        return resp;
    }
}
