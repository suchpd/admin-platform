import { PageContainer } from '@ant-design/pro-components';
import { Alert, Button, Card, Empty, Form, Input, Spin, Tabs, message } from 'antd';
import { useCallback, useEffect, useState } from 'react';
import { getWeightConfigs, saveWeightConfigs, type WeightConfigItem } from '@/api/pm/task';
import AuthWrapper from '@/components/AuthWrapper';
import { usePermission } from '@/hooks/usePermission';

const GROUP_LABELS: Record<string, string> = {
  PRIORITY_COEFF: '优先级系数',
  PRIORITY_DEFAULT: '优先级默认值',
  PROGRESS_CALC: '进度计算参数',
  PROGRESS_WEIGHT: '进度权重',
};

const FIELD_LABELS: Record<string, string> = {
  URGENT: '紧急任务系数',
  HIGH: '高优先级系数',
  MEDIUM: '中优先级系数',
  LOW: '低优先级系数',
  BASE_HOURS: '基准工时（小时）',
  ESTIMATED_HOURS_PERCENT: '预估工时占比（%）',
  TASK_COUNT_PERCENT: '任务数量占比（%）',
  WEIGHT_PERCENT: '任务权重占比（%）',
};

export default function WeightConfigPage() {
  const { hasPermission } = usePermission();
  const canEdit = hasPermission('pm:weight:edit');
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [groups, setGroups] = useState<Record<string, WeightConfigItem[]>>({});

  const load = useCallback(() => {
    setLoading(true);
    getWeightConfigs()
      .then((res) => setGroups(res ?? {}))
      .catch(() => undefined)
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const updateItem = (type: string, key: string, value: string) => {
    setGroups((prev) => ({
      ...prev,
      [type]: (prev[type] ?? []).map((item) => (item.configKey === key ? { ...item, configValue: value } : item)),
    }));
  };

  const allItems = Object.values(groups).flat();
  const typeKeys = Object.keys(groups);

  return (
    <PageContainer title="权重配置">
      <Alert
        type="info"
        showIcon
        style={{ marginBottom: 16 }}
        message="加权进度 = Σ(有效工时 × 优先级系数 × 任务进度) / Σ(有效工时 × 优先级系数)；有效工时为空或 ≤ 0 时使用基准工时。权重由预估工时占比、任务数量占比、任务权重占比共同决定，修改保存后立即热生效。"
      />
      <Card
        title="配置项"
        extra={
          <AuthWrapper perm="pm:weight:edit">
            <Button
              type="primary"
              loading={saving}
              onClick={async () => {
                setSaving(true);
                try {
                  await saveWeightConfigs(allItems);
                  message.success('配置已保存并生效');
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
          {typeKeys.length === 0 ? (
            <Empty description="暂无权重配置" />
          ) : (
            <Tabs
              items={typeKeys.map((type) => ({
                key: type,
                label: GROUP_LABELS[type] ?? type,
                children: (
                  <Form layout="vertical" style={{ maxWidth: 640 }}>
                    {(groups[type] ?? []).map((item) => (
                      <Form.Item
                        key={`${item.configKey}-${item.configLevel ?? ''}-${item.targetId ?? 0}`}
                        label={
                          <span>
                            {FIELD_LABELS[item.configKey] ?? item.configKey}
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
                          onChange={(e) => updateItem(type, item.configKey, e.target.value)}
                        />
                      </Form.Item>
                    ))}
                  </Form>
                ),
              }))}
            />
          )}
        </Spin>
      </Card>
    </PageContainer>
  );
}