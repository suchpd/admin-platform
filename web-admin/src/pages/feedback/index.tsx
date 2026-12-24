import { DownloadOutlined, PlusOutlined, UploadOutlined } from '@ant-design/icons';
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
import { Button, Form, Input, Modal, Popconfirm, Select, Upload, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  createFeedback,
  exportFeedbacks,
  importFeedbacks,
  pageFeedbacks,
  removeFeedback,
  TRACK_STATUS_OPTIONS,
  updateFeedback,
  updateFeedbackTrackStatus,
  type FeedbackSaveReq,
  type TrialFeedback,
} from '@/api/pm/feedback';
import AuthWrapper from '@/components/AuthWrapper';
import { FEEDBACK_TRACK_OPTIONS, FEEDBACK_TYPE_OPTIONS, renderTag } from '@/utils/pm';

const isoFromPicker = (value?: string) => (value ? value.replace(' ', 'T') : undefined);

export default function FeedbackList() {
  const actionRef = useRef<ActionType>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<TrialFeedback | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [handleOpen, setHandleOpen] = useState(false);
  const [handling, setHandling] = useState<TrialFeedback | null>(null);
  const [handleForm] = Form.useForm<{ trackStatus: string; handleStatus?: string }>();
  const [importOpen, setImportOpen] = useState(false);
  const [importFile, setImportFile] = useState<File | null>(null);
  const [lastQuery, setLastQuery] = useState<Record<string, unknown>>({});

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
  }, []);

  const openForm = (record: TrialFeedback | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setFormOpen(true);
  };

  const columns: ProColumns<TrialFeedback>[] = [
    { title: '编号', dataIndex: 'feedbackNo', width: 170, hideInSearch: true },
    {
      title: '关键字',
      dataIndex: 'keyword',
      hideInTable: true,
    },
    {
      title: '反馈内容',
      dataIndex: 'content',
      ellipsis: true,
      hideInSearch: true,
      render: (_, record) => <span title={record.content}>{record.content}</span>,
    },
    {
      title: '类型',
      dataIndex: 'feedbackType',
      width: 80,
      valueType: 'select',
      valueEnum: Object.fromEntries(FEEDBACK_TYPE_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(FEEDBACK_TYPE_OPTIONS, record.feedbackType),
    },
    { title: '所属项目', dataIndex: 'projectId', width: 130, valueType: 'select', valueEnum: Object.fromEntries(projects.map((p) => [p.value, { text: p.label }])), render: (_, r) => projects.find((p) => p.value === r.projectId)?.label ?? '-' },
    { title: '应用名称', dataIndex: 'appName', hideInSearch: true, width: 120 },
    { title: '反馈人', dataIndex: 'reporter', hideInSearch: true, width: 90 },
    {
      title: '跟踪状态',
      dataIndex: 'trackStatus',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(TRACK_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(FEEDBACK_TRACK_OPTIONS, record.trackStatus),
    },
    { title: '处理情况', dataIndex: 'handleStatus', hideInSearch: true, ellipsis: true, width: 160 },
    { title: '创建时间', dataIndex: 'createTime', hideInSearch: true, width: 160 },
    {
      title: '操作',
      valueType: 'option',
      width: 180,
      fixed: 'right',
      render: (_, record) => [
        <AuthWrapper perm="pm:feedback:handle" key="handle">
          <a
            onClick={() => {
              setHandling(record);
              handleForm.setFieldsValue({ trackStatus: record.trackStatus, handleStatus: record.handleStatus });
              setHandleOpen(true);
            }}
          >
            处理
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:feedback:edit" key="edit">
          <a onClick={() => openForm(record)}>编辑</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:feedback:remove" key="remove">
          <Popconfirm
            title="确定删除该反馈吗？"
            onConfirm={async () => {
              await removeFeedback(record.id);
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
      <ProTable<TrialFeedback>
        headerTitle="试运行反馈"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1300 }}
        request={async (params) => {
          const query = {
            pageNum: params.current,
            pageSize: params.pageSize,
            keyword: params.keyword as string | undefined,
            feedbackType: params.feedbackType as string | undefined,
            trackStatus: params.trackStatus as string | undefined,
            projectId: params.projectId ? Number(params.projectId) : undefined,
          };
          setLastQuery(query);
          const result = await pageFeedbacks(query);
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:feedback:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增反馈
            </Button>
          </AuthWrapper>,
          <AuthWrapper perm="pm:feedback:import" key="import">
            <Button icon={<UploadOutlined />} onClick={() => setImportOpen(true)}>
              导入
            </Button>
          </AuthWrapper>,
          <AuthWrapper perm="pm:feedback:export" key="export">
            <Button icon={<DownloadOutlined />} onClick={() => exportFeedbacks(lastQuery as never)}>
              导出
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<FeedbackSaveReq>
        key={formKey}
        title={editing ? '编辑反馈' : '新增反馈'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing, reportTime: editing.reportTime ?? undefined } : {}}
        onFinish={async (values) => {
          const payload = { ...values, projectId: values.projectId ? Number(values.projectId) : undefined } as FeedbackSaveReq;
          if (editing) {
            await updateFeedback(editing.id, payload);
            message.success('更新成功');
          } else {
            await createFeedback(payload);
            message.success('创建成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormSelect
          name="feedbackType"
          label="反馈类型"
          rules={[{ required: true, message: '请选择类型' }]}
          options={FEEDBACK_TYPE_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
        />
        <ProFormText name="appName" label="应用名称" />
        <ProFormText name="menuName" label="功能菜单" />
        <ProFormTextArea name="content" label="反馈内容" rules={[{ required: true, message: '请输入反馈内容' }]} />
        <ProFormSelect name="projectId" label="所属项目" allowClear options={projects} />
        <ProFormText name="reporter" label="反馈人" />
        <ProFormText name="reportUnit" label="反馈单位" />
        <ProFormDateTimePicker
          name="reportTime"
          label="反馈时间"
          fieldProps={{ style: { width: '100%' } }}
          transform={(value: string) => ({ reportTime: isoFromPicker(value) })}
        />
        <ProFormSelect
          name="trackStatus"
          label="跟踪状态"
          initialValue="未处理"
          options={TRACK_STATUS_OPTIONS}
        />
        <ProFormTextArea name="handleStatus" label="处理情况" />
      </ModalForm>

      <Modal
        title={`处理反馈${handling ? ` - ${handling.feedbackNo}` : ''}`}
        open={handleOpen}
        onCancel={() => setHandleOpen(false)}
        destroyOnClose
        onOk={() => handleForm.submit()}
      >
        <Form
          form={handleForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!handling) return;
            await updateFeedbackTrackStatus(handling.id, values.trackStatus, values.handleStatus);
            message.success('已更新处理状态');
            setHandleOpen(false);
            actionRef.current?.reload();
          }}
        >
          <Form.Item name="trackStatus" label="跟踪状态" rules={[{ required: true, message: '请选择跟踪状态' }]}>
            <Select options={TRACK_STATUS_OPTIONS} />
          </Form.Item>
          <Form.Item name="handleStatus" label="处理情况说明">
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="导入反馈"
        open={importOpen}
        onCancel={() => setImportOpen(false)}
        onOk={async () => {
          if (!importFile) {
            message.warning('请选择导入文件');
            return;
          }
          const res = await importFeedbacks(importFile);
          message.success(`导入完成：成功 ${res.success ?? 0} 条，失败 ${res.failed ?? 0} 条`);
          setImportOpen(false);
          setImportFile(null);
          actionRef.current?.reload();
        }}
      >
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