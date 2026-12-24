import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
import { PageContainer, ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import { Button, Modal, Popconfirm, Progress, Select, Space, Upload, message } from 'antd';
import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { allProjects, type PmProject } from '@/api/pm/project';
import {
  batchTasks,
  deleteTask,
  downloadTaskTemplate,
  importTasks,
  pageTasks,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_OPTIONS,
  type PmTask,
} from '@/api/pm/task';
import { userOptions } from '@/api/system/user';
import AuthWrapper from '@/components/AuthWrapper';
import TaskDetailDrawer from '@/components/pm/TaskDetailDrawer';
import TaskFormModal from '@/components/pm/TaskFormModal';
import { usePermission } from '@/hooks/usePermission';
import { CROSS_STATUS_OPTIONS, TASK_PRIORITY_MAP, TASK_STATUS_MAP, renderTag, shortDate } from '@/utils/pm';

export default function TaskList() {
  const actionRef = useRef<ActionType>();
  const navigate = useNavigate();
  const { hasPermission } = usePermission();
  const [projects, setProjects] = useState<PmProject[]>([]);
  const [users, setUsers] = useState<Array<{ label: string; value: number }>>([]);
  const [selectedKeys, setSelectedKeys] = useState<number[]>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<PmTask | null>(null);
  const [detailId, setDetailId] = useState<number | null>(null);
  const [importOpen, setImportOpen] = useState(false);
  const [importProjectId, setImportProjectId] = useState<number | undefined>();
  const [importFile, setImportFile] = useState<File | null>(null);
  const [importing, setImporting] = useState(false);

  const canBatchStatus = hasPermission('pm:task:status');
  const canBatchAssign = hasPermission('pm:task:edit') || hasPermission('pm:task:batchAssign');
  const canBatchProgress = hasPermission('pm:task:edit') || hasPermission('pm:task:batchProgress');
  const canRemove = hasPermission('pm:task:remove');

  useEffect(() => {
    allProjects()
      .then((list) => setProjects(list ?? []))
      .catch(() => undefined);
    userOptions()
      .then((list) => setUsers((list ?? []).map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId }))))
      .catch(() => undefined);
  }, []);

  const projectName = useCallback(
    (id?: number) => projects.find((p) => p.id === id)?.name ?? id ?? '-',
    [projects],
  );

  const doBatch = async (action: string, extra: { value?: string; longValue?: number; decimalValue?: number }) => {
    if (selectedKeys.length === 0) return;
    await batchTasks({ ids: selectedKeys, action, ...extra });
    message.success('批量操作成功');
    setSelectedKeys([]);
    actionRef.current?.reload();
  };

  const columns: ProColumns<PmTask>[] = [
    {
      title: '任务标题',
      dataIndex: 'title',
      ellipsis: true,
      render: (_, record) => <a onClick={() => setDetailId(record.id)}>{record.title}</a>,
    },
    {
      title: '所属项目',
      dataIndex: 'projectId',
      width: 160,
      valueType: 'select',
      valueEnum: Object.fromEntries(projects.map((p) => [p.id, { text: p.name }])),
      render: (_, record) => record.projectName ?? projectName(record.projectId),
    },
    { title: '关键字', dataIndex: 'keyword', hideInTable: true, hideInSearch: false },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(TASK_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(TASK_STATUS_MAP, record.status),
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
      title: '负责人',
      dataIndex: 'assigneeId',
      width: 110,
      valueType: 'select',
      valueEnum: Object.fromEntries(users.map((u) => [u.value, { text: u.label }])),
      render: (_, record) => record.assigneeName ?? '-',
    },
    { title: '开始日期', dataIndex: 'startDate', hideInSearch: true, width: 110, render: (_, record) => shortDate(record.startDate) },
    { title: '截止日期', dataIndex: 'dueDate', hideInSearch: true, width: 110, render: (_, record) => shortDate(record.dueDate) },
    {
      title: '进度',
      dataIndex: 'progress',
      hideInSearch: true,
      width: 140,
      render: (_, record) => <Progress percent={Math.round(Number(record.progress ?? 0))} size="small" />,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 160,
      fixed: 'right',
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
        <AuthWrapper perm="pm:task:remove" key="del">
          <Popconfirm
            title="确定删除该任务吗？"
            onConfirm={async () => {
              await deleteTask(record.id);
              message.success('删除成功');
              actionRef.current?.reload();
            }}
          >
            <a style={{ color: '#dc2626' }}>删除</a>
          </Popconfirm>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<PmTask>
        headerTitle="任务列表"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1200 }}
        rowSelection={{
          selectedRowKeys: selectedKeys,
          onChange: (keys) => setSelectedKeys(keys.map(Number)),
        }}
        tableAlertRender={({ selectedRowKeys }) => <span>已选择 {selectedRowKeys.length} 项任务</span>}
        tableAlertOptionRender={() => (
          <Space wrap>
            {canBatchStatus && (
              <Select
                size="small"
                placeholder="批量改状态"
                style={{ width: 130 }}
                value={undefined}
                options={TASK_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
                onChange={(value) => doBatch('status', { value })}
              />
            )}
            {canBatchAssign && (
              <Select
                size="small"
                placeholder="批量分配负责人"
                style={{ width: 170 }}
                showSearch
                optionFilterProp="label"
                value={undefined}
                options={users}
                onChange={(value) => doBatch('assignee', { longValue: Number(value) })}
              />
            )}
            {canBatchProgress && (
              <Select
                size="small"
                placeholder="批量更新进度"
                style={{ width: 140 }}
                value={undefined}
                options={[0, 20, 40, 60, 80, 100].map((v) => ({ label: `${v}%`, value: v }))}
                onChange={(value) => doBatch('progress', { decimalValue: Number(value) })}
              />
            )}
            {canRemove && (
              <Popconfirm title="确定批量删除选中任务吗？" onConfirm={() => doBatch('delete', {})}>
                <Button size="small" danger>
                  批量删除
                </Button>
              </Popconfirm>
            )}
          </Space>
        )}
        request={async (params) => {
          const result = await pageTasks({
            pageNum: params.current,
            pageSize: params.pageSize,
            projectId: params.projectId ? Number(params.projectId) : undefined,
            status: params.status as string | undefined,
            priority: params.priority as string | undefined,
            assigneeId: params.assigneeId ? Number(params.assigneeId) : undefined,
            keyword: params.keyword as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:task:add" key="add">
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditing(null);
                setFormOpen(true);
              }}
            >
              新增任务
            </Button>
          </AuthWrapper>,
          <AuthWrapper perm="pm:task:import" key="import">
            <Button icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>
              导入任务
            </Button>
          </AuthWrapper>,
          <Button key="tpl" icon={<DownloadOutlined />} onClick={() => downloadTaskTemplate()}>
            下载模板
          </Button>,
          <Button key="gantt" onClick={() => navigate('/task/gantt')}>
            甘特图
          </Button>,
        ]}
      />

      <TaskFormModal
        open={formOpen}
        task={editing}
        defaultProjectId={editing?.projectId}
        onOpenChange={setFormOpen}
        onSaved={() => actionRef.current?.reload()}
      />
      <TaskDetailDrawer taskId={detailId} open={detailId != null} onClose={() => setDetailId(null)} onChanged={() => actionRef.current?.reload()} />

      <Modal
        title="导入任务"
        open={importOpen}
        onCancel={() => setImportOpen(false)}
        destroyOnClose
        onOk={async () => {
          if (!importProjectId) {
            message.warning('请选择目标项目');
            return;
          }
          if (!importFile) {
            message.warning('请选择导入文件');
            return;
          }
          setImporting(true);
          try {
            const res = await importTasks(importFile, importProjectId);
            message.success(`导入完成：成功 ${res.success ?? 0} 条，失败 ${res.failed ?? 0} 条`);
            if (res.errors?.length) {
              Modal.warning({
                title: '部分数据导入失败',
                width: 600,
                content: (
                  <div style={{ maxHeight: 300, overflowY: 'auto' }}>
                    {res.errors.map((err, idx) => (
                      <div key={idx}>{err}</div>
                    ))}
                  </div>
                ),
              });
            }
            setImportOpen(false);
            setImportFile(null);
            actionRef.current?.reload();
          } finally {
            setImporting(false);
          }
        }}
        confirmLoading={importing}
      >
        <div style={{ marginBottom: 12 }}>
          <div style={{ marginBottom: 6 }}>目标项目</div>
          <Select
            style={{ width: '100%' }}
            placeholder="请选择项目"
            value={importProjectId}
            onChange={setImportProjectId}
            options={projects.map((p) => ({ label: p.name, value: p.id }))}
          />
        </div>
        <Upload
          accept=".xlsx,.xls"
          maxCount={1}
          beforeUpload={(file) => {
            setImportFile(file);
            return false;
          }}
          onRemove={() => setImportFile(null)}
        >
          <Button icon={<UploadOutlined />}>选择 Excel 文件</Button>
        </Upload>
      </Modal>
    </PageContainer>
  );
}