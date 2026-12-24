# 云枢项目管理平台

前后端分离的企业内部管理系统底座，模块化单体架构。

- 后端：JDK 17 + Spring Boot 3.3 + Spring Security 6 + MyBatis-Plus + MySQL 8 + Redis 7
- 前端：React 18 + TypeScript + Vite + Ant Design 5 + ProComponents
- 权限：RBAC（用户 / 角色 / 菜单按钮 / 部门）+ 5 档数据权限
- 扩展：Flowable 工作流（预留）、微信公众号推送（预留可插拔）

## 目录结构

```
Doubao/
├── 系统架构技术方案.md              # 架构设计文档
├── 项目启动与开发规范手册.md         # 本项目的开发手册（先读这个）
├── docker-compose.yml              # 本地中间件一键启动
├── admin-platform/                 # 后端 Maven 多模块工程
│   ├── admin-common/               # 统一返回、异常、基类、工具
│   ├── admin-api/                  # 跨模块契约
│   ├── admin-framework/            # 安全、数据权限、全局异常、MyBatis-Plus 配置
│   ├── admin-modules/
│   │   ├── admin-system/           # 认证、用户、角色、菜单、部门
│   │   ├── admin-workflow/         # Flowable（骨架）
│   │   ├── admin-wechat/           # 消息中心与公众号渠道
│   │   └── admin-biz/              # 业务模块占位
│   └── admin-boot/                 # 启动模块 + 配置 + Flyway 脚本
└── web-admin/                      # 前端工程
    ├── src/api/                    # 接口层
    ├── src/components/             # 通用组件（AuthWrapper 等）
    ├── src/layouts/                # 布局
    ├── src/pages/                  # 页面
    ├── src/router/                 # 路由与守卫
    ├── src/store/                  # Zustand 状态
    └── src/utils/                  # 请求封装、令牌存取
```

## 快速启动

### 1. 启动中间件

```bash
docker compose up -d mysql redis
```

### 2. 启动后端

```bash
cd admin-platform
mvn clean package -DskipTests
java -jar admin-boot/target/admin-platform.jar
```

服务地址 `http://localhost:18080/api`，接口文档 `http://localhost:18080/api/doc.html`。

### 3. 启动前端

```bash
cd web-admin
npm install
npm run dev
```

访问 `http://localhost:3000`，默认账号 `admin / admin123`。

## 关键约定

1. 模块之间禁止直接依赖，跨模块走 `admin-api` 契约或领域事件。
2. 接口一律返回 `R<T>`，业务码区分错误类型，HTTP 状态码保持 200。
3. 功能权限用 `@PreAuthorize("@ss.hasPermi('system:user:add')")`，数据权限用 `@DataScope`。
4. JWT 只存 tokenId，权限集合在 Redis，改权限即时生效。
5. 前端权限标识必须引自 `src/constants/permission.ts`，与后端 `sys_menu.perms` 同源。

详细规范见《项目启动与开发规范手册.md》。
