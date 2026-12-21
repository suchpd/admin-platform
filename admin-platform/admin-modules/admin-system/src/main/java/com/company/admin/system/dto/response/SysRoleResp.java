package com.company.admin.system.dto.response;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色出参。
 */
@Data
public class SysRoleResp {

    private Long roleId;

    private String roleName;

    private String roleKey;

    private Integer roleSort;

    /** 数据范围编码 */
    private Integer dataScope;

    /** 数据范围中文，前端直接展示 */
    private String dataScopeDesc;

    private Integer status;

    private String remark;

    private LocalDateTime createTime;

    /** 已分配的菜单 ID，仅详情接口返回 */
    private List<Long> menuIds;

    /** 自定义数据范围的部门 ID，仅详情接口返回 */
    private List<Long> deptIds;
}
