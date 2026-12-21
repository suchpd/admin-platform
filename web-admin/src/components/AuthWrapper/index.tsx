import type { ReactNode } from 'react';
import { usePermission } from '@/hooks/usePermission';

interface AuthWrapperProps {
  /** 权限标识，留空表示不校验 */
  perm?: string;
  /** 无权限时的替代内容，默认不渲染 */
  fallback?: ReactNode;
  children: ReactNode;
}

/**
 * 按钮级权限包裹组件。
 * <pre>{@code
 * <AuthWrapper perm="system:user:add">
 *   <Button type="primary">新增</Button>
 * </AuthWrapper>
 * }</pre>
 */
export default function AuthWrapper({ perm, fallback = null, children }: AuthWrapperProps) {
  const { hasPermission } = usePermission();
  return <>{hasPermission(perm) ? children : fallback}</>;
}
