import { UploadOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import {
  Button,
  Card,
  Descriptions,
  Empty,
  Form,
  Input,
  Modal,
  Popconfirm,
  Space,
  Table,
  Upload,
  message,
} from 'antd';
import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  archiveDocument,
  DOC_CATEGORY_OPTIONS,
  downloadDocument,
  getDocument,
  listDocumentVersions,
  publishDocument,
  restoreDocumentVersion,
  reviewDocument,
  uploadDocumentVersion,
  type DocumentVersion,
  type PmDocument,
} from '@/api/pm/document';
import AuthWrapper from '@/components/AuthWrapper';
import { DOC_STATUS_OPTIONS, REVIEW_STATUS_OPTIONS, renderTag } from '@/utils/pm';

function formatSize(size?: number) {
  if (!size) return '-';
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
  return `${(size / 1024 / 1024).toFixed(2)} MB`;
}

export default function DocumentDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const docId = Number(id);
  const [doc, setDoc] = useState<PmDocument | null>(null);
  const [versions, setVersions] = useState<DocumentVersion[]>([]);
  const [uploadOpen, setUploadOpen] = useState(false);
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploadNote, setUploadNote] = useState('');
  const [reviewOpen, setReviewOpen] = useState(false);
  const [reviewStatus, setReviewStatus] = useState<'APPROVED' | 'REJECTED'>('APPROVED');
  const [reviewComment, setReviewComment] = useState('');

  const load = useCallback(() => {
    if (!docId) return;
    getDocument(docId)
      .then((res) => setDoc(res))
      .catch(() => undefined);
    listDocumentVersions(docId)
      .then((res) => setVersions(res ?? []))
      .catch(() => undefined);
  }, [docId]);

  useEffect(() => {
    load();
  }, [load]);

  if (!doc) {
    return (
      <PageContainer title="文档详情" onBack={() => navigate('/document')}>
        <Card>
          <Empty description="加载中或文档不存在" />
        </Card>
      </PageContainer>
    );
  }

  const versionColumns = [
    { title: '版本', dataIndex: 'version', width: 90, render: (v: number) => `v${v}` },
    { title: '版本说明', dataIndex: 'note', render: (v?: string) => v || '-' },
    { title: '大小', dataIndex: 'fileSize', width: 110, render: (v?: number) => formatSize(v) },
    { title: '上传时间', dataIndex: 'createTime', width: 180 },
    {
      title: '操作',
      width: 200,
      render: (_: unknown, record: DocumentVersion) => [
        <AuthWrapper perm="pm:document:download" key="download">
          <a onClick={() => downloadDocument(docId, record.version)}>下载</a>
        </AuthWrapper>,
        record.version !== doc.currentVersion ? (
          <AuthWrapper perm="pm:document:restore" key="restore">
            <Popconfirm
              title={`确定将 v${record.version} 恢复为新版本吗？`}
              onConfirm={async () => {
                await restoreDocumentVersion(docId, record.id);
                message.success('恢复成功，已生成新版本');
                load();
              }}
            >
              <a>恢复此版本</a>
            </Popconfirm>
          </AuthWrapper>
        ) : (
          <span key="current" style={{ color: '#94a3b8' }}>
            当前版本
          </span>
        ),
      ],
    },
  ];

  return (
    <PageContainer
      title={doc.name}
      onBack={() => navigate('/document')}
      extra={
        <Space wrap>
          <AuthWrapper perm="pm:document:upload">
            <Button
              type="primary"
              icon={<UploadOutlined />}
              onClick={() => {
                setUploadFile(null);
                setUploadNote('');
                setUploadOpen(true);
              }}
            >
              上传新版本
            </Button>
          </AuthWrapper>
          {doc.status === 0 && (
            <AuthWrapper perm="pm:document:edit">
              <Popconfirm
                title="发布后项目成员将收到通知，确定发布吗？"
                onConfirm={async () => {
                  await publishDocument(docId);
                  message.success('已发布');
                  load();
                }}
              >
                <Button>发布</Button>
              </Popconfirm>
            </AuthWrapper>
          )}
          {doc.status === 1 && (
            <AuthWrapper perm="pm:document:edit">
              <Popconfirm
                title="确定归档该文档吗？"
                onConfirm={async () => {
                  await archiveDocument(docId);
                  message.success('已归档');
                  load();
                }}
              >
                <Button>归档</Button>
              </Popconfirm>
            </AuthWrapper>
          )}
          <AuthWrapper perm="pm:document:review">
            <Button
              onClick={() => {
                setReviewStatus('APPROVED');
                setReviewComment('');
                setReviewOpen(true);
              }}
            >
              审核
            </Button>
          </AuthWrapper>
          <AuthWrapper perm="pm:document:download">
            <Button onClick={() => downloadDocument(docId, doc.currentVersion)}>下载当前版本</Button>
          </AuthWrapper>
        </Space>
      }
    >
      <Card>
        <Descriptions column={{ xs: 1, md: 2 }}>
          <Descriptions.Item label="文档分类">
            {DOC_CATEGORY_OPTIONS.find((o) => o.value === doc.category)?.label ?? doc.category ?? '-'}
          </Descriptions.Item>
          <Descriptions.Item label="当前版本">v{doc.currentVersion}</Descriptions.Item>
          <Descriptions.Item label="发布状态">{renderTag(DOC_STATUS_OPTIONS, String(doc.status))}</Descriptions.Item>
          <Descriptions.Item label="审核状态">{renderTag(REVIEW_STATUS_OPTIONS, doc.reviewStatus)}</Descriptions.Item>
          <Descriptions.Item label="密级">{doc.securityLevel || '-'}</Descriptions.Item>
          <Descriptions.Item label="文件大小">{formatSize(doc.fileSize)}</Descriptions.Item>
          <Descriptions.Item label="审核意见" span={2}>
            {doc.reviewComment || '-'}
          </Descriptions.Item>
          <Descriptions.Item label="文档描述" span={2}>
            {doc.description || '暂无描述'}
          </Descriptions.Item>
        </Descriptions>
      </Card>

      <Card title={`历史版本（${versions.length}）`} style={{ marginTop: 16 }}>
        <Table<DocumentVersion>
          rowKey="id"
          size="small"
          pagination={false}
          dataSource={versions}
          columns={versionColumns}
          locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="尚未上传文件版本" /> }}
        />
      </Card>

      <Modal
        title="上传新版本"
        open={uploadOpen}
        onCancel={() => setUploadOpen(false)}
        destroyOnClose
        onOk={async () => {
          if (!uploadFile) {
            message.warning('请选择文件');
            return;
          }
          await uploadDocumentVersion(docId, uploadFile, uploadNote || undefined);
          message.success('上传成功');
          setUploadOpen(false);
          load();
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
            <Input placeholder="本次修改说明" value={uploadNote} onChange={(e) => setUploadNote(e.target.value)} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="文档审核"
        open={reviewOpen}
        onCancel={() => setReviewOpen(false)}
        onOk={async () => {
          await reviewDocument(docId, reviewStatus, reviewComment || undefined);
          message.success('审核结果已提交');
          setReviewOpen(false);
          load();
        }}
      >
        <Form layout="vertical">
          <Form.Item label="审核结果">
            <Space>
              <Button type={reviewStatus === 'APPROVED' ? 'primary' : 'default'} onClick={() => setReviewStatus('APPROVED')}>
                通过
              </Button>
              <Button danger type={reviewStatus === 'REJECTED' ? 'primary' : 'default'} onClick={() => setReviewStatus('REJECTED')}>
                驳回
              </Button>
            </Space>
          </Form.Item>
          <Form.Item label="审核意见">
            <Input.TextArea rows={3} value={reviewComment} onChange={(e) => setReviewComment(e.target.value)} />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}