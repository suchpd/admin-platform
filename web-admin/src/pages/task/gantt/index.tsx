import { ReloadOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { Button, Card, Empty, Select, Spin, Tag, Tooltip } from 'antd';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import { ganttData, TASK_PRIORITY_OPTIONS, type GanttRow } from '@/api/pm/task';
import TaskDetailDrawer from '@/components/pm/TaskDetailDrawer';
import { TASK_PRIORITY_MAP, renderTag, shortDate } from '@/utils/pm';

interface FlatRow {
  row: GanttRow;
  depth: number;
}

const DAY = 24 * 3600 * 1000;

function flatten(rows: GanttRow[], depth = 0, out: FlatRow[] = []): FlatRow[] {
  rows.forEach((row) => {
    out.push({ row, depth });
    if (row.children?.length) {
      flatten(row.children, depth + 1, out);
    }
  });
  return out;
}

export default function TaskGantt() {
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [projectId, setProjectId] = useState<number | undefined>();
  const [rows, setRows] = useState<GanttRow[]>([]);
  const [loading, setLoading] = useState(false);
  const [detailId, setDetailId] = useState<number | null>(null);

  const load = useCallback(() => {
    if (!projectId) {
      setRows([]);
      return;
    }
    setLoading(true);
    ganttData(projectId)
      .then((res) => setRows(res ?? []))
      .catch(() => setRows([]))
      .finally(() => setLoading(false));
  }, [projectId]);

  useEffect(() => {
    allProjects()
      .then((list) => {
        const opts = (list ?? []).map((p) => ({ label: p.name, value: p.id }));
        setProjects(opts);
        if (opts.length) setProjectId((prev) => prev ?? opts[0].value);
      })
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const flat = useMemo(() => flatten(rows), [rows]);

  const { minTime, maxTime, scheduled, unscheduled } = useMemo(() => {
    const valid = flat.filter(({ row }) => row.startDate && row.dueDate);
    const invalid = flat.filter(({ row }) => !row.startDate || !row.dueDate);
    if (valid.length === 0) {
      const now = Date.now();
      return { minTime: now, maxTime: now + 30 * DAY, scheduled: valid, unscheduled: invalid };
    }
    const min = Math.min(...valid.map(({ row }) => new Date(row.startDate as string).getTime()));
    const max = Math.max(...valid.map(({ row }) => new Date(row.dueDate as string).getTime()));
    return {
      minTime: min - DAY,
      maxTime: Math.max(max + DAY, min + DAY),
      scheduled: valid,
      unscheduled: invalid,
    };
  }, [flat]);

  const totalSpan = Math.max(maxTime - minTime, DAY);
  const ticks = useMemo(() => {
    const count = 6;
    return Array.from({ length: count + 1 }, (_, i) => new Date(minTime + (totalSpan * i) / count));
  }, [minTime, totalSpan]);

  const todayPct = ((Date.now() - minTime) / totalSpan) * 100;

  return (
    <PageContainer
      title="任务甘特图"
      extra={
        <Button icon={<ReloadOutlined />} onClick={load}>
          刷新
        </Button>
      }
    >
      <Card style={{ marginBottom: 14 }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
          <span style={{ color: '#64748b' }}>选择项目</span>
          <Select style={{ width: 260 }} placeholder="请选择项目" value={projectId} onChange={setProjectId} options={projects} />
          <Tag color="blue">蓝色条：任务计划周期</Tag>
          <Tag color="green">深色填充：当前进度</Tag>
          <Tag color="red">红线：今天</Tag>
        </div>
      </Card>

      <Spin spinning={loading}>
        {!projectId ? (
          <Card>
            <Empty description="请选择项目查看甘特图" />
          </Card>
        ) : scheduled.length === 0 ? (
          <Card>
            <Empty description="该项目暂无设置了开始/截止日期的任务" />
          </Card>
        ) : (
          <Card styles={{ body: { padding: 0 } }}>
            <div style={{ display: 'flex', borderBottom: '1px solid #e2e8f0', background: '#f8fafc', fontSize: 12, color: '#64748b' }}>
              <div style={{ width: 280, padding: '8px 14px', fontWeight: 600 }}>任务 / 负责人</div>
              <div style={{ flex: 1, position: 'relative', height: 32 }}>
                {ticks.map((tick, idx) => (
                  <span
                    key={idx}
                    style={{
                      position: 'absolute',
                      left: `${(idx / 6) * 100}%`,
                      transform: idx === 6 ? 'translateX(-100%)' : idx === 0 ? 'none' : 'translateX(-50%)',
                      lineHeight: '32px',
                      whiteSpace: 'nowrap',
                    }}
                  >
                    {tick.toISOString().slice(5, 10)}
                  </span>
                ))}
              </div>
            </div>

            <div style={{ position: 'relative', maxHeight: 'calc(100vh - 330px)', overflowY: 'auto' }}>
              {todayPct >= 0 && todayPct <= 100 && (
                <div
                  style={{
                    position: 'absolute',
                    top: 0,
                    bottom: 0,
                    left: `calc(280px + (100% - 280px) * ${todayPct / 100})`,
                    width: 1.5,
                    background: '#ef4444',
                    opacity: 0.6,
                    zIndex: 1,
                    pointerEvents: 'none',
                  }}
                />
              )}
              {scheduled.map(({ row, depth }) => {
                const start = new Date(row.startDate as string).getTime();
                const end = new Date(row.dueDate as string).getTime();
                const leftPct = ((start - minTime) / totalSpan) * 100;
                const widthPct = Math.max(((end - start) / totalSpan) * 100, 1.2);
                const progress = Math.min(100, Math.max(0, Number(row.progress ?? 0)));
                return (
                  <div
                    key={row.id}
                    style={{ display: 'flex', height: 40, alignItems: 'center', borderBottom: '1px solid #f1f5f9' }}
                  >
                    <div
                      style={{
                        width: 280,
                        padding: '0 14px',
                        paddingLeft: 14 + depth * 14,
                        whiteSpace: 'nowrap',
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                        fontSize: 13,
                        display: 'flex',
                        alignItems: 'center',
                        gap: 6,
                      }}
                    >
                      <a title={row.title} onClick={() => setDetailId(row.id)}>
                        {row.title}
                      </a>
                      {renderTag(TASK_PRIORITY_MAP, row.priority)}
                    </div>
                    <div style={{ flex: 1, position: 'relative', height: '100%' }}>
                      <Tooltip
                        title={
                          <div>
                            <div>{row.title}</div>
                            <div>
                              {shortDate(row.startDate)} ~ {shortDate(row.dueDate)}，进度 {Math.round(progress)}%
                            </div>
                            <div>负责人：{row.assigneeName ?? '未分配'}</div>
                          </div>
                        }
                      >
                        <div
                          onClick={() => setDetailId(row.id)}
                          style={{
                            position: 'absolute',
                            left: `${leftPct}%`,
                            width: `${widthPct}%`,
                            top: 11,
                            height: 18,
                            borderRadius: 5,
                            background: '#bfdbfe',
                            overflow: 'hidden',
                            cursor: 'pointer',
                            minWidth: 8,
                          }}
                        >
                          <div
                            style={{
                              width: `${progress}%`,
                              height: '100%',
                              background: 'linear-gradient(90deg, #2563eb, #3b82f6)',
                            }}
                          />
                        </div>
                      </Tooltip>
                    </div>
                  </div>
                );
              })}
            </div>
          </Card>
        )}

        {unscheduled.length > 0 && (
          <Card title={`未排期任务（${unscheduled.length}）`} style={{ marginTop: 14 }}>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {unscheduled.map(({ row }) => (
                <Tag key={row.id} style={{ cursor: 'pointer' }} onClick={() => setDetailId(row.id)}>
                  {row.title}（{row.status}）· {row.assigneeName ?? '未分配'}
                </Tag>
              ))}
            </div>
          </Card>
        )}
      </Spin>

      <TaskDetailDrawer taskId={detailId} open={detailId != null} onClose={() => setDetailId(null)} onChanged={load} />
    </PageContainer>
  );
}