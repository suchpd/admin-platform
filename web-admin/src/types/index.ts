/** 后端统一响应结构 */
export interface ApiResult<T = unknown> {
  code: number;
  msg: string;
  data: T;
  timestamp: number;
}

/** 统一分页结构 */
export interface PageResult<T> {
  rows: T[];
  total: number;
}

export interface PageQuery {
  pageNum?: number;
  pageSize?: number;
}

/** 登录用户 */
export interface LoginUserInfo {
  userId: number;
  username: string;
  nickname: string;
  deptId?: number;
  admin: boolean;
  roles: string[];
  permissions: string[];
}

/** 后端返回的路由节点 */
export interface RouterItem {
  name: string;
  path: string;
  component: string;
  redirect?: string;
  meta: {
    title: string;
    icon?: string;
    hidden?: boolean;
    keepAlive?: boolean;
    perms?: string;
  };
  children?: RouterItem[];
}
