package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.system.domain.SysDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 部门 Mapper。
 */
@Mapper
public interface SysDeptMapper extends BaseMapper<SysDept> {

    /**
     * 查询全部启用部门，按层级顺序返回，供前端组装部门树。
     * <p>选择器（用户归属、角色数据范围）只应看到启用部门，停用的不给选。</p>
     */
    @Select("""
            SELECT * FROM sys_dept
            WHERE del_flag = 0 AND status = 0
            ORDER BY parent_id, order_num, dept_id
            """)
    List<SysDept> selectAllDepts();

    /**
     * 查询全部部门（含停用），供组织架构管理页使用。
     * <p>管理页需要能看到停用部门并重新启用，所以不能按 status 过滤。</p>
     */
    @Select("""
            SELECT * FROM sys_dept
            WHERE del_flag = 0
            ORDER BY parent_id, order_num, dept_id
            """)
    List<SysDept> selectAllIncludeDisabled();

    /**
     * 是否存在子部门，删除前校验。
     */
    @Select("SELECT COUNT(1) FROM sys_dept WHERE parent_id = #{deptId} AND del_flag = 0")
    long countChildren(@Param("deptId") Long deptId);

    /**
     * 同级下同名部门数量，新增/修改时去重。
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_dept
            WHERE del_flag = 0 AND parent_id = #{parentId} AND dept_name = #{deptName}
            <if test="excludeId != null"> AND dept_id != #{excludeId} </if>
            </script>
            """)
    long countByParentAndName(@Param("parentId") Long parentId,
                              @Param("deptName") String deptName,
                              @Param("excludeId") Long excludeId);

    /**
     * 部门编码是否被占用，全局唯一。
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM sys_dept
            WHERE del_flag = 0 AND dept_code = #{deptCode}
            <if test="excludeId != null"> AND dept_id != #{excludeId} </if>
            </script>
            """)
    long countByCode(@Param("deptCode") String deptCode,
                     @Param("excludeId") Long excludeId);

    /**
     * 父级变更后，批量重算所有子孙的 ancestors。
     * <p>oldPrefix 是变更前本部门的祖级路径（ancestors + ',' + deptId）。
     * 直接子级的 ancestors 恰好等于 oldPrefix（不带逗号后缀），
     * 更深层的子孙则是 oldPrefix 加前缀，所以两种情况都要覆盖，
     * 只写 LIKE 'prefix,%' 会漏掉直接子级。</p>
     */
    @Update("""
            <script>
            UPDATE sys_dept
            SET ancestors = CONCAT(#{newPrefix}, SUBSTRING(ancestors, CHAR_LENGTH(#{oldPrefix}) + 1))
            WHERE del_flag = 0
              AND (ancestors = #{oldPrefix} OR ancestors LIKE CONCAT(#{oldPrefix}, ',%'))
            </script>
            """)
    int updateDescendantAncestors(@Param("oldPrefix") String oldPrefix,
                                  @Param("newPrefix") String newPrefix);
}
