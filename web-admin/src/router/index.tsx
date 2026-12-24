import { Suspense, useEffect, useMemo, useState, type ReactNode } from 'react';
import { Spin } from 'antd';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import BasicLayout from '@/layouts/BasicLayout';
import LoginPage from '@/pages/login';
import { getInfo, getRouters } from '@/api/auth';
import { useUserStore } from '@/store/user';
import { clearTokens, getAccessToken } from '@/utils/auth';
import { flattenRoutes, resolveComponent } from '@/utils/dynamicRoute';

/**
 * 路由守卫：无令牌直接回登录页。
 */
function RequireAuth({ children }: { children: ReactNode }) {
  if (!getAccessToken()) {
    return <Navigate to="/login" replace />;
  }
  return <>{children}</>;
}

function PageLoading() {
  return (
    <div style={{ padding: 80, textAlign: 'center' }}>
      <Spin size="large" />
    </div>
  );
}

/**
 * 动态路由。
 * <p>路由与菜单全部来自 /auth/routers：后端按当前用户角色过滤 sys_menu，
 * 返回该用户能访问的目录与菜单，前端不再维护静态路由表（包括工作台）。
 * 刷新页面时若本地无路由缓存，会重新拉取权限上下文。</p>
 */
export default function AppRouter() {
  const routers = useUserStore((state) => state.routers);
  const routersLoaded = useUserStore((state) => state.routersLoaded);
  const setUser = useUserStore((state) => state.setUser);
  const setRouters = useUserStore((state) => state.setRouters);

  const [booting, setBooting] = useState(() => Boolean(getAccessToken()) && !routersLoaded);

  useEffect(() => {
    if (!booting) {
      return;
    }
    let cancelled = false;
    Promise.all([getInfo(), getRouters()])
      .then(([info, list]) => {
        if (cancelled) return;
        setUser(info);
        setRouters(list);
      })
      .catch(() => {
        // token 失效或接口异常，清掉本地凭证回到登录页
        clearTokens();
      })
      .finally(() => {
        if (!cancelled) {
          setBooting(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, [booting, setUser, setRouters]);

  const flatRoutes = useMemo(() => flattenRoutes(routers), [routers]);
  /** 默认首页：优先工作台，没有工作台权限时落到第一个可访问菜单 */
  const defaultPath = useMemo(() => {
    const dashboard = flatRoutes.find((item) => item.path === '/dashboard');
    return dashboard?.path ?? flatRoutes[0]?.path ?? '/login';
  }, [flatRoutes]);

  if (booting) {
    return <PageLoading />;
  }

  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />

        <Route
          path="/"
          element={
            <RequireAuth>
              <BasicLayout />
            </RequireAuth>
          }
        >
          <Route index element={<Navigate to={defaultPath} replace />} />

          {flatRoutes.map((item) => {
            const Component = resolveComponent(item.component);
            if (!Component) {
              return null;
            }
            return (
              <Route
                key={item.path}
                path={item.path}
                element={
                  <Suspense fallback={<PageLoading />}>
                    <Component />
                  </Suspense>
                }
              />
            );
          })}
        </Route>

        <Route path="*" element={<Navigate to={defaultPath} replace />} />
      </Routes>
    </BrowserRouter>
  );
}