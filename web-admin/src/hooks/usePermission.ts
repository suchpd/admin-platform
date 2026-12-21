import { useUserStore } from '@/store/user';

/**
 * 权限判断 Hook。
 * <pre>{@code
 * const { hasPermission } = usePermission();
 * if (hasPermission('system:user:add')) { ... }
 * }</pre>
 */
export function usePermission() {
  const hasPermission = useUserStore((state) => state.hasPermission);
  return { hasPermission };
}
