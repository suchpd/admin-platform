import { PageContainer, ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import { Progress, Select, message } from 'antd';
import { useCallback, useEffect, useRef, useState } from 'react';
import { allProjects, type PmProject } from '@/api/pm/project';
import {
  changeTaskStatus,
  myTasks,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_OPTIONS,
  type PmTask,
} from '@/api/pm/task';
import AuthWrapper from '@/components/AuthWrapper';
import TaskDetailDrawer from '@/components/pm/TaskDetailDrawer';
import TaskFormModal from '@/components/pm/TaskFormModal';
import { usePermission } from '@/hooks/usePermission';
import { TASK_PRIORITY_MAP, TASK_STATUS_MAP, renderTag, shortDate } from '@/utils/pm';

export default function MyTasks() {
  const actionRef = useRef<ActionType>();
  const { hasPermission } = usePermission();
  const [projects, setProjects] = useState<PmProject[]>([]);
  const [detailId, setDetailId] = useState<number | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<PmTask | null>(null);
  const canStatus = hasPermission('pm:task:status');

  useEffect(() => {
    allProjects()
      .then((list) => setProjects(list ?? []))
      .catch(() => undefined);
  }, []);

  const projectName = useCallback(
    (id?: number) => projects.find((p) => p.id === id)?.name ?? id ?? '-',
    [projects],
  );

  const columns: ProColumns<PmTask>[] = [
    {
      title: '任务标题',
      dataIndex: 'title',
      ellipsis: true,
      render: (_, record) => (
        <div>
          <a onClick={() => setDetailId(record.id)}>{record.title}</a>
          <div style={{ fontSize: 12, color: '#94a3b8' }}>{record.projectName ?? projectName(record.projectId)}</div>
        </div>
      ),
    },
    {
      title: '优先级',
      dataIndex: 'priority',
      width: 90,
      valueType: 'select',
      valueEnum: Object.fromEntries(TASK_PRIORITY_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(TASK_PRIORITY_MAP, record.priority),
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 130,
      valueType: 'select',
      valueEnum: Object.fromEntries(TASK_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) =>
        canStatus ? (
          <Select
            size="small"
            style={{ width: 104 }}
            value={record.status}
            options={TASK_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
            onChange={async (value) => {
              await changeTaskStatus(record.id, value);
              message.success('状态已更新');
              actionRef.current?.reload();
            }}
          />
        ) : (
          renderTag(TASK_STATUS_MAP, record.status)
        ),
    },
    { title: '截止日期', dataIndex: 'dueDate', hideInSearch: true, width: 110, render: (_, record) => shortDate(record.dueDate) },
    {
      title: '进度',
      dataIndex: 'progress',
      hideInSearch: true,
      width: 150,
      render: (_, record) => <Progress percent={Math.round(Number(record.progress ?? 0))} size="small" />,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 130,
      render: (_, record) => [
        <a key="view" onClick={() => setDetailId(record.id)}>
          详情
        </a>,
        <AuthWrapper perm="pm:task:edit" key="edit">
          <a
            onClick={() => {
              setEditing(record);
              setFormOpen(true);
            }}
          >
            编辑
          </a>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<PmTask>
        headerTitle="我的任务"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        search={{ labelWidth: 'auto' }}
        request={async (params) => {
          const result = await myTasks({
            pageNum: params.current,
            pageSize: params.pageSize,
            status: params.status as string | undefined,
            priority: params.priority as string | undefined,
            keyword: params.keyword as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        columnsState={{ persistenceKey: 'pm-my-tasks', persistenceType: 'localStorage' }}
      />
      <TaskDetailDrawer
        taskId={detailId}
        open={detailId != null}
        onClose={() => setDetailId(null)}
        onChanged={() => actionRef.current?.reload()}
      />
      <TaskFormModal
        open={formOpen}
        task={editing}
        onOpenChange={setFormOpen}
        onSaved={() => actionRef.current?.reload()}
      />
    </PageContainer>
  );
}