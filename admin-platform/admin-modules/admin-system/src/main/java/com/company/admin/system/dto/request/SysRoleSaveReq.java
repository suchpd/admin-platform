package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 角色新增 / 修改入参。
 * <p>菜单与部门按"全量覆盖"处理：传什么就保存什么，不传表示清空。</p>
 */
@Data
public class SysRoleSaveReq {

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 30, message = "角色名称不能超过 30 个字符")
    private String roleName;

    @NotBlank(message = "角色标识不能为空")
    @Size(max = 100, message = "角色标识不能超过 100 个字符")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_:]*$", message = "角色标识只能由字母、数字、下划线、冒号组成，且以字母开头")
    private String roleKey;

    private Integer roleSort = 0;

    /** 数据范围：1 全部 / 2 自定义 / 3 本部门 / 4 本部门及以下 / 5 仅本人 */
    private Integer dataScope = 5;

    /** 0 正常 / 1 停用 */
    private Integer status = 0;

    @Size(max = 500, message = "备注不能超过 500 个字符")
    private String remark;

    /** 功能权限：勾选的菜单与按钮 ID 集合 */
    private List<Long> menuIds;

    /** 自定义数据范围：可见部门 ID 集合，仅 dataScope = 2 时生效 */
    private List<Long> deptIds;
}
