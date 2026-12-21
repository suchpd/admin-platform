package com.company.admin.common.enums;

import lombok.Getter;

/**
 * 数据权限范围。与 {@code sys_role.data_scope} 字段取值一一对应。
 */
@Getter
public enum DataScopeType {

    /** 全部数据，不追加任何条件 */
    ALL(1, "全部数据"),

    /** 自定义部门，取 sys_role_dept */
    CUSTOM(2, "自定义部门"),

    /** 仅本部门 */
    DEPT(3, "本部门"),

    /** 本部门及下级部门，基于 sys_dept.ancestors */
    DEPT_AND_CHILD(4, "本部门及以下"),

    /** 仅本人创建的数据 */
    SELF(5, "仅本人");

    private final int code;
    private final String desc;

    DataScopeType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static DataScopeType of(Integer code) {
        if (code == null) {
            return SELF;
        }
        for (DataScopeType type : values()) {
            if (type.code == code) {
                return type;
            }
        }
        return SELF;
    }
}
