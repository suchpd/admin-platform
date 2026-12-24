package com.company.admin.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.company.admin.common.constant.Constants;
import com.company.admin.common.core.PageResult;
import com.company.admin.common.enums.ResultCode;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.framework.security.TokenService;
import com.company.admin.system.domain.SysUser;
import com.company.admin.system.dto.request.SysUserChangePasswordReq;
import com.company.admin.system.dto.request.SysUserCreateReq;
import com.company.admin.system.dto.request.SysUserQueryReq;
import com.company.admin.system.dto.request.SysUserResetPasswordReq;
import com.company.admin.system.dto.request.SysUserStatusReq;
import com.company.admin.system.dto.request.SysUserUpdateReq;
import com.company.admin.system.dto.response.SysUserOptionResp;
import com.company.admin.system.dto.response.SysUserResp;
import com.company.admin.system.mapper.SysUserMapper;
import com.company.admin.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, SysUserUpdateReq req) {
        SysUser exist = userMapper.selectById(userId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (req.getStatus() != null && req.getStatus() == Constants.STATUS_DISABLE
                && (Objects.equals(userId, Constants.SUPER_ADMIN_USER_ID)
                || Objects.equals(userId, LoginHelper.getUserId()))) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "超级管理员或当前登录账号不允许停用");
        }

        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setNickname(req.getNickname());
        user.setDeptId(req.getDeptId());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setSex(req.getSex());
        user.setRemark(req.getRemark());
        if (req.getStatus() != null) {
            user.setStatus(req.getStatus());
        }
        userMapper.updateById(user);

        if (req.getStatus() != null && req.getStatus() == Constants.STATUS_DISABLE) {
            tokenService.kickUser(userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Long currentUserId = LoginHelper.getUserId();
        for (Long userId : userIds) {
            SysUser user = userMapper.selectById(userId);
            if (user == null) {
                continue;
            }
            if (Objects.equals(userId, Constants.SUPER_ADMIN_USER_ID)) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "超级管理员账号不允许删除");
            }
            if (Objects.equals(userId, currentUserId)) {
                throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "不允许删除当前登录账号");
            }
            userMapper.deleteUserRoles(userId);
            userMapper.deleteById(userId);
            tokenService.kickUser(userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeStatus(Long userId, SysUserStatusReq req) {
        SysUser exist = userMapper.selectById(userId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        Integer status = req.getStatus();
        if (status == null || (status != Constants.STATUS_NORMAL && status != Constants.STATUS_DISABLE)) {
            throw new BizException(ResultCode.PARAM_ERROR, "状态值不合法");
        }
        if (status == Constants.STATUS_DISABLE
                && (Objects.equals(userId, Constants.SUPER_ADMIN_USER_ID)
                || Objects.equals(userId, LoginHelper.getUserId()))) {
            throw new BizException(ResultCode.OPERATION_NOT_ALLOWED, "超级管理员或当前登录账号不允许停用");
        }
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setStatus(status);
        userMapper.updateById(update);
        if (status == Constants.STATUS_DISABLE) {
            tokenService.kickUser(userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long userId, SysUserResetPasswordReq req) {
        SysUser exist = userMapper.selectById(userId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setPassword(passwordEncoder.encode(req.getPassword()));
        update.setPwdUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        tokenService.kickUser(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(SysUserChangePasswordReq req) {
        Long userId = LoginHelper.getUserId();
        BizException.isTrue(userId != null, "登录状态异常");
        SysUser exist = userMapper.selectById(userId);
        BizException.notNull(exist, ResultCode.DATA_NOT_EXIST);
        if (!passwordEncoder.matches(req.getOldPassword(), exist.getPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR, "原密码不正确");
        }
        if (req.getOldPassword().equals(req.getNewPassword())) {
            throw new BizException(ResultCode.PARAM_ERROR, "新密码不能与原密码相同");
        }
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setPassword(passwordEncoder.encode(req.getNewPassword()));
        update.setPwdUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
        tokenService.kickUser(userId);
    }

    @Override
    public List<SysUserOptionResp> options(String keyword) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getStatus, Constants.STATUS_NORMAL)
                .and(StringUtils.hasText(keyword), w -> w
                        .like(SysUser::getNickname, keyword)
                        .or()
                        .like(SysUser::getUsername, keyword))
                .orderByAsc(SysUser::getUserId)
                .last("LIMIT 50");
        return userMapper.selectList(wrapper).stream().map(u -> {
            SysUserOptionResp resp = new SysUserOptionResp();
            resp.setUserId(u.getUserId());
            resp.setUsername(u.getUsername());
            resp.setNickname(u.getNickname());
            resp.setDeptId(u.getDeptId());
            return resp;
        }).toList();
    }
}
