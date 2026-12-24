import { PlusOutlined } from '@ant-design/icons';
import { ModalForm, PageContainer, ProFormSelect, ProFormTextArea, ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import { Card, Popconfirm, Select, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  addCrossDependency,
  deleteCrossDependency,
  handleCrossDependency,
  listCrossDependencies,
  pageTasks,
  type CrossDependency,
} from '@/api/pm/task';
import { allTeams, type SysTeam } from '@/api/system/team';
import AuthWrapper from '@/components/AuthWrapper';
import { usePermission } from '@/hooks/usePermission';
import { CROSS_STATUS_OPTIONS, renderTag } from '@/utils/pm';

export default function CrossDependencyPage() {
  const actionRef = useRef<ActionType>();
  const { hasPermission } = usePermission();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [teams, setTeams] = useState<SysTeam[]>([]);
  const [projectId, setProjectId] = useState<number | undefined>();
  const [status, setStatus] = useState<string | undefined>();
  const [toTeamId, setToTeamId] = useState<number | undefined>();
  const [formOpen, setFormOpen] = useState(false);
  const [formTasks, setFormTasks] = useState<Array<{ label: string; value: number }>>([]);
  const [formProjectId, setFormProjectId] = useState<number | undefined>();

  const loadFormTasks = async (pid?: number) => {
    if (!pid) {
      setFormTasks([]);
      return;
    }
    const res = await pageTasks({ projectId: pid, pageNum: 1, pageSize: 500 });
    setFormTasks((res.rows ?? []).map((t) => ({ label: t.title, value: t.id })));
  };

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
    allTeams()
      .then((list) => setTeams(list ?? []))
      .catch(() => undefined);
  }, []);

  const reload = () => actionRef.current?.reload();
  const canConfirm = hasPermission('pm:dependency:cross:confirm');

  const columns: ProColumns<CrossDependency>[] = [
    { title: '任务', dataIndex: 'taskTitle', render: (_, r) => r.taskTitle ?? `#${r.taskId}` },
    { title: '发起团队', dataIndex: 'fromTeamName', width: 140, render: (_, r) => r.fromTeamName ?? '-' },
    { title: '接收团队', dataIndex: 'toTeamName', width: 140, render: (_, r) => r.toTeamName ?? '-' },
    { title: '依赖说明', dataIndex: 'description', ellipsis: true },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (_, r) => renderTag(CROSS_STATUS_OPTIONS, r.status ?? 'PENDING'),
    },
    { title: '处理人', dataIndex: 'handledBy', width: 100, render: (_, r) => r.handledBy ?? '-' },
    { title: '创建时间', dataIndex: 'createTime', width: 170 },
    {
      title: '操作',
      width: 160,
      fixed: 'right',
      render: (_, record) => [
        record.status === 'PENDING' && canConfirm ? (
          <a
            key="confirm"
            onClick={async () => {
              await handleCrossDependency(record.id, 'CONFIRMED');
              message.success('已确认');
              reload();
            }}
          >
            确认
          </a>
        ) : null,
        record.status === 'PENDING' && canConfirm ? (
          <Popconfirm
            key="reject"
            title="确定拒绝该跨团队依赖吗？"
            onConfirm={async () => {
              await handleCrossDependency(record.id, 'REJECTED');
              message.success('已拒绝');
              reload();
            }}
          >
            <a style={{ color: '#d97706' }}>拒绝</a>
          </Popconfirm>
        ) : null,
        canConfirm ? (
          <Popconfirm
            key="del"
            title="确定删除该依赖吗？"
            onConfirm={async () => {
              await deleteCrossDependency(record.id);
              message.success('删除成功');
              reload();
            }}
          >
            <a style={{ color: '#dc2626' }}>删除</a>
          </Popconfirm>
        ) : null,
      ],
    },
  ];

  return (
    <PageContainer title="跨团队依赖">
      <Card style={{ marginBottom: 14 }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
          <span style={{ color: '#64748b' }}>项目</span>
          <Select allowClear placeholder="全部项目" style={{ width: 200 }} value={projectId} onChange={setProjectId} options={projects} />
          <span style={{ color: '#64748b' }}>状态</span>
          <Select
            allowClear
            placeholder="全部状态"
            style={{ width: 140 }}
            value={status}
            onChange={setStatus}
            options={CROSS_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
          />
          <span style={{ color: '#64748b' }}>接收团队</span>
          <Select
            allowClear
            placeholder="全部团队"
            style={{ width: 180 }}
            value={toTeamId}
            onChange={setToTeamId}
            options={teams.map((t) => ({ label: t.name, value: t.id }))}
          />
        </div>
      </Card>

      <ProTable<CrossDependency>
        headerTitle="跨团队依赖列表"
        rowKey="id"
        actionRef={actionRef}
        search={false}
        columns={columns}
        scroll={{ x: 1100 }}
        request={async () => {
          const list = await listCrossDependencies({ projectId, status, toTeamId });
          return { data: list ?? [], total: (list ?? []).length, success: true };
        }}
        pagination={{ pageSize: 20 }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:dependency:cross:add" key="add">
            <span
              onClick={() => {
                setFormProjectId(projectId);
                loadFormTasks(projectId);
                setFormOpen(true);
              }}
            >
              <a style={{ display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                <PlusOutlined /> 发起跨团队依赖
              </a>
            </span>
          </AuthWrapper>,
        ]}
      />

      <ModalForm
        title="发起跨团队依赖"
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={{ projectId }}
        onFinish={async (values) => {
          await addCrossDependency({
            projectId: Number(values.projectId),
            taskId: Number(values.taskId),
            fromTeamId: Number(values.fromTeamId),
            toTeamId: Number(values.toTeamId),
            description: values.description,
          });
          message.success('已发起跨团队依赖');
          reload();
          return true;
        }}
      >
        <ProFormSelect
          name="projectId"
          label="所属项目"
          rules={[{ required: true, message: '请选择项目' }]}
          options={projects}
          fieldProps={{
            onChange: (value: number) => {
              setFormProjectId(Number(value));
              loadFormTasks(Number(value));
            },
          }}
        />
        <ProFormSelect
          name="taskId"
          label="受影响任务"
          rules={[{ required: true, message: '请选择任务' }]}
          showSearch
          options={formTasks}
          placeholder={formProjectId ? '请选择任务' : '请先选择项目'}
        />
        <ProFormSelect
          name="fromTeamId"
          label="发起团队"
          rules={[{ required: true, message: '请选择发起团队' }]}
          options={teams.map((t) => ({ label: t.name, value: t.id }))}
        />
        <ProFormSelect
          name="toTeamId"
          label="接收团队（需要配合的团队）"
          rules={[{ required: true, message: '请选择接收团队' }]}
          options={teams.map((t) => ({ label: t.name, value: t.id }))}
        />
        <ProFormTextArea name="description" label="依赖说明" />
      </ModalForm>
    </PageContainer>
  );
}