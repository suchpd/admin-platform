package com.company.admin.system.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 用户分页查询条件。
 */
@Data
public class SysUserQueryReq {

    @Min(value = 1, message = "页码从 1 开始")
    private Integer pageNum = 1;

    @Min(value = 1, message = "每页条数不能小于 1")
    @Max(value = 200, message = "每页条数不能超过 200")
    private Integer pageSize = 10;

    /** 账号，模糊匹配 */
    private String username;

    /** 姓名，模糊匹配 */
    private String nickname;

    private Long deptId;

    /** 0 正常 / 1 停用 */
    private Integer status;
}
