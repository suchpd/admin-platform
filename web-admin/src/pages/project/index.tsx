import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDatePicker,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Popconfirm, Progress, message } from 'antd';
import { useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  createProject,
  pageProjects,
  removeProject,
  updateProject,
  type PmProject,
  type ProjectSaveReq,
} from '@/api/pm/project';
import { userOptions } from '@/api/system/user';
import AuthWrapper from '@/components/AuthWrapper';
import { PROJECT_STATUS_OPTIONS, renderTag } from '@/utils/pm';

export default function ProjectList() {
  const navigate = useNavigate();
  const actionRef = useRef<ActionType>();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<PmProject | null>(null);
  const [formKey, setFormKey] = useState(0);

  const openCreate = () => {
    setEditing(null);
    setFormKey((k) => k + 1);
    setOpen(true);
  };
  const openEdit = (record: PmProject) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setOpen(true);
  };

  const columns: ProColumns<PmProject>[] = [
    {
      title: '项目名称',
      dataIndex: 'name',
      render: (_, record) => <a onClick={() => navigate(`/project/${record.id}`)}>{record.name}</a>,
    },
    { title: '项目编码', dataIndex: 'code', width: 140 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(PROJECT_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(PROJECT_STATUS_OPTIONS, record.status),
    },
    { title: '项目经理', dataIndex: 'managerName', hideInSearch: true, width: 110 },
    {
      title: '进度',
      dataIndex: 'progress',
      hideInSearch: true,
      width: 150,
      render: (_, record) => (
        <Progress percent={Math.round(Number(record.progress ?? 0))} size="small" />
      ),
    },
    {
      title: '任务',
      hideInSearch: true,
      width: 100,
      render: (_, record) => `${record.completedTasks ?? 0}/${record.totalTasks ?? 0}`,
    },
    { title: '计划周期', hideInSearch: true, width: 200, render: (_, record) => `${record.startDate ?? '-'} ~ ${record.endDate ?? '-'}` },
    {
      title: '操作',
      valueType: 'option',
      width: 190,
      fixed: 'right',
      render: (_, record) => [
        <a key="view" onClick={() => navigate(`/project/${record.id}`)}>
          详情
        </a>,
        <AuthWrapper perm="pm:project:edit" key="edit">
          <a onClick={() => openEdit(record)}>编辑</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:project:remove" key="remove">
          <Popconfirm
            title="确定删除该项目吗？项目下的任务、迭代等数据将不可用"
            onConfirm={async () => {
              await removeProject(record.id);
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
      <ProTable<PmProject>
        headerTitle="项目列表"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1100 }}
        request={async (params) => {
          const result = await pageProjects({
            pageNum: params.current,
            pageSize: params.pageSize,
            name: params.name as string | undefined,
            status: params.status as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:project:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
              新增项目
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<ProjectSaveReq & { startDate?: string | null; endDate?: string | null }>
        key={formKey}
        title={editing ? '编辑项目' : '新增项目'}
        open={open}
        onOpenChange={setOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={
          editing
            ? {
                name: editing.name,
                code: editing.code,
                status: editing.status,
                managerId: editing.managerId,
                description: editing.description,
                startDate: editing.startDate ?? undefined,
                endDate: editing.endDate ?? undefined,
              }
            : { status: 'PLANNING' }
        }
        onFinish={async (values) => {
          const payload = {
            ...values,
            managerId: values.managerId ? Number(values.managerId) : undefined,
          } as ProjectSaveReq;
          if (editing) {
            await updateProject(editing.id, payload);
            message.success('更新成功');
          } else {
            await createProject(payload);
            message.success('创建成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormText name="name" label="项目名称" rules={[{ required: true, message: '请输入项目名称' }]} />
        <ProFormText name="code" label="项目编码" rules={[{ required: true, message: '请输入项目编码' }]} />
        <ProFormSelect name="status" label="项目状态" options={PROJECT_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))} />
        <ProFormSelect
          name="managerId"
          label="项目经理"
          showSearch
          request={async () => {
            const users = await userOptions();
            return users.map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId }));
          }}
        />
        <ProFormDatePicker name="startDate" label="计划开始日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormDatePicker name="endDate" label="计划结束日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormTextArea name="description" label="项目描述" />
      </ModalForm>
    </PageContainer>
  );
}