package com.company.admin.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 菜单与功能权限实体，对应 sys_menu。
 * <p>menuType：M 目录、C 菜单、F 按钮。按钮不参与路由，只贡献 perms。</p>
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(value = "menu_id", type = IdType.AUTO)
    private Long menuId;

    private String menuName;

    private Long parentId;

    private Integer orderNum;

    private String path;

    private String component;

    /** M 目录 / C 菜单 / F 按钮 */
    private String menuType;

    /** 0 显示 / 1 隐藏 */
    private Integer visible;

    /** 0 正常 / 1 停用 */
    private Integer status;

    /** 权限标识，如 system:user:add */
    private String perms;

    private String icon;

    private LocalDateTime createTime;

    /** 树形组装用，不落库 */
    @TableField(exist = false)
    private List<SysMenu> children;
}
