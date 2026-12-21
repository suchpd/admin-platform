package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.company.admin.framework.datascope.DataScope;
import com.company.admin.system.domain.SysUser;
import com.company.admin.system.dto.request.SysUserQueryReq;
import com.company.admin.system.dto.response.SysUserResp;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper。
 * <p>分页查询标注了 {@link DataScope}，会自动追加数据范围条件。</p>
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 用户分页。SQL 见 resources/mapper/SysUserMapper.xml。
     */
    @DataScope(deptAlias = "u", userAlias = "u")
    IPage<SysUserResp> selectUserPage(IPage<SysUserResp> page, @Param("query") SysUserQueryReq query);

    @Select("SELECT * FROM sys_user WHERE username = #{username} AND del_flag = 0 LIMIT 1")
    SysUser selectByUsername(@Param("username") String username);

    @Select("SELECT COUNT(1) FROM sys_user WHERE dept_id = #{deptId} AND del_flag = 0")
    long countByDeptId(@Param("deptId") Long deptId);

    @Insert("""
            <script>
            INSERT INTO sys_user_role (user_id, role_id) VALUES
            <foreach collection="roleIds" item="roleId" separator=",">
                (#{userId}, #{roleId})
            </foreach>
            </script>
            """)
    int insertUserRoles(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    @Select("SELECT role_id FROM sys_user_role WHERE user_id = #{userId}")
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    @Delete("DELETE FROM sys_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);
}
