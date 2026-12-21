package com.company.admin.system.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.system.dto.request.SysUserCreateReq;
import com.company.admin.system.dto.request.SysUserQueryReq;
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
}
