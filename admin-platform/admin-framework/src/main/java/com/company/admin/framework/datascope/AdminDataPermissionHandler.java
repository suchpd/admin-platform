package com.company.admin.framework.datascope;

import com.baomidou.mybatisplus.extension.plugins.handler.MultiDataPermissionHandler;
import com.company.admin.common.enums.DataScopeType;
import com.company.admin.common.exception.BizException;
import com.company.admin.framework.security.LoginHelper;
import com.company.admin.framework.security.LoginUser;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.schema.Table;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据权限 SQL 注入处理器。
 *
 * <p>规则：</p>
 * <ol>
 *   <li>仅处理标注了 {@link DataScope} 的 Mapper 方法</li>
 *   <li>超级管理员直接放行</li>
 *   <li>多角色取并集（任一角色可见即可），若要"最严生效"改为交集</li>
 *   <li>拼入 SQL 的 ID 全部来自服务端会话，不接受前端传值</li>
 * </ol>
 */
@Slf4j
@Component
public class AdminDataPermissionHandler implements MultiDataPermissionHandler {

    /** 注解解析结果缓存，避免每次查询都反射 */
    private final Map<String, Optional<DataScope>> annotationCache = new ConcurrentHashMap<>();

    @Override
    public Expression getSqlSegment(Table table, Expression where, String mappedStatementId) {
        DataScope dataScope = resolveAnnotation(mappedStatementId);
        if (dataScope == null) {
            return null;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null || loginUser.isAdmin()) {
            return null;
        }

        String deptColumn = column(dataScope.deptAlias(), "dept_id");
        String createByColumn = column(dataScope.userAlias(), "create_by");

        List<String> conditions = new ArrayList<>();
        for (LoginUser.RoleInfo role : loginUser.getRoles()) {
            DataScopeType type = DataScopeType.of(role.getDataScope());
            switch (type) {
                case ALL -> {
                    // 任一角色为全部数据，直接放行
                    return null;
                }
                case CUSTOM -> conditions.add(deptColumn + " IN (SELECT dept_id FROM sys_role_dept WHERE role_id = "
                        + role.getRoleId() + ")");
                case DEPT -> {
                    if (loginUser.getDeptId() != null) {
                        conditions.add(deptColumn + " = " + loginUser.getDeptId());
                    }
                }
                case DEPT_AND_CHILD -> {
                    if (loginUser.getDeptId() != null) {
                        conditions.add(deptColumn + " IN (SELECT dept_id FROM sys_dept WHERE dept_id = "
                                + loginUser.getDeptId() + " OR FIND_IN_SET(" + loginUser.getDeptId() + ", ancestors))");
                    }
                }
                case SELF -> conditions.add(createByColumn + " = '" + escape(loginUser.getUsername()) + "'");
            }
        }

        if (conditions.isEmpty()) {
            // 有角色但没有任何生效条件时，保守拒绝全部，而不是放行全部
            return parse("1 = 0");
        }
        return parse("(" + String.join(" OR ", conditions) + ")");
    }

    private Expression parse(String sqlSegment) {
        try {
            return CCJSqlParserUtil.parseCondExpression(sqlSegment);
        } catch (JSQLParserException e) {
            log.error("数据权限条件解析失败: {}", sqlSegment, e);
            throw new BizException("数据权限条件解析失败");
        }
    }

    private String column(String alias, String columnName) {
        return (alias == null || alias.isBlank()) ? columnName : alias + "." + columnName;
    }

    /** 单引号转义，防止用户名中的引号破坏 SQL 结构 */
    private String escape(String value) {
        return value == null ? "" : value.replace("'", "''");
    }

    private DataScope resolveAnnotation(String mappedStatementId) {
        return annotationCache.computeIfAbsent(mappedStatementId, id -> {
            int lastDot = id.lastIndexOf('.');
            if (lastDot <= 0) {
                return Optional.empty();
            }
            String className = id.substring(0, lastDot);
            String methodName = id.substring(lastDot + 1);
            try {
                Class<?> mapperClass = Class.forName(className);
                for (Method method : mapperClass.getMethods()) {
                    if (method.getName().equals(methodName)) {
                        DataScope annotation = method.getAnnotation(DataScope.class);
                        if (annotation != null) {
                            return Optional.of(annotation);
                        }
                    }
                }
            } catch (ClassNotFoundException e) {
                log.debug("未找到 Mapper 类: {}", className);
            }
            return Optional.empty();
        }).orElse(null);
    }
}
