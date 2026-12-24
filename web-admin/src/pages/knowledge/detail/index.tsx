import { LikeOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { Button, Card, Empty, Space, Tag, message } from 'antd';
import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { getArticle, likeArticle, type KnowledgeArticle } from '@/api/pm/knowledge';

export default function KnowledgeDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const articleId = Number(id);
  const [article, setArticle] = useState<KnowledgeArticle | null>(null);

  const load = useCallback(() => {
    if (!articleId) return;
    getArticle(articleId)
      .then((res) => setArticle(res))
      .catch(() => undefined);
  }, [articleId]);

  useEffect(() => {
    load();
  }, [load]);

  if (!article) {
    return (
      <PageContainer title="知识详情" onBack={() => navigate('/knowledge')}>
        <Card>
          <Empty description="加载中或文章不存在" />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title={article.title}
      onBack={() => navigate('/knowledge')}
      extra={
        <Space>
          <Button
            icon={<LikeOutlined />}
            onClick={async () => {
              await likeArticle(article.id);
              setArticle({ ...article, likeCount: Number(article.likeCount ?? 0) + 1 });
              message.success('点赞成功');
            }}
          >
            点赞（{article.likeCount ?? 0}）
          </Button>
          <Button type="primary" onClick={load}>
            刷新
          </Button>
        </Space>
      }
    >
      <Card>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 16, color: '#64748b', fontSize: 13, flexWrap: 'wrap' }}>
          {article.categoryName && <Tag color="blue">{article.categoryName}</Tag>}
          <span>作者：{article.authorName ?? '-'}</span>
          <span>发布时间：{article.createTime ?? '-'}</span>
          <span>浏览：{article.viewCount ?? 0}</span>
          <span>点赞：{article.likeCount ?? 0}</span>
        </div>
        <div style={{ whiteSpace: 'pre-wrap', lineHeight: 1.9, fontSize: 14, color: '#1e293b' }}>
          {article.content || '暂无内容'}
        </div>
      </Card>
    </PageContainer>
  );
}