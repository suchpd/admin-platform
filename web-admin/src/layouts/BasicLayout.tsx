import {
  BellOutlined,
  FullscreenOutlined,
  LogoutOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { ProLayout } from '@ant-design/pro-components';
import { Avatar, Badge, Breadcrumb, Dropdown, Empty, Form, Input, Modal, Popover, Spin, Tooltip, message } from 'antd';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { logout as logoutApi } from '@/api/auth';
import {
  pageNotifications,
  readAllNotifications,
  readNotification,
  unreadNotificationCount,
  type PmNotification,
} from '@/api/pm/notification';
import { changeOwnPassword } from '@/api/system/user';
import { useUserStore } from '@/store/user';
import { clearTokens } from '@/utils/auth';
import { toMenuData, type MenuNode } from '@/utils/dynamicRoute';

/** 沿菜单树回溯当前路径的祖先链，供顶部面包屑使用 */
function findTrail(nodes: MenuNode[], path: string, parents: MenuNode[] = []): MenuNode[] | null {
  for (const node of nodes) {
    const trail = [...parents, node];
    if (node.path === path) {
      return trail;
    }
    if (node.routes?.length) {
      const found = findTrail(node.routes, path, trail);
      if (found) {
        return found;
      }
    }
  }
  return null;
}

/**
 * 主布局样式。
 * <p>只作用于 .app-shell 内部，不污染登录页等独立页面。
 * ProLayout 在 side 布局下不渲染顶栏（源码里直接 return null），
 * 所以顶栏由布局自己维护，这里只管它的外观。</p>
 */
const styles = `
.app-shell .ant-layout-sider,
.app-shell .ant-pro-sider {
  background: linear-gradient(180deg, #08162c 0%, #0c2145 58%, #102b57 100%) !important;
  box-shadow: 1px 0 0 rgba(255, 255, 255, 0.04);
}
.app-shell .ant-pro-sider-logo {
  background: transparent !important;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  padding-inline: 18px;
}
.app-shell .ant-pro-sider-logo h1 {
  color: #ffffff !important;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.5px;
}
.app-logo-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 30px;
  height: 30px;
  border-radius: 9px;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(135deg, #3b82f6, #1a4fd6);
  box-shadow: 0 4px 10px rgba(37, 99, 235, 0.4);
}

/* ===== 侧边菜单 ===== */
.app-shell .ant-pro-sider .ant-menu {
  background: transparent !important;
  border-inline-end: none !important;
  padding: 8px 10px;
}
.app-shell .ant-pro-sider .ant-menu-item,
.app-shell .ant-pro-sider .ant-menu-submenu-title {
  height: 42px;
  line-height: 42px;
  margin: 3px 0;
  border-radius: 8px;
  color: rgba(255, 255, 255, 0.7) !important;
  font-size: 14px;
}
.app-shell .ant-pro-sider .ant-menu-item:hover,
.app-shell .ant-pro-sider .ant-menu-submenu-title:hover {
  color: #ffffff !important;
  background: rgba(255, 255, 255, 0.07) !important;
}
.app-shell .ant-pro-sider .ant-menu-item-selected,
.app-shell .ant-pro-sider .ant-menu-submenu-selected > .ant-menu-submenu-title {
  color: #ffffff !important;
}
.app-shell .ant-pro-sider .ant-menu-item-selected {
  background: linear-gradient(90deg, rgba(59, 130, 246, 0.45) 0%, rgba(59, 130, 246, 0.14) 100%) !important;
  box-shadow: inset 3px 0 0 #60a5fa;
  font-weight: 500;
}
.app-shell .ant-pro-sider .ant-menu-sub.ant-menu-inline {
  background: rgba(0, 0, 0, 0.18) !important;
  border-radius: 8px;
  margin: 2px 0 6px;
  padding: 4px 0;
}
.app-shell .ant-pro-sider .ant-menu-sub .ant-menu-item {
  margin: 2px 6px;
  height: 38px;
  line-height: 38px;
  font-size: 13px;
}
.app-shell .ant-pro-sider .ant-menu-submenu-arrow {
  color: rgba(255, 255, 255, 0.45) !important;
}
/* 折叠态：隐藏标题、收紧内边距，让图标居中 */
.app-shell .ant-pro-sider-collapsed .ant-pro-sider-logo {
  padding-inline: 0;
  justify-content: center;
}
.app-shell .ant-pro-sider-collapsed .ant-pro-sider-logo h1 {
  display: none;
}
.app-shell .ant-pro-sider-collapsed .ant-menu {
  padding: 8px 6px;
}
.app-shell .ant-pro-sider-collapsed .ant-menu-item,
.app-shell .ant-pro-sider-collapsed .ant-menu-submenu-title {
  padding-inline: 0 !important;
  text-align: center;
}
.app-sider-foot {
  padding: 14px 20px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.32);
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  text-align: center;
  white-space: nowrap;
  overflow: hidden;
}

/* ===== 顶栏 ===== */
.app-header {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 58px;
  padding: 0 24px 0 14px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #eaeff6;
}
/* 顶栏已有面包屑，页面容器内的重复一份隐掉 */
.app-shell .ant-pro-page-container-warp-page-header .ant-breadcrumb {
  display: none !important;
}
.app-header-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  height: 100%;
}
.app-collapse-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  font-size: 16px;
  color: #64748b;
  border-radius: 8px;
  cursor: pointer;
  transition: color 0.2s, background 0.2s;
}
.app-collapse-btn:hover {
  color: #2563eb;
  background: #f1f5f9;
}
.app-header .ant-breadcrumb {
  font-size: 13px;
  white-space: nowrap;
}
.app-header .ant-breadcrumb a {
  color: #94a3b8;
  transition: color 0.2s;
}
.app-header .ant-breadcrumb a:hover {
  color: #2563eb;
}
.app-header .ant-breadcrumb li:last-child {
  color: #0f172a;
  font-weight: 500;
}
.app-header .ant-breadcrumb-separator {
  color: #cbd5e1;
}
.app-header-right {
  display: flex;
  align-items: center;
  gap: 2px;
}
.header-action {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  font-size: 16px;
  color: #64748b;
  border-radius: 8px;
  cursor: pointer;
  transition: color 0.2s, background 0.2s;
}
.header-action:hover {
  color: #2563eb;
  background: #f1f5f9;
}
.app-header-divider {
  width: 1px;
  height: 18px;
  margin: 0 8px;
  background: #e6ebf2;
}
.app-user {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 10px 0 4px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;
}
.app-user:hover {
  background: #f1f5f9;
}
.app-user-name {
  font-size: 13px;
  font-weight: 500;
  color: #334155;
}
.app-avatar {
  background: linear-gradient(135deg, #3b82f6, #1a4fd6) !important;
}
`;

/**
 * 主布局。
 * <p>左侧菜单完全由后端 /auth/routers 驱动：数据库里配了哪些菜单、
 * 当前用户角色又有哪些权限，这里就显示哪些，前端不再维护菜单数组。
 * 工作台是系统级固定入口，不参与权限配置。</p>
 */
export default function BasicLayout() {
  const location = useLocation();
  const navigate = useNavigate();
  const user = useUserStore((state) => state.user);
  const routers = useUserStore((state) => state.routers);
  const reset = useUserStore((state) => state.reset);
  const [collapsed, setCollapsed] = useState(false);
  const [unread, setUnread] = useState(0);
  const [notices, setNotices] = useState<PmNotification[]>([]);
  const [noticeOpen, setNoticeOpen] = useState(false);
  const [pwdOpen, setPwdOpen] = useState(false);
  const [pwdForm] = Form.useForm<{ oldPassword: string; newPassword: string; confirm: string }>();

  /** 左侧菜单完全由后端 /auth/routers 返回的菜单树生成（工作台等入口同样来自数据库菜单） */
  const menuData = useMemo(() => toMenuData(routers), [routers]);

  const refreshUnread = useCallback(() => {
    unreadNotificationCount()
      .then((count) => setUnread(Number(count) || 0))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    refreshUnread();
  }, [refreshUnread, location.pathname]);

  const loadNotices = useCallback(() => {
    pageNotifications({ pageNum: 1, pageSize: 10 })
      .then((res) => setNotices(res.rows ?? []))
      .catch(() => undefined);
  }, []);

  const noticeContent = (
    <div style={{ width: 340 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
        <span style={{ fontWeight: 600 }}>消息通知</span>
        <a
          onClick={async () => {
            await readAllNotifications();
            loadNotices();
            refreshUnread();
          }}
        >
          全部已读
        </a>
      </div>
      <div style={{ maxHeight: 320, overflowY: 'auto' }}>
        {notices.length === 0 ? (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无通知" />
        ) : (
          notices.map((item) => (
            <div
              key={item.id}
              style={{
                padding: '8px 6px',
                borderBottom: '1px solid #f1f5f9',
                cursor: item.isRead ? 'default' : 'pointer',
                opacity: item.isRead ? 0.65 : 1,
              }}
              onClick={async () => {
                if (item.isRead) return;
                await readNotification(item.id);
                loadNotices();
                refreshUnread();
              }}
            >
              <div style={{ fontSize: 13, fontWeight: item.isRead ? 400 : 600, color: '#0f172a' }}>{item.title}</div>
              {item.content && <div style={{ fontSize: 12, color: '#64748b', marginTop: 2 }}>{item.content}</div>}
              <div style={{ fontSize: 11, color: '#94a3b8', marginTop: 2 }}>{item.createTime}</div>
            </div>
          ))
        )}
      </div>
    </div>
  );

  /** 面包屑：菜单树里从根到当前页的链路，末级不可点 */
  const crumbItems = useMemo(() => {
    const trail = findTrail(menuData, location.pathname);
    if (!trail?.length) {
      return [{ title: '首页' }];
    }
    if (trail.length === 1) {
      return [{ title: trail[0].name }];
    }
    return [
      { title: '首页' },
      ...trail.map((node, index) => ({
        title: index === trail.length - 1 ? node.name : <Link to={node.path}>{node.name}</Link>,
      })),
    ];
  }, [menuData, location.pathname]);

  const toggleFullscreen = () => {
    if (document.fullscreenElement) {
      void document.exitFullscreen();
    } else {
      void document.documentElement.requestFullscreen();
    }
  };

  const handleLogout = async () => {
    try {
      // 先通知后端作废会话（访问令牌 + 刷新令牌），否则令牌在有效期内仍可继续使用
      await logoutApi();
    } catch {
      // 令牌已失效或后端异常时忽略，本地清理照常进行
    }
    clearTokens();
    reset();
    navigate('/login', { replace: true });
  };

  if (!user) {
    return (
      <div style={{ padding: 120, textAlign: 'center' }}>
        <Spin size="large" />
      </div>
    );
  }

  return (
    <div className="app-shell">
      <style>{styles}</style>
      <ProLayout
        title="云枢项目管理平台"
        logo={<span className="app-logo-mark">枢</span>}
        layout="side"
        fixSiderbar
        siderWidth={216}
        collapsed={collapsed}
        onCollapse={setCollapsed}
        contentStyle={{ background: 'transparent' }}
        location={{ pathname: location.pathname }}
        route={{ path: '/', routes: menuData as never }}
        menuItemRender={(item, dom) => (item.path ? <Link to={item.path}>{dom}</Link> : dom)}
        menuFooterRender={(props) => (
          <div className="app-sider-foot">{props?.collapsed ? '' : 'v1.0.0'}</div>
        )}
      >
        <header className="app-header">
          <div className="app-header-left">
            <span className="app-collapse-btn" onClick={() => setCollapsed((prev) => !prev)}>
              {collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
            </span>
            <Breadcrumb items={crumbItems} />
          </div>
          <div className="app-header-right">
            <Popover
              trigger="click"
              placement="bottomRight"
              open={noticeOpen}
              onOpenChange={(open) => {
                setNoticeOpen(open);
                if (open) loadNotices();
              }}
              content={noticeContent}
            >
              <Tooltip title="消息通知">
                <Badge count={unread} size="small" overflowCount={99} offset={[-4, 4]}>
                  <span className="header-action">
                    <BellOutlined />
                  </span>
                </Badge>
              </Tooltip>
            </Popover>
            <Tooltip title="全屏">
              <span className="header-action" onClick={toggleFullscreen}>
                <FullscreenOutlined />
              </span>
            </Tooltip>
            <span className="app-header-divider" />
            <Dropdown
              menu={{
                items: [
                  { key: 'password', icon: <UserOutlined />, label: '修改密码' },
                  { type: 'divider' },
                  { key: 'logout', icon: <LogoutOutlined />, label: '退出登录' },
                ],
                onClick: ({ key }) => {
                  if (key === 'logout') {
                    handleLogout();
                  }
                  if (key === 'password') {
                    pwdForm.resetFields();
                    setPwdOpen(true);
                  }
                },
              }}
            >
              <span className="app-user">
                <Avatar size={30} className="app-avatar" icon={<UserOutlined />} />
                <span className="app-user-name">{user.nickname}</span>
              </span>
            </Dropdown>
          </div>
        </header>
        <Outlet />
      </ProLayout>
      <Modal
        title="修改密码"
        open={pwdOpen}
        onCancel={() => setPwdOpen(false)}
        destroyOnClose
        onOk={() => pwdForm.submit()}
      >
        <Form
          form={pwdForm}
          layout="vertical"
          onFinish={async (values) => {
            await changeOwnPassword(values.oldPassword, values.newPassword);
            message.success('密码修改成功，请重新登录');
            setPwdOpen(false);
            clearTokens();
            reset();
            navigate('/login', { replace: true });
          }}
        >
          <Form.Item name="oldPassword" label="原密码" rules={[{ required: true, message: '请输入原密码' }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="newPassword" label="新密码" rules={[{ required: true, message: '请输入新密码' }, { min: 8, message: '至少 8 位' }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item
            name="confirm"
            label="确认新密码"
            dependencies={['newPassword']}
            rules={[
              { required: true, message: '请再次输入新密码' },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) return Promise.resolve();
                  return Promise.reject(new Error('两次输入的密码不一致'));
                },
              }),
            ]}
          >
            <Input.Password />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
