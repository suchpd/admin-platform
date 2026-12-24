import { PlusOutlined } from '@ant-design/icons';
import { ModalForm, PageContainer, ProFormDigit, ProFormSelect, ProFormText, ProFormTextArea, ProTable, type ActionType, type ProColumns } from '@ant-design/pro-components';
import { Button, Card, Col, Empty, Form, Input, List, Modal, Popconfirm, Row, Tag, message } from 'antd';
import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  createArticle,
  createCategory,
  deleteArticle,
  deleteCategory,
  listCategories,
  pageArticles,
  updateArticle,
  updateCategory,
  type KnowledgeArticle,
  type KnowledgeCategory,
} from '@/api/pm/knowledge';
import AuthWrapper from '@/components/AuthWrapper';

export default function KnowledgePage() {
  const navigate = useNavigate();
  const actionRef = useRef<ActionType>();
  const [categories, setCategories] = useState<KnowledgeCategory[]>([]);
  const [categoryId, setCategoryId] = useState<number | undefined>();
  const [catOpen, setCatOpen] = useState(false);
  const [editingCat, setEditingCat] = useState<KnowledgeCategory | null>(null);
  const [catKey, setCatKey] = useState(0);
  const [articleOpen, setArticleOpen] = useState(false);
  const [editingArticle, setEditingArticle] = useState<KnowledgeArticle | null>(null);
  const [articleKey, setArticleKey] = useState(0);

  const loadCategories = useCallback(() => {
    listCategories()
      .then((res) => setCategories(res ?? []))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  const reload = () => actionRef.current?.reload();

  const columns: ProColumns<KnowledgeArticle>[] = [
    {
      title: '文章标题',
      dataIndex: 'title',
      ellipsis: true,
      render: (_, record) => <a onClick={() => navigate(`/knowledge/${record.id}`)}>{record.title}</a>,
    },
    {
      title: '分类',
      dataIndex: 'categoryId',
      width: 130,
      hideInSearch: true,
      render: (_, record) => record.categoryName ?? categories.find((c) => c.id === record.categoryId)?.name ?? '-',
    },
    { title: '作者', dataIndex: 'authorName', hideInSearch: true, width: 100, render: (_, record) => record.authorName ?? '-' },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      hideInSearch: true,
      render: (_, record) => (Number(record.status) === 1 ? <Tag color="success">已发布</Tag> : <Tag>草稿</Tag>),
    },
    { title: '浏览', dataIndex: 'viewCount', hideInSearch: true, width: 80 },
    { title: '点赞', dataIndex: 'likeCount', hideInSearch: true, width: 80 },
    { title: '关键字', dataIndex: 'keyword', hideInTable: true },
    { title: '创建时间', dataIndex: 'createTime', hideInSearch: true, width: 170 },
    {
      title: '操作',
      valueType: 'option',
      width: 150,
      fixed: 'right',
      render: (_, record) => [
        <a key="view" onClick={() => navigate(`/knowledge/${record.id}`)}>
          查看
        </a>,
        <AuthWrapper perm="pm:knowledge:edit" key="edit">
          <a
            onClick={() => {
              setEditingArticle(record);
              setArticleKey((k) => k + 1);
              setArticleOpen(true);
            }}
          >
            编辑
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:knowledge:remove" key="remove">
          <Popconfirm
            title="确定删除该文章吗？"
            onConfirm={async () => {
              await deleteArticle(record.id);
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
    <PageContainer title="知识库">
      <Row gutter={16}>
        <Col xs={24} md={6} xl={5}>
          <Card
            title="知识分类"
            size="small"
            extra={
              <AuthWrapper perm="pm:knowledge:add">
                <a
                  onClick={() => {
                    setEditingCat(null);
                    setCatKey((k) => k + 1);
                    setCatOpen(true);
                  }}
                >
                  <PlusOutlined /> 新增
                </a>
              </AuthWrapper>
            }
          >
            <List
              size="small"
              dataSource={[{ id: 0, name: '全部文章' } as KnowledgeCategory, ...categories]}
              locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无分类" /> }}
              renderItem={(item) => {
                const active = (item.id === 0 && !categoryId) || categoryId === item.id;
                return (
                  <List.Item
                    style={{
                      cursor: 'pointer',
                      padding: '6px 8px',
                      borderRadius: 6,
                      background: active ? '#eff6ff' : undefined,
                      color: active ? '#2563eb' : undefined,
                      fontWeight: active ? 600 : 400,
                    }}
                    onClick={() => {
                      setCategoryId(item.id === 0 ? undefined : item.id);
                      setTimeout(() => actionRef.current?.reload(), 0);
                    }}
                  >
                    <span style={{ flex: 1 }}>{item.name}</span>
                    {item.id !== 0 && (
                      <span style={{ display: 'flex', gap: 6, fontSize: 12 }} onClick={(e) => e.stopPropagation()}>
                        <AuthWrapper perm="pm:knowledge:edit">
                          <a
                            onClick={() => {
                              setEditingCat(item);
                              setCatKey((k) => k + 1);
                              setCatOpen(true);
                            }}
                          >
                            改
                          </a>
                        </AuthWrapper>
                        <AuthWrapper perm="pm:knowledge:remove">
                          <Popconfirm
                            title="确定删除该分类吗？"
                            onConfirm={async () => {
                              await deleteCategory(item.id);
                              message.success('删除成功');
                              loadCategories();
                            }}
                          >
                            <a style={{ color: '#dc2626' }}>删</a>
                          </Popconfirm>
                        </AuthWrapper>
                      </span>
                    )}
                  </List.Item>
                );
              }}
            />
          </Card>
        </Col>
        <Col xs={24} md={18} xl={19}>
          <ProTable<KnowledgeArticle>
            headerTitle="知识文章"
            rowKey="id"
            actionRef={actionRef}
            columns={columns}
            scroll={{ x: 1000 }}
            request={async (params) => {
              const result = await pageArticles({
                pageNum: params.current,
                pageSize: params.pageSize,
                categoryId: categoryId,
                keyword: params.keyword as string | undefined,
              });
              return { data: result.rows, total: result.total, success: true };
            }}
            toolBarRender={() => [
              <AuthWrapper perm="pm:knowledge:add" key="add">
                <Button
                  type="primary"
                  icon={<PlusOutlined />}
                  onClick={() => {
                    setEditingArticle(null);
                    setArticleKey((k) => k + 1);
                    setArticleOpen(true);
                  }}
                >
                  新增文章
                </Button>
              </AuthWrapper>,
            ]}
          />
        </Col>
      </Row>

      <ModalForm
        key={catKey}
        title={editingCat ? '编辑分类' : '新增分类'}
        open={catOpen}
        onOpenChange={setCatOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editingCat ? { ...editingCat } : { sortOrder: 0 }}
        onFinish={async (values) => {
          if (editingCat) {
            await updateCategory(editingCat.id, values);
          } else {
            await createCategory(values);
          }
          message.success('保存成功');
          loadCategories();
          return true;
        }}
      >
        <ProFormText name="name" label="分类名称" rules={[{ required: true, message: '请输入分类名称' }]} />
        <ProFormDigit name="sortOrder" label="排序" min={0} />
      </ModalForm>

      <ModalForm
        key={articleKey}
        title={editingArticle ? '编辑文章' : '新增文章'}
        open={articleOpen}
        onOpenChange={setArticleOpen}
        modalProps={{ destroyOnClose: true }}
        width={720}
        initialValues={
          editingArticle
            ? { ...editingArticle }
            : { categoryId: categoryId, status: 0 }
        }
        onFinish={async (values) => {
          const payload = {
            ...values,
            categoryId: Number(values.categoryId),
            status: Number(values.status ?? 0),
          };
          if (editingArticle) {
            await updateArticle(editingArticle.id, payload);
          } else {
            await createArticle(payload);
          }
          message.success('保存成功');
          reload();
          return true;
        }}
      >
        <ProFormText name="title" label="文章标题" rules={[{ required: true, message: '请输入标题' }]} />
        <ProFormSelect
          name="categoryId"
          label="所属分类"
          rules={[{ required: true, message: '请选择分类' }]}
          options={categories.map((c) => ({ label: c.name, value: c.id }))}
        />
        <ProFormSelect
          name="status"
          label="状态"
          options={[
            { label: '草稿', value: 0 },
            { label: '已发布', value: 1 },
          ]}
        />
        <ProFormTextArea
          name="content"
          label="文章内容"
          fieldProps={{ rows: 10 }}
          rules={[{ required: true, message: '请输入内容' }]}
        />
      </ModalForm>
    </PageContainer>
  );
}