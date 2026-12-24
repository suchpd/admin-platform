package com.company.admin.system.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.system.dto.request.SysUserChangePasswordReq;
import com.company.admin.system.dto.request.SysUserCreateReq;
import com.company.admin.system.dto.request.SysUserQueryReq;
import com.company.admin.system.dto.request.SysUserResetPasswordReq;
import com.company.admin.system.dto.request.SysUserStatusReq;
import com.company.admin.system.dto.request.SysUserUpdateReq;
import com.company.admin.system.dto.response.SysUserOptionResp;
import com.company.admin.system.dto.response.SysUserResp;

import java.util.List;

/**
 * 用户服务。
 */
public interface SysUserService {

    /** 分页查询，自动受数据权限约束 */
    PageResult<SysUserResp> page(SysUserQueryReq req);

    /** 新增用户并分配角色 */
    Long create(SysUserCreateReq req);

    /** 查询用户已分配的角色 ID */
    List<Long> roleIds(Long userId);

    /** 重新分配用户角色，全量覆盖 */
    void assignRoles(Long userId, List<Long> roleIds);

    /** 编辑用户基础信息 */
    void update(Long userId, SysUserUpdateReq req);

    /** 删除用户（逻辑删除） */
    void remove(List<Long> userIds);

    /** 启停用用户 */
    void changeStatus(Long userId, SysUserStatusReq req);

    /** 管理员重置指定用户密码 */
    void resetPassword(Long userId, SysUserResetPasswordReq req);

    /** 当前登录用户修改自己的密码 */
    void changePassword(SysUserChangePasswordReq req);

    /** 人员下拉选项 */
    List<SysUserOptionResp> options(String keyword);
}
