import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDateTimePicker,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Descriptions, Modal, Popconfirm, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  createMinutes,
  pageMinutes,
  removeMinutes,
  updateMinutes,
  type MeetingMinutes,
  type MinutesSaveReq,
} from '@/api/pm/report';
import AuthWrapper from '@/components/AuthWrapper';

export default function MeetingMinutesPage() {
  const actionRef = useRef<ActionType>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<MeetingMinutes | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [viewing, setViewing] = useState<MeetingMinutes | null>(null);

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
  }, []);

  const reload = () => actionRef.current?.reload();

  const columns: ProColumns<MeetingMinutes>[] = [
    {
      title: '会议主题',
      dataIndex: 'title',
      ellipsis: true,
      render: (_, record) => <a onClick={() => setViewing(record)}>{record.title}</a>,
    },
    {
      title: '所属项目',
      dataIndex: 'projectId',
      width: 150,
      valueType: 'select',
      valueEnum: Object.fromEntries(projects.map((p) => [p.value, { text: p.label }])),
      render: (_, record) => projects.find((p) => p.value === record.projectId)?.label ?? '-',
    },
    { title: '关键字', dataIndex: 'keyword', hideInTable: true },
    { title: '会议时间', dataIndex: 'meetingTime', hideInSearch: true, width: 170, render: (_, record) => record.meetingTime?.replace('T', ' ') ?? '-' },
    { title: '会议地点', dataIndex: 'location', hideInSearch: true, width: 120 },
    { title: '参会人员', dataIndex: 'attendees', hideInSearch: true, ellipsis: true },
    {
      title: '操作',
      valueType: 'option',
      width: 150,
      fixed: 'right',
      render: (_, record) => [
        <a key="view" onClick={() => setViewing(record)}>
          查看
        </a>,
        <AuthWrapper perm="pm:report:minutes:edit" key="edit">
          <a
            onClick={() => {
              setEditing(record);
              setFormKey((k) => k + 1);
              setFormOpen(true);
            }}
          >
            编辑
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:report:minutes:remove" key="remove">
          <Popconfirm
            title="确定删除该会议纪要吗？"
            onConfirm={async () => {
              await removeMinutes(record.id);
              message.success('删除成功');
              reload();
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
      <ProTable<MeetingMinutes>
        headerTitle="会议纪要"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1050 }}
        request={async (params) => {
          const result = await pageMinutes({
            pageNum: params.current,
            pageSize: params.pageSize,
            projectId: params.projectId ? Number(params.projectId) : undefined,
            keyword: params.keyword as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:report:minutes:add" key="add">
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditing(null);
                setFormKey((k) => k + 1);
                setFormOpen(true);
              }}
            >
              新增纪要
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<MinutesSaveReq>
        key={formKey}
        title={editing ? '编辑会议纪要' : '新增会议纪要'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing, meetingTime: editing.meetingTime ?? undefined } : {}}
        onFinish={async (values) => {
          const payload = {
            ...values,
            projectId: values.projectId ? Number(values.projectId) : undefined,
          } as MinutesSaveReq;
          if (editing) {
            await updateMinutes(editing.id, payload);
            message.success('更新成功');
          } else {
            await createMinutes(payload);
            message.success('创建成功');
          }
          reload();
          return true;
        }}
      >
        <ProFormText name="title" label="会议主题" rules={[{ required: true, message: '请输入会议主题' }]} />
        <ProFormSelect name="projectId" label="所属项目" allowClear options={projects} />
        <ProFormDateTimePicker
          name="meetingTime"
          label="会议时间"
          fieldProps={{ style: { width: '100%' } }}
          transform={(value: string) => ({ meetingTime: value ? value.replace(' ', 'T') : undefined })}
        />
        <ProFormText name="location" label="会议地点" />
        <ProFormText name="attendees" label="参会人员" placeholder="多人用逗号分隔" />
        <ProFormTextArea name="content" label="会议内容" rules={[{ required: true, message: '请填写会议内容' }]} />
        <ProFormTextArea name="decisions" label="会议决议" />
      </ModalForm>

      <Modal title="会议纪要详情" open={Boolean(viewing)} onCancel={() => setViewing(null)} footer={null} width={720} destroyOnClose>
        {viewing && (
          <Descriptions bordered column={1} size="small">
            <Descriptions.Item label="会议主题">{viewing.title}</Descriptions.Item>
            <Descriptions.Item label="会议时间">{viewing.meetingTime?.replace('T', ' ') ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="会议地点">{viewing.location || '-'}</Descriptions.Item>
            <Descriptions.Item label="参会人员">{viewing.attendees || '-'}</Descriptions.Item>
            <Descriptions.Item label="会议内容">
              <div style={{ whiteSpace: 'pre-wrap' }}>{viewing.content || '-'}</div>
            </Descriptions.Item>
            <Descriptions.Item label="会议决议">
              <div style={{ whiteSpace: 'pre-wrap' }}>{viewing.decisions || '-'}</div>
            </Descriptions.Item>
          </Descriptions>
        )}
      </Modal>
    </PageContainer>
  );
}