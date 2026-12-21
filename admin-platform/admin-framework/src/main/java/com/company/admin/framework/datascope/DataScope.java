package com.company.admin.framework.datascope;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据权限注解，标注在 Mapper 方法上。
 * <p>只有标注了该注解的查询才会被注入数据范围条件，"默认关闭、显式开启"，
 * 避免误伤字典、参数等公共表查询。</p>
 *
 * <pre>{@code
 * @DataScope(deptAlias = "u", userAlias = "u")
 * List<SysUserResp> selectUserPage(@Param("query") SysUserQueryReq req, Page<SysUserResp> page);
 * }</pre>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DataScope {

    /** 部门字段的表别名，如 "u" 表示 u.dept_id；为空则直接用 dept_id */
    String deptAlias() default "";

    /** 归属人字段的表别名，用于"仅本人"范围，通常与 deptAlias 相同 */
    String userAlias() default "";
}
