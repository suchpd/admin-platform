import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  FolderOpenOutlined,
  ProjectOutlined,
  ReloadOutlined,
  TeamOutlined,
  ToolOutlined,
} from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { Button, Card, Col, Empty, List, Progress, Row, Spin, Table, Tag, message } from 'antd';
import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { dashboardOverview, type DashboardOverview, type DashboardTask } from '@/api/pm/dashboard';
import { usePermission } from '@/hooks/usePermission';
import { useUserStore } from '@/store/user';
import {
  MILESTONE_STATUS_OPTIONS,
  PROJECT_STATUS_OPTIONS,
  TASK_PRIORITY_MAP,
  TASK_STATUS_MAP,
  renderTag,
  shortDate,
} from '@/utils/pm';

const statCards = [
  { key: 'myPendingTaskCount', title: '我的待办任务', icon: <ClockCircleOutlined />, color: '#2563eb', bg: '#eff6ff', link: '/task/my' },
  { key: 'activeProjectCount', title: '进行中项目', icon: <ProjectOutlined />, color: '#0891b2', bg: '#ecfeff', link: '/project' },
  { key: 'scopeCompletedThisWeek', title: '本周已完成任务', icon: <CheckCircleOutlined />, color: '#16a34a', bg: '#f0fdf4', link: '/task/list' },
  { key: 'pendingFeedbackCount', title: '待处理反馈', icon: <ToolOutlined />, color: '#ea580c', bg: '#fff7ed', link: '/feedback' },
] as const;

export default function Dashboard() {
  const navigate = useNavigate();
  const user = useUserStore((state) => state.user);
  const { hasPermission } = usePermission();
  const [loading, setLoading] = useState(false);
  const [data, setData] = useState<DashboardOverview | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    dashboardOverview()
      .then((res) => setData(res))
      .catch(() => undefined)
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const myTaskColumns = [
    {
      title: '任务',
      dataIndex: 'title',
      ellipsis: true,
      render: (text: string, record: DashboardTask) => (
        <a onClick={() => navigate(`/project/${record.projectId}`)}>{text}</a>
      ),
    },
    {
      title: '优先级',
      dataIndex: 'priority',
      width: 80,
      render: (value: string) => renderTag(TASK_PRIORITY_MAP, value),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (value: string) => renderTag(TASK_STATUS_MAP, value),
    },
    {
      title: '截止日期',
      dataIndex: 'dueDate',
      width: 110,
      render: (value?: string) => {
        if (!value) return '-';
        const overdue = new Date(value).getTime() < Date.now();
        return <span style={{ color: overdue ? '#dc2626' : undefined }}>{shortDate(value)}</span>;
      },
    },
  ];

  const statusCounts = data?.projectStatusCounts ?? [];
  const totalProject = statusCounts.reduce((sum, item) => sum + Number(item.count || 0), 0) || 1;

  if (!data && loading) {
    return (
      <PageContainer>
        <div style={{ padding: 120, textAlign: 'center' }}>
          <Spin size="large" />
        </div>
      </PageContainer>
    );
  }

  return (
    <PageContainer title={false} ghost>
      <div
        style={{
          borderRadius: 14,
          padding: '22px 26px',
          marginBottom: 16,
          color: '#fff',
          background: 'linear-gradient(120deg, #0f2b5b 0%, #1d4ed8 55%, #3b82f6 100%)',
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: 12,
        }}
      >
        <div>
          <div style={{ fontSize: 20, fontWeight: 600 }}>
            你好，{user?.nickname ?? ''} 👋
          </div>
          <div style={{ marginTop: 6, opacity: 0.85, fontSize: 13 }}>
            今天是 {data?.today ?? '-'}，本周范围 {data?.weekStart ?? '-'} ~ {data?.weekEnd ?? '-'}
            {data?.isTeamLeader ? `，你负责的团队共 ${data.teamMemberCount} 人` : ''}
          </div>
        </div>
        <div style={{ display: 'flex', gap: 10 }}>
          <Button ghost onClick={load} icon={<ReloadOutlined />} loading={loading}>
            刷新
          </Button>
          {hasPermission('pm:task:list') && (
            <Button onClick={() => navigate('/task/kanban')}>进入任务看板</Button>
          )}
          {hasPermission('pm:project:add') && (
            <Button type="primary" ghost onClick={() => navigate('/project')}>
              项目列表
            </Button>
          )}
        </div>
      </div>

      <Row gutter={[16, 16]}>
        {statCards.map((card) => (
          <Col xs={24} sm={12} lg={6} key={card.key}>
            <Card hoverable onClick={() => navigate(card.link)} styles={{ body: { padding: '18px 20px' } }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                <div
                  style={{
                    width: 46,
                    height: 46,
                    borderRadius: 12,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    fontSize: 20,
                    color: card.color,
                    background: card.bg,
                  }}
                >
                  {card.icon}
                </div>
                <div>
                  <div style={{ fontSize: 13, color: '#64748b' }}>{card.title}</div>
                  <div style={{ fontSize: 26, fontWeight: 600, color: '#0f172a', lineHeight: 1.3 }}>
                    {data ? String(data[card.key] ?? 0) : '-'}
                  </div>
                </div>
              </div>
            </Card>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]} style={{ marginTop: 16 }}>
        <Col xs={24} lg={15}>
          <Card
            title="我的待办任务"
            styles={{ body: { paddingTop: 8 } }}
            extra={
              <a onClick={() => navigate('/task/my')} style={{ fontSize: 13 }}>
                查看全部（{data?.myTasks?.total ?? 0}）
              </a>
            }
          >
            <Table<DashboardTask>
              rowKey="id"
              size="small"
              pagination={false}
              columns={myTaskColumns}
              dataSource={data?.myTasks?.rows ?? []}
              locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无待办任务" /> }}
            />
          </Card>
        </Col>

        <Col xs={24} lg={9}>
          <Card title="项目状态分布" style={{ marginBottom: 16 }}>
            {statusCounts.length === 0 ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无项目" />
            ) : (
              statusCounts.map((item) => {
                const option = PROJECT_STATUS_OPTIONS.find((o) => o.value === item.status);
                return (
                  <div key={item.status} style={{ marginBottom: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                      <span>{option?.label ?? item.status}</span>
                      <span style={{ color: '#64748b' }}>{item.count} 个</span>
                    </div>
                    <Progress
                      percent={Math.round((Number(item.count) / totalProject) * 100)}
                      showInfo={false}
                      strokeColor="#2563eb"
                      size="small"
                    />
                  </div>
                );
              })
            )}
          </Card>

          <Card
            title={
              <span>
                <TeamOutlined /> 团队负载
              </span>
            }
            extra={<span style={{ fontSize: 12, color: '#94a3b8' }}>待办 / 进行中 / 完成</span>}
          >
            {(data?.teamLoad ?? []).length === 0 ? (
              <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无团队成员数据" />
            ) : (
              <List
                size="small"
                dataSource={data?.teamLoad ?? []}
                renderItem={(item) => (
                  <List.Item style={{ padding: '6px 0' }}>
                    <span style={{ width: 90, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {item.nickname}
                    </span>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <Tag color="default">待办 {item.todo}</Tag>
                      <Tag color="processing">进行 {item.inProgress}</Tag>
                      <Tag color="success">完成 {item.done}</Tag>
                    </div>
                  </List.Item>
                )}
              />
            )}
          </Card>
        </Col>
      </Row>

      <Card
        title={
          <span>
            <FolderOpenOutlined /> 最近动态
          </span>
        }
        style={{ marginTop: 16 }}
        extra={
          hasPermission('pm:project:list') ? (
            <a onClick={() => navigate('/project')} style={{ fontSize: 13 }}>
              项目列表
            </a>
          ) : undefined
        }
      >
        {(data?.recentActivities ?? []).length === 0 ? (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无动态" />
        ) : (
          <List
            dataSource={data?.recentActivities ?? []}
            renderItem={(item) => (
              <List.Item>
                <div style={{ width: '100%' }}>
                  <div style={{ fontSize: 13, color: '#0f172a' }}>
                    <b>{item.userName ?? '系统'}</b> {item.action}
                    {item.taskTitle ? <span>《{item.taskTitle}》</span> : null}
                  </div>
                  {item.detail && <div style={{ fontSize: 12, color: '#64748b', marginTop: 2 }}>{item.detail}</div>}
                  <div style={{ fontSize: 11, color: '#94a3b8', marginTop: 2 }}>{item.createTime}</div>
                </div>
              </List.Item>
            )}
          />
        )}
      </Card>
    </PageContainer>
  );
}