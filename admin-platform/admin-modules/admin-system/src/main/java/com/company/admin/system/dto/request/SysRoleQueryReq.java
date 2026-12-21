package com.company.admin.system.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 角色分页查询条件。
 */
@Data
public class SysRoleQueryReq {

    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Integer pageSize = 10;

    /** 角色名称，模糊匹配 */
    private String roleName;

    /** 角色标识，模糊匹配 */
    private String roleKey;

    /** 0 正常 / 1 停用 */
    private Integer status;
}
