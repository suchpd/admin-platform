package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 部门新增 / 修改入参。
 */
@Data
public class SysDeptSaveReq {

    /** 父部门 ID，根为 0 */
    private Long parentId = 0L;

    @NotBlank(message = "部门名称不能为空")
    @Size(max = 50, message = "部门名称不能超过 50 个字符")
    private String deptName;

    /** 部门编码，全局唯一，可为空 */
    @Size(max = 64, message = "部门编码不能超过 64 个字符")
    private String deptCode;

    private Integer orderNum = 0;

    @Size(max = 30, message = "负责人不能超过 30 个字符")
    private String leader;

    @Size(max = 20, message = "联系电话不能超过 20 个字符")
    private String phone;

    @Size(max = 64, message = "邮箱不能超过 64 个字符")
    private String email;

    /** 0 正常 / 1 停用 */
    private Integer status = 0;
}
