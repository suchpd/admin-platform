package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.system.domain.SysRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 角色 Mapper。
 * <p>关联表（sys_role_menu / sys_role_dept）没有独立实体，操作统一放在这里。</p>
 */
@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询用户拥有的启用角色，登录时构建权限上下文用。
     */
    @Select("""
            SELECT r.role_id, r.role_key, r.data_scope, r.role_name
            FROM sys_role r
            INNER JOIN sys_user_role ur ON r.role_id = ur.role_id
            WHERE ur.user_id = #{userId}
              AND r.status = 0
              AND r.del_flag = 0
            """)
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);

    /**
     * 角色下是否还有用户，删除前校验。
     */
    @Select("SELECT COUNT(1) FROM sys_user_role WHERE role_id = #{roleId}")
    long countUserByRoleId(@Param("roleId") Long roleId);

    // ==================== 角色-菜单 ====================

    @Select("SELECT menu_id FROM sys_role_menu WHERE role_id = #{roleId}")
    List<Long> selectMenuIdsByRoleId(@Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_menu WHERE role_id = #{roleId}")
    int deleteRoleMenus(@Param("roleId") Long roleId);

    @Insert("""
            <script>
            INSERT INTO sys_role_menu (role_id, menu_id) VALUES
            <foreach collection="menuIds" item="menuId" separator=",">
                (#{roleId}, #{menuId})
            </foreach>
            </script>
            """)
    int insertRoleMenus(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds);

    // ==================== 角色-部门（自定义数据范围） ====================

    @Select("SELECT dept_id FROM sys_role_dept WHERE role_id = #{roleId}")
    List<Long> selectDeptIdsByRoleId(@Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_dept WHERE role_id = #{roleId}")
    int deleteRoleDepts(@Param("roleId") Long roleId);

    @Insert("""
            <script>
            INSERT INTO sys_role_dept (role_id, dept_id) VALUES
            <foreach collection="deptIds" item="deptId" separator=",">
                (#{roleId}, #{deptId})
            </foreach>
            </script>
            """)
    int insertRoleDepts(@Param("roleId") Long roleId, @Param("deptIds") List<Long> deptIds);

    // ==================== 唯一性校验 ====================

    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_role
            WHERE role_name = #{roleName} AND del_flag = 0
            <if test="excludeId != null">AND role_id != #{excludeId}</if>
            </script>
            """)
    long countByRoleName(@Param("roleName") String roleName, @Param("excludeId") Long excludeId);

    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_role
            WHERE role_key = #{roleKey} AND del_flag = 0
            <if test="excludeId != null">AND role_id != #{excludeId}</if>
            </script>
            """)
    long countByRoleKey(@Param("roleKey") String roleKey, @Param("excludeId") Long excludeId);
}
