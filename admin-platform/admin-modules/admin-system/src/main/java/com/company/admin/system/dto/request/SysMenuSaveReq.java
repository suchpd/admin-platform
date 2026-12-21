package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 菜单新增 / 修改入参。
 */
@Data
public class SysMenuSaveReq {

    /** 父菜单 ID，根为 0 */
    private Long parentId = 0L;

    @NotBlank(message = "菜单名称不能为空")
    @Size(max = 50, message = "菜单名称不能超过 50 个字符")
    private String menuName;

    private Integer orderNum = 0;

    /** 路由地址，按钮类型可为空 */
    @Size(max = 200, message = "路由地址不能超过 200 个字符")
    private String path;

    /** 前端组件路径，如 system/role/index */
    @Size(max = 255, message = "组件路径不能超过 255 个字符")
    private String component;

    /** M 目录 / C 菜单 / F 按钮 */
    @NotBlank(message = "菜单类型不能为空")
    @Pattern(regexp = "^[MCF]$", message = "菜单类型只能是 M、C、F")
    private String menuType;

    /** 0 显示 / 1 隐藏 */
    private Integer visible = 0;

    /** 0 正常 / 1 停用 */
    private Integer status = 0;

    /** 权限标识，如 system:role:add */
    @Size(max = 100, message = "权限标识不能超过 100 个字符")
    private String perms;

    @Size(max = 100, message = "图标不能超过 100 个字符")
    private String icon;
}
