package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.system.domain.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单 Mapper。
 * <p>sys_menu 一张表同时承载目录、菜单、按钮，权限标识（perms）也在这里。</p>
 */
@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /**
     * 查询用户拥有的按钮级权限标识集合。
     */
    @Select("""
            SELECT DISTINCT m.perms
            FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.menu_id = rm.menu_id
            INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
              AND m.status = 0
              AND m.perms IS NOT NULL
              AND m.perms <> ''
            """)
    List<String> selectPermsByUserId(@Param("userId") Long userId);

    /**
     * 查询用户可见的目录与菜单，用于生成动态路由。
     */
    @Select("""
            SELECT DISTINCT m.*
            FROM sys_menu m
            INNER JOIN sys_role_menu rm ON m.menu_id = rm.menu_id
            INNER JOIN sys_user_role ur ON rm.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
              AND m.menu_type IN ('M', 'C')
              AND m.status = 0
            ORDER BY m.parent_id, m.order_num
            """)
    List<SysMenu> selectMenusByUserId(@Param("userId") Long userId);

    /**
     * 超级管理员查询全量菜单。
     */
    @Select("""
            SELECT * FROM sys_menu
            WHERE menu_type IN ('M', 'C') AND status = 0
            ORDER BY parent_id, order_num
            """)
    List<SysMenu> selectAllMenus();

    /**
     * 全量菜单（含按钮），角色分配权限树、菜单管理页使用。
     */
    @Select("SELECT * FROM sys_menu ORDER BY parent_id, order_num, menu_id")
    List<SysMenu> selectAllWithButtons();

    /**
     * 是否存在子菜单，删除前校验。
     */
    @Select("SELECT COUNT(1) FROM sys_menu WHERE parent_id = #{menuId}")
    long countChildren(@Param("menuId") Long menuId);

    /**
     * 是否已被角色引用，删除前校验。
     */
    @Select("SELECT COUNT(1) FROM sys_role_menu WHERE menu_id = #{menuId}")
    long countRoleRef(@Param("menuId") Long menuId);

    /**
     * 同一父节点下菜单名称是否重复。
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_menu
            WHERE parent_id = #{parentId} AND menu_name = #{menuName}
            <if test="excludeId != null">AND menu_id != #{excludeId}</if>
            </script>
            """)
    long countByParentAndName(@Param("parentId") Long parentId,
                              @Param("menuName") String menuName,
                              @Param("excludeId") Long excludeId);
}
