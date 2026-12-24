import { PlusOutlined, UploadOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Form, Input, Modal, Popconfirm, Upload, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { allProjects } from '@/api/pm/project';
import {
  createDocument,
  DOC_CATEGORY_OPTIONS,
  downloadDocument,
  pageDocuments,
  removeDocument,
  updateDocument,
  uploadDocumentVersion,
  type DocumentSaveReq,
  type PmDocument,
} from '@/api/pm/document';
import AuthWrapper from '@/components/AuthWrapper';
import { DOC_STATUS_OPTIONS, REVIEW_STATUS_OPTIONS, renderTag } from '@/utils/pm';

export default function DocumentList() {
  const navigate = useNavigate();
  const actionRef = useRef<ActionType>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<PmDocument | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [uploadTarget, setUploadTarget] = useState<PmDocument | null>(null);
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploadNote, setUploadNote] = useState('');

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
  }, []);

  const openForm = (record: PmDocument | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setFormOpen(true);
  };

  const columns: ProColumns<PmDocument>[] = [
    {
      title: '文档名称',
      dataIndex: 'name',
      ellipsis: true,
      render: (_, record) => <a onClick={() => navigate(`/document/${record.id}`)}>{record.name}</a>,
    },
    {
      title: '所属项目',
      dataIndex: 'projectId',
      width: 150,
      valueType: 'select',
      valueEnum: Object.fromEntries(projects.map((p) => [p.value, { text: p.label }])),
      render: (_, record) => projects.find((p) => p.value === record.projectId)?.label ?? '-',
    },
    {
      title: '分类',
      dataIndex: 'category',
      width: 110,
      hideInSearch: true,
      render: (_, record) => DOC_CATEGORY_OPTIONS.find((o) => o.value === record.category)?.label ?? record.category ?? '-',
    },
    { title: '版本', dataIndex: 'currentVersion', hideInSearch: true, width: 80, render: (_, record) => `v${record.currentVersion ?? 0}` },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      hideInSearch: true,
      render: (_, record) => renderTag(DOC_STATUS_OPTIONS, String(record.status)),
    },
    {
      title: '审核状态',
      dataIndex: 'reviewStatus',
      width: 100,
      hideInSearch: true,
      render: (_, record) => renderTag(REVIEW_STATUS_OPTIONS, record.reviewStatus),
    },
    { title: '创建时间', dataIndex: 'createTime', hideInSearch: true, width: 170 },
    {
      title: '操作',
      valueType: 'option',
      width: 220,
      fixed: 'right',
      render: (_, record) => [
        <a key="view" onClick={() => navigate(`/document/${record.id}`)}>
          详情
        </a>,
        <AuthWrapper perm="pm:document:upload" key="upload">
          <a
            onClick={() => {
              setUploadTarget(record);
              setUploadFile(null);
              setUploadNote('');
            }}
          >
            上传版本
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:document:download" key="download">
          <a onClick={() => downloadDocument(record.id, record.currentVersion)}>下载</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:document:edit" key="edit">
          <a onClick={() => openForm(record)}>编辑</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:document:remove" key="remove">
          <Popconfirm
            title="确定删除该文档及其所有版本吗？"
            onConfirm={async () => {
              await removeDocument(record.id);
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
      <ProTable<PmDocument>
        headerTitle="文档管理"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1200 }}
        request={async (params) => {
          const result = await pageDocuments({
            pageNum: params.current,
            pageSize: params.pageSize,
            projectId: params.projectId ? Number(params.projectId) : undefined,
            name: params.name as string | undefined,
            category: params.category as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:document:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增文档
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<DocumentSaveReq>
        key={formKey}
        title={editing ? '编辑文档' : '新增文档'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : {}}
        onFinish={async (values) => {
          const payload = { ...values, projectId: Number(values.projectId) } as DocumentSaveReq;
          if (editing) {
            await updateDocument(editing.id, payload);
            message.success('更新成功');
          } else {
            await createDocument(payload);
            message.success('创建成功，可上传文档文件版本');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormText name="name" label="文档名称" rules={[{ required: true, message: '请输入文档名称' }]} />
        <ProFormSelect
          name="projectId"
          label="所属项目"
          rules={[{ required: true, message: '请选择项目' }]}
          options={projects}
        />
        <ProFormSelect name="category" label="文档分类" options={DOC_CATEGORY_OPTIONS} />
        <ProFormText name="securityLevel" label="密级" placeholder="如 公开/内部/秘密" />
        <ProFormTextArea name="description" label="文档描述" />
      </ModalForm>

      <Modal
        title={`上传新版本${uploadTarget ? ` - ${uploadTarget.name}` : ''}`}
        open={Boolean(uploadTarget)}
        onCancel={() => setUploadTarget(null)}
        destroyOnClose
        onOk={async () => {
          if (!uploadTarget) return;
          if (!uploadFile) {
            message.warning('请选择要上传的文件');
            return;
          }
          await uploadDocumentVersion(uploadTarget.id, uploadFile, uploadNote || undefined);
          message.success('上传成功，已生成新版本');
          setUploadTarget(null);
          actionRef.current?.reload();
        }}
      >
        <Form layout="vertical">
          <Form.Item label="文件">
            <Upload
              maxCount={1}
              beforeUpload={(file) => {
                setUploadFile(file);
                return false;
              }}
              onRemove={() => setUploadFile(null)}
            >
              <Button icon={<UploadOutlined />}>选择文件</Button>
            </Upload>
          </Form.Item>
          <Form.Item label="版本说明">
            <Input
              placeholder="如：修订第三章"
              value={uploadNote}
              onChange={(e) => setUploadNote(e.target.value)}
            />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}