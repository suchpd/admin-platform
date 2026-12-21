import { PageContainer, StatisticCard } from '@ant-design/pro-components';
import { useUserStore } from '@/store/user';

export default function Dashboard() {
  const user = useUserStore((state) => state.user);

  return (
    <PageContainer title="工作台" subTitle={user ? `欢迎回来，${user.nickname}` : undefined}>
      <StatisticCard.Group direction="row">
        <StatisticCard
          statistic={{ title: '当前账号', value: user?.username ?? '-', description: user?.admin ? '超级管理员' : '普通用户' }}
        />
        <StatisticCard
          statistic={{ title: '角色数量', value: user?.roles?.length ?? 0 }}
        />
        <StatisticCard
          statistic={{ title: '权限项', value: user?.permissions?.includes('*:*:*') ? '全部' : (user?.permissions?.length ?? 0) }}
        />
      </StatisticCard.Group>
    </PageContainer>
  );
}
