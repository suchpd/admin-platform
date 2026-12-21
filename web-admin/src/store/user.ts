import { create } from 'zustand';
import type { LoginUserInfo, RouterItem } from '@/types';

interface UserState {
  user: LoginUserInfo | null;
  permissions: string[];
  /** 后端下发的动态路由树，左侧菜单与路由注册都由它驱动 */
  routers: RouterItem[];
  /** 是否已拉取过路由，避免刷新时重复请求 */
  routersLoaded: boolean;
  setUser: (user: LoginUserInfo) => void;
  setRouters: (routers: RouterItem[]) => void;
  hasPermission: (perm?: string) => boolean;
  reset: () => void;
}

/**
 * 当前用户与权限集合。
 * <p>权限集合来源于后端 /auth/info，与 sys_menu.perms 同源，前端不手写权限串。</p>
 */
export const useUserStore = create<UserState>((set, get) => ({
  user: null,
  permissions: [],
  routers: [],
  routersLoaded: false,

  setUser: (user) => set({ user, permissions: user.permissions ?? [] }),

  setRouters: (routers) => set({ routers, routersLoaded: true }),

  hasPermission: (perm) => {
    if (!perm) return true;
    const { user, permissions } = get();
    if (user?.admin) return true;
    return permissions.includes('*:*:*') || permissions.includes(perm);
  },

  reset: () => set({ user: null, permissions: [], routers: [], routersLoaded: false }),
}));
