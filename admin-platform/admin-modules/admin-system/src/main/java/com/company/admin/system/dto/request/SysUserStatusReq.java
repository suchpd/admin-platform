package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 启停用用户请求。
 */
@Data
public class SysUserStatusReq {

    /** 0 正常 / 1 停用 */
    @NotNull(message = "状态不能为空")
    private Integer status;
}