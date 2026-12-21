package com.company.admin.system.service;

import com.company.admin.common.core.PageResult;
import com.company.admin.system.dto.request.SysRoleQueryReq;
import com.company.admin.system.dto.request.SysRoleSaveReq;
import com.company.admin.system.dto.response.SysRoleResp;

import java.util.List;

/**
 * 角色服务。
 */
public interface SysRoleService {

    /** 分页查询角色 */
    PageResult<SysRoleResp> page(SysRoleQueryReq req);

    /** 角色详情，含已分配的菜单与部门 */
    SysRoleResp detail(Long roleId);

    /** 新增角色并保存功能权限、数据范围 */
    Long create(SysRoleSaveReq req);

    /** 修改角色，保存后强制关联用户重新登录 */
    void update(Long roleId, SysRoleSaveReq req);

    /** 批量删除，角色下有用户时拒绝 */
    void remove(List<Long> roleIds);

    /** 启用中的角色列表，供用户分配角色下拉使用 */
    List<SysRoleResp> listEnabled();
}
