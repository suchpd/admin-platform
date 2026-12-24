import { PlusOutlined } from '@ant-design/icons';
import { ModalForm, PageContainer, ProFormSelect, ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import { Card, Popconfirm, Select, message } from 'antd';
import { useCallback, useEffect, useRef, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  addDependency,
  deleteDependency,
  listDependencies,
  pageTasks,
  type PmTask,
  type TaskDependency,
} from '@/api/pm/task';
import AuthWrapper from '@/components/AuthWrapper';
import { DEPENDENCY_TYPE_OPTIONS, renderTag, shortDate } from '@/utils/pm';

export default function TaskDependencyPage() {
  const actionRef = useRef<ActionType>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [projectId, setProjectId] = useState<number | undefined>();
  const [tasks, setTasks] = useState<PmTask[]>([]);
  const [taskId, setTaskId] = useState<number | undefined>();
  const [formOpen, setFormOpen] = useState(false);
  const [formTasks, setFormTasks] = useState<PmTask[]>([]);

  useEffect(() => {
    allProjects()
      .then((list) => {
        const opts = (list ?? []).map((p) => ({ label: p.name, value: p.id }));
        setProjects(opts);
        if (opts.length) setProjectId((prev) => prev ?? opts[0].value);
      })
      .catch(() => undefined);
  }, []);

  const loadProjectTasks = useCallback(async (pid?: number) => {
    if (!pid) {
      setTasks([]);
      return [];
    }
    const res = await pageTasks({ projectId: pid, pageNum: 1, pageSize: 500 });
    setTasks(res.rows ?? []);
    return res.rows ?? [];
  }, []);

  useEffect(() => {
    setTaskId(undefined);
    loadProjectTasks(projectId);
  }, [projectId, loadProjectTasks]);

  const reload = () => actionRef.current?.reload();

  const columns: ProColumns<TaskDependency>[] = [
    { title: '任务（后继）', dataIndex: 'taskTitle', render: (_, r) => r.taskTitle ?? `#${r.taskId}` },
    {
      title: '依赖类型',
      dataIndex: 'type',
      width: 120,
      render: (_, r) => renderTag(DEPENDENCY_TYPE_OPTIONS, r.type ?? 'FS'),
    },
    { title: '前置任务', dataIndex: 'predecessorTitle', render: (_, r) => r.predecessorTitle ?? `#${r.predecessorId}` },
    { title: '前置任务状态', dataIndex: 'predecessorStatus', width: 120, render: (_, r) => r.predecessorStatus ?? '-' },
    {
      title: '操作',
      width: 90,
      render: (_, record) => (
        <AuthWrapper perm="pm:dependency:remove">
          <Popconfirm
            title="确定删除该依赖关系吗？"
            onConfirm={async () => {
              await deleteDependency(record.id);
              message.success('删除成功');
              reload();
            }}
          >
            <a style={{ color: '#dc2626' }}>删除</a>
          </Popconfirm>
        </AuthWrapper>
      ),
    },
  ];

  const activeTaskId = taskId;

  return (
    <PageContainer title="任务依赖">
      <Card style={{ marginBottom: 14 }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
          <span style={{ color: '#64748b' }}>项目</span>
          <Select style={{ width: 220 }} value={projectId} onChange={setProjectId} options={projects} />
          <span style={{ color: '#64748b' }}>任务（可选）</span>
          <Select
            allowClear
            showSearch
            optionFilterProp="label"
            placeholder="全部任务"
            style={{ width: 280 }}
            value={taskId}
            onChange={setTaskId}
            options={tasks.map((t) => ({ label: t.title, value: t.id }))}
          />
        </div>
      </Card>

      <ProTable<TaskDependency>
        headerTitle="依赖关系"
        rowKey="id"
        actionRef={actionRef}
        search={false}
        columns={columns}
        request={async () => {
          if (!projectId) return { data: [], total: 0, success: true };
          const list = await listDependencies({ projectId, taskId: activeTaskId });
          return { data: list ?? [], total: (list ?? []).length, success: true };
        }}
        pagination={{ pageSize: 20 }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:dependency:add" key="add">
            <span
              onClick={async () => {
                if (!projectId) {
                  message.warning('请先选择项目');
                  return;
                }
                const list = await loadProjectTasks(projectId);
                setFormTasks(list);
                setFormOpen(true);
              }}
            >
              <a style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                <PlusOutlined /> 新增依赖
              </a>
            </span>
          </AuthWrapper>,
        ]}
      />

      <ModalForm
        title="新增任务依赖"
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={{ type: 'FS' }}
        onFinish={async (values) => {
          if (values.taskId === values.predecessorId) {
            message.warning('后继任务与前置任务不能相同');
            return false;
          }
          await addDependency({
            taskId: Number(values.taskId),
            predecessorId: Number(values.predecessorId),
            type: values.type,
          });
          message.success('依赖已创建');
          reload();
          return true;
        }}
      >
        <ProFormSelect
          name="taskId"
          label="后继任务（需要等待前置任务）"
          rules={[{ required: true, message: '请选择任务' }]}
          showSearch
          options={formTasks.map((t) => ({ label: t.title, value: t.id }))}
        />
        <ProFormSelect
          name="predecessorId"
          label="前置任务"
          rules={[{ required: true, message: '请选择前置任务' }]}
          showSearch
          options={formTasks.map((t) => ({ label: `${t.title}（${shortDate(t.dueDate)}）`, value: t.id }))}
        />
        <ProFormSelect
          name="type"
          label="依赖类型"
          options={DEPENDENCY_TYPE_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
        />
      </ModalForm>
    </PageContainer>
  );
}