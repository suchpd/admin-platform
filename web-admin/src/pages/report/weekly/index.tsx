import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDatePicker,
  ProFormSelect,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Descriptions, Form, Input, Modal, Popconfirm, Radio, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  approveWeeklyReport,
  createWeeklyReport,
  pageWeeklyReports,
  removeWeeklyReport,
  submitWeeklyReport,
  updateWeeklyReport,
  WEEKLY_STATUS_OPTIONS,
  type WeeklyReport,
  type WeeklySaveReq,
} from '@/api/pm/report';
import AuthWrapper from '@/components/AuthWrapper';
import { WEEKLY_STATUS_MAP, renderTag } from '@/utils/pm';

export default function WeeklyReportPage() {
  const actionRef = useRef<ActionType>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<WeeklyReport | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [viewing, setViewing] = useState<WeeklyReport | null>(null);
  const [approveTarget, setApproveTarget] = useState<WeeklyReport | null>(null);
  const [approveStatus, setApproveStatus] = useState('APPROVED');
  const [approveComment, setApproveComment] = useState('');

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
  }, []);

  const reload = () => actionRef.current?.reload();

  const openForm = (record: WeeklyReport | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setFormOpen(true);
  };

  const columns: ProColumns<WeeklyReport>[] = [
    {
      title: '周报周期',
      width: 210,
      render: (_, record) => (
        <a onClick={() => setViewing(record)}>
          {record.weekStart} ~ {record.weekEnd}
        </a>
      ),
    },
    {
      title: '所属项目',
      dataIndex: 'projectId',
      width: 160,
      valueType: 'select',
      valueEnum: Object.fromEntries(projects.map((p) => [p.value, { text: p.label }])),
      render: (_, record) => record.projectName ?? projects.find((p) => p.value === record.projectId)?.label ?? '-',
    },
    { title: '提交人', dataIndex: 'userName', hideInSearch: true, width: 100, render: (_, record) => record.userName ?? '-' },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(WEEKLY_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(WEEKLY_STATUS_MAP, record.status),
    },
    { title: '本周工作内容', dataIndex: 'content', hideInSearch: true, ellipsis: true },
    {
      title: '操作',
      valueType: 'option',
      width: 230,
      fixed: 'right',
      render: (_, record) => [
        <a key="view" onClick={() => setViewing(record)}>
          查看
        </a>,
        record.status !== 'SUBMITTED' && record.status !== 'APPROVED' ? (
          <AuthWrapper perm="pm:report:weekly:edit" key="edit">
            <a onClick={() => openForm(record)}>编辑</a>
          </AuthWrapper>
        ) : null,
        record.status === 'DRAFT' || record.status === 'REJECTED' ? (
          <AuthWrapper perm="pm:report:weekly:edit" key="submit">
            <Popconfirm
              title="提交后将进入审批流程，确定提交吗？"
              onConfirm={async () => {
                await submitWeeklyReport(record.id);
                message.success('已提交');
                reload();
              }}
            >
              <a>提交</a>
            </Popconfirm>
          </AuthWrapper>
        ) : null,
        record.status === 'SUBMITTED' ? (
          <AuthWrapper perm="pm:report:weekly:approve" key="approve">
            <a
              onClick={() => {
                setApproveTarget(record);
                setApproveStatus('APPROVED');
                setApproveComment('');
              }}
            >
              审批
            </a>
          </AuthWrapper>
        ) : null,
        <AuthWrapper perm="pm:report:weekly:remove" key="remove">
          <Popconfirm
            title="确定删除该周报吗？"
            onConfirm={async () => {
              await removeWeeklyReport(record.id);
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
      <ProTable<WeeklyReport>
        headerTitle="周报管理"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1200 }}
        request={async (params) => {
          const result = await pageWeeklyReports({
            pageNum: params.current,
            pageSize: params.pageSize,
            projectId: params.projectId ? Number(params.projectId) : undefined,
            status: params.status as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:report:weekly:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增周报
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<WeeklySaveReq>
        key={formKey}
        title={editing ? '编辑周报' : '新增周报'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : {}}
        onFinish={async (values) => {
          const payload = { ...values, projectId: Number(values.projectId) } as WeeklySaveReq;
          if (editing) {
            await updateWeeklyReport(editing.id, payload);
            message.success('更新成功');
          } else {
            await createWeeklyReport(payload);
            message.success('创建成功');
          }
          reload();
          return true;
        }}
      >
        <ProFormSelect
          name="projectId"
          label="所属项目"
          rules={[{ required: true, message: '请选择项目' }]}
          options={projects}
        />
        <ProFormDatePicker
          name="weekStart"
          label="周开始日期"
          rules={[{ required: true, message: '请选择开始日期' }]}
          fieldProps={{ style: { width: '100%' } }}
        />
        <ProFormDatePicker
          name="weekEnd"
          label="周结束日期"
          rules={[{ required: true, message: '请选择结束日期' }]}
          fieldProps={{ style: { width: '100%' } }}
        />
        <ProFormTextArea name="content" label="本周工作内容" rules={[{ required: true, message: '请填写本周工作内容' }]} />
        <ProFormTextArea name="planContent" label="下周工作计划" />
        <ProFormTextArea name="riskContent" label="风险与问题" />
      </ModalForm>

      <Modal
        title="周报详情"
        open={Boolean(viewing)}
        onCancel={() => setViewing(null)}
        footer={null}
        width={720}
        destroyOnClose
      >
        {viewing && (
          <Descriptions bordered column={1} size="small">
            <Descriptions.Item label="周期">{viewing.weekStart} ~ {viewing.weekEnd}</Descriptions.Item>
            <Descriptions.Item label="状态">{renderTag(WEEKLY_STATUS_MAP, viewing.status)}</Descriptions.Item>
            <Descriptions.Item label="本周工作内容">
              <div style={{ whiteSpace: 'pre-wrap' }}>{viewing.content || '-'}</div>
            </Descriptions.Item>
            <Descriptions.Item label="下周工作计划">
              <div style={{ whiteSpace: 'pre-wrap' }}>{viewing.planContent || '-'}</div>
            </Descriptions.Item>
            <Descriptions.Item label="风险与问题">
              <div style={{ whiteSpace: 'pre-wrap' }}>{viewing.riskContent || '-'}</div>
            </Descriptions.Item>
            {viewing.approveComment && (
              <Descriptions.Item label="审批意见">{viewing.approveComment}</Descriptions.Item>
            )}
          </Descriptions>
        )}
      </Modal>

      <Modal
        title="审批周报"
        open={Boolean(approveTarget)}
        onCancel={() => setApproveTarget(null)}
        destroyOnClose
        onOk={async () => {
          if (!approveTarget) return;
          await approveWeeklyReport(approveTarget.id, approveStatus, approveComment || undefined);
          message.success('审批完成');
          setApproveTarget(null);
          reload();
        }}
      >
        <Form layout="vertical">
          <Form.Item label="审批结果">
            <Radio.Group value={approveStatus} onChange={(e) => setApproveStatus(e.target.value)}>
              <Radio value="APPROVED">通过</Radio>
              <Radio value="REJECTED">驳回</Radio>
            </Radio.Group>
          </Form.Item>
          <Form.Item label="审批意见">
            <Input.TextArea rows={3} value={approveComment} onChange={(e) => setApproveComment(e.target.value)} />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}