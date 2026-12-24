import { PageContainer } from '@ant-design/pro-components';
import { Alert, Button, Card, Empty, Form, Input, Spin, message } from 'antd';
import { useCallback, useEffect, useState } from 'react';
import { getMeetingConfig, saveMeetingConfig, type MeetingConfigItem } from '@/api/pm/meeting';
import AuthWrapper from '@/components/AuthWrapper';
import { usePermission } from '@/hooks/usePermission';

export default function MeetingConfigPage() {
  const { hasPermission } = usePermission();
  const canEdit = hasPermission('pm:meeting:config:edit');
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [items, setItems] = useState<MeetingConfigItem[]>([]);

  const load = useCallback(() => {
    setLoading(true);
    getMeetingConfig()
      .then((res) => setItems(res ?? []))
      .catch(() => undefined)
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const updateItem = (key: string, value: string) => {
    setItems((prev) => prev.map((item) => (item.configKey === key ? { ...item, configValue: value } : item)));
  };

  return (
    <PageContainer title="预约配置">
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="以下参数控制会议室预约的时间粒度、时长限制与并发预约数，保存后立即生效并每分钟同步预约状态。"
      />
      <Card
        title="预约规则参数"
        extra={
          <AuthWrapper perm="pm:meeting:config:edit">
            <Button
              type="primary"
              loading={saving}
              onClick={async () => {
                setSaving(true);
                try {
                  await saveMeetingConfig(items);
                  message.success('配置已保存');
                  load();
                } finally {
                  setSaving(false);
                }
              }}
            >
              保存配置
            </Button>
          </AuthWrapper>
        }
      >
        <Spin spinning={loading}>
          {items.length === 0 ? (
            <Empty description="暂无配置项" />
          ) : (
            <Form layout="vertical" style={{ maxWidth: 720 }}>
              {items.map((item) => (
                <Form.Item
                  key={item.configKey}
                  label={
                    <span>
                      {item.configName || item.configKey}
                      <span style={{ color: '#94a3b8', fontWeight: 400, marginLeft: 8, fontSize: 12 }}>
                        {item.configKey}
                      </span>
                    </span>
                  }
                  extra={item.description}
                >
                  <Input
                    value={item.configValue}
                    disabled={!canEdit}
                    onChange={(e) => updateItem(item.configKey, e.target.value)}
                  />
                </Form.Item>
              ))}
            </Form>
          )}
        </Spin>
      </Card>
    </PageContainer>
  );
}