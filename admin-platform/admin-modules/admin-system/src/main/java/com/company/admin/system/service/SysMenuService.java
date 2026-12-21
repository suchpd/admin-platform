package com.company.admin.system.service;

import com.company.admin.system.domain.SysMenu;
import com.company.admin.system.dto.request.SysMenuSaveReq;

import java.util.List;

/**
 * 菜单服务。
 */
public interface SysMenuService {

    /** 全量菜单树（含按钮），角色分配权限使用 */
    List<SysMenu> tree();

    /** 扁平全量菜单，菜单管理表格使用 */
    List<SysMenu> list();

    Long create(SysMenuSaveReq req);

    void update(Long menuId, SysMenuSaveReq req);

    void remove(Long menuId);
}
