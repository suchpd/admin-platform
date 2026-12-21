package com.company.admin.system.service;

import com.company.admin.system.domain.SysDept;
import com.company.admin.system.dto.request.SysDeptSaveReq;

import java.util.List;

/**
 * 部门服务。
 * <p>部门树同时支撑组织架构管理、用户归属选择与角色数据范围配置，
 * 增删改后需保证 ancestors 祖级路径一致，否则"本部门及以下"的数据权限会算错。</p>
 */
public interface SysDeptService {

    /** 部门树（仅启用部门），供选择器使用 */
    List<SysDept> tree();

    /** 扁平部门列表（仅启用部门） */
    List<SysDept> list();

    /** 部门树（含停用），供组织架构管理页使用 */
    List<SysDept> treeAll();

    /** 新增部门，返回部门 ID */
    Long create(SysDeptSaveReq req);

    /** 修改部门 */
    void update(Long deptId, SysDeptSaveReq req);

    /** 删除部门 */
    void remove(Long deptId);
}
