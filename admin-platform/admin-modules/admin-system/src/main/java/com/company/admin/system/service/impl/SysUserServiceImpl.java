package com.company.admin.system.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.constant.Constants;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.TokenService;
import com.company.admin.system.domain.SysUser;
import com.company.admin.system.dto.request.SysUserCreateReq;
import com.company.admin.system.dto.request.SysUserQueryReq;
import com.company.admin.system.dto.response.SysUserResp;
import com.company.admin.system.mapper.SysUserMapper;
import com.company.admin.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * 用户服务实现。
 */
@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Override
    public PageResult<SysUserResp> page(SysUserQueryReq req) {
        Page<SysUserResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        IPage<SysUserResp> result = userMapper.selectUserPage(page, req);
        return PageResult.of(result.getRecords(), result.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(SysUserCreateReq req) {
        if (userMapper.selectByUsername(req.getUsername()) != null) {
            throw new BizException(ResultCode.DATA_DUPLICATE, "账号已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setNickname(req.getNickname());
        user.setDeptId(req.getDeptId());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setSex(req.getSex());
        user.setStatus(req.getStatus() == null ? 0 : req.getStatus());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setPwdUpdateTime(java.time.LocalDateTime.now());
        user.setRemark(req.getRemark());
        user.setDelFlag(0);
        userMapper.insert(user);

        if (req.getRoleIds() != null && !req.getRoleIds().isEmpty()) {
            userMapper.insertUserRoles(user.getUserId(), req.getRoleIds());
        }
        return user.getUserId();
    }

    @Override
    public List<Long> roleIds(Long userId) {
        return userMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long userId, List<Long> roleIds) {
        SysUser user = userMapper.selectById(userId);
        BizException.notNull(user, ResultCode.DATA_NOT_EXIST);
        // 超管账号的角色是兜底，摘掉会直接把人锁在系统外
        if (Objects.equals(userId, Constants.SUPER_ADMIN_USER_ID)) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "超级管理员账号的角色不允许修改");
        }
        userMapper.deleteUserRoles(userId);
        if (roleIds != null && !roleIds.isEmpty()) {
            userMapper.insertUserRoles(userId, roleIds.stream().distinct().toList());
        }
        // 角色变了，旧会话里的权限已经不对，直接踢下线
        tokenService.kickUser(userId);
    }
}
