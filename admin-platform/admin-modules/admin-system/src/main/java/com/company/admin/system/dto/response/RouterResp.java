package com.company.admin.system.dto.response;

import lombok.Data;

import java.util.List;

/**
 * 前端动态路由节点。前后端必须严格对齐，字段变动属于破坏性变更。
 */
@Data
public class RouterResp {

    /** 路由名称，唯一，对应前端组件注册名 */
    private String name;

    /** 路由地址，如 /system/user */
    private String path;

    /** 组件路径；Layout 表示布局容器，其余映射 pages/{component}.tsx */
    private String component;

    private String redirect;

    private Meta meta;

    private List<RouterResp> children;

    @Data
    public static class Meta {
        private String title;
        private String icon;
        /** 隐藏菜单：注册路由但不显示在侧边栏 */
        private Boolean hidden;
        private Boolean keepAlive;
        /** 页面级权限标识 */
        private String perms;
    }
}
