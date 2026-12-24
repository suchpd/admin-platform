import { PageContainer } from '@ant-design/pro-components';
import { Card, Col, Empty, Progress, Row, Select, Spin, Statistic, Table, Tag } from 'antd';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import { allIterations, taskStatistics, type PmIteration, type StatRow } from '@/api/pm/task';
import { allTeams, type SysTeam } from '@/api/system/team';
import { TASK_PRIORITY_MAP, TASK_STATUS_MAP, renderTag } from '@/utils/pm';

const DIMENSIONS = [
  { value: 'status', label: '按状态' },
  { value: 'priority', label: '按优先级' },
  { value: 'assignee', label: '按负责人' },
  { value: 'module', label: '按模块' },
  { value: 'team', label: '按团队' },
  { value: 'iteration', label: '按迭代' },
];

export default function TaskStatistics() {
  const [dimension, setDimension] = useState('status');
  const [projectId, setProjectId] = useState<number | undefined>();
  const [iterationId, setIterationId] = useState<number | undefined>();
  const [teamId, setTeamId] = useState<number | undefined>();
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [iterations, setIterations] = useState<PmIteration[]>([]);
  const [teams, setTeams] = useState<SysTeam[]>([]);
  const [rows, setRows] = useState<StatRow[]>([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
    allTeams()
      .then((list) => setTeams(list ?? []))
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    if (!projectId) {
      setIterations([]);
      setIterationId(undefined);
      return;
    }
    allIterations({ projectId })
      .then((list) => setIterations(list ?? []))
      .catch(() => undefined);
  }, [projectId]);

  const load = useCallback(() => {
    setLoading(true);
    taskStatistics({ dimension, projectId, iterationId, teamId })
      .then((res) => setRows(res.rows ?? []))
      .catch(() => setRows([]))
      .finally(() => setLoading(false));
  }, [dimension, projectId, iterationId, teamId]);

  useEffect(() => {
    load();
  }, [load]);

  const summary = useMemo(() => {
    const taskCount = rows.reduce((s, r) => s + Number(r.taskCount ?? 0), 0);
    const completedCount = rows.reduce((s, r) => s + Number(r.completedCount ?? 0), 0);
    const totalHours = rows.reduce((s, r) => s + Number(r.totalHours ?? 0), 0);
    const completedHours = rows.reduce((s, r) => s + Number(r.completedHours ?? 0), 0);
    const weighted = taskCount > 0 ? rows.reduce((s, r) => s + Number(r.weightedProgress ?? 0) * Number(r.taskCount ?? 0), 0) / taskCount : 0;
    return { taskCount, completedCount, totalHours, completedHours, weighted };
  }, [rows]);

  return (
    <PageContainer title="任务统计">
      <Card style={{ marginBottom: 16 }}>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', alignItems: 'center' }}>
          <span style={{ color: '#64748b' }}>统计维度</span>
          <Select style={{ width: 140 }} value={dimension} onChange={setDimension} options={DIMENSIONS} />
          <span style={{ color: '#64748b' }}>项目</span>
          <Select allowClear placeholder="全部项目" style={{ width: 200 }} value={projectId} onChange={setProjectId} options={projects} />
          <span style={{ color: '#64748b' }}>迭代</span>
          <Select
            allowClear
            placeholder="全部迭代"
            style={{ width: 180 }}
            value={iterationId}
            onChange={setIterationId}
            disabled={!projectId}
            options={iterations.map((it) => ({ label: it.name, value: it.id }))}
          />
          <span style={{ color: '#64748b' }}>团队</span>
          <Select
            allowClear
            placeholder="全部团队"
            style={{ width: 160 }}
            value={teamId}
            onChange={setTeamId}
            options={teams.map((t) => ({ label: t.name, value: t.id }))}
          />
        </div>
      </Card>

      <Spin spinning={loading}>
        <Row gutter={16} style={{ marginBottom: 16 }}>
          <Col xs={12} md={6}>
            <Card>
              <Statistic title="任务总数" value={summary.taskCount} />
            </Card>
          </Col>
          <Col xs={12} md={6}>
            <Card>
              <Statistic title="已完成任务" value={summary.completedCount} valueStyle={{ color: '#16a34a' }} />
            </Card>
          </Col>
          <Col xs={12} md={6}>
            <Card>
              <Statistic
                title="完成率"
                value={summary.taskCount > 0 ? (summary.completedCount / summary.taskCount) * 100 : 0}
                precision={1}
                suffix="%"
              />
            </Card>
          </Col>
          <Col xs={12} md={6}>
            <Card>
              <Statistic title="加权平均进度" value={summary.weighted} precision={1} suffix="%" valueStyle={{ color: '#2563eb' }} />
            </Card>
          </Col>
        </Row>

        <Row gutter={16}>
          <Col xs={24} lg={15}>
            <Card title="统计明细">
              <Table<StatRow>
                rowKey="key"
                size="small"
                pagination={false}
                dataSource={rows}
                locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无统计数据" /> }}
                columns={[
                  {
                    title: '分组',
                    dataIndex: 'name',
                    render: (name: string, record: StatRow) => {
                      if (dimension === 'status') return renderTag(TASK_STATUS_MAP, record.key) ?? name;
                      if (dimension === 'priority') return renderTag(TASK_PRIORITY_MAP, record.key) ?? name;
                      return <span>{name ?? record.key}</span>;
                    },
                  },
                  { title: '任务数', dataIndex: 'taskCount', width: 80 },
                  { title: '已完成', dataIndex: 'completedCount', width: 80 },
                  {
                    title: '完成率',
                    dataIndex: 'countProgress',
                    width: 140,
                    render: (v: number) => <Progress percent={Math.round(Number(v ?? 0))} size="small" />,
                  },
                  {
                    title: '加权进度',
                    dataIndex: 'weightedProgress',
                    width: 140,
                    render: (v: number) => <Progress percent={Math.round(Number(v ?? 0))} size="small" strokeColor="#2563eb" />,
                  },
                  { title: '总工时', dataIndex: 'totalHours', width: 90, render: (v: number) => `${Number(v ?? 0).toFixed(1)}h` },
                  { title: '完成工时', dataIndex: 'completedHours', width: 90, render: (v: number) => `${Number(v ?? 0).toFixed(1)}h` },
                ]}
              />
            </Card>
          </Col>
          <Col xs={24} lg={9}>
            <Card title="进度对比" extra={<Tag color="blue">加权进度</Tag>}>
              {rows.length === 0 ? (
                <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无数据" />
              ) : (
                rows.map((row) => (
                  <div key={row.key} style={{ marginBottom: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
                      <span>{row.name ?? row.key}</span>
                      <span style={{ color: '#64748b' }}>
                        {Math.round(Number(row.weightedProgress ?? 0))}%（{row.completedCount}/{row.taskCount}）
                      </span>
                    </div>
                    <Progress percent={Math.round(Number(row.weightedProgress ?? 0))} showInfo={false} strokeColor="#2563eb" />
                  </div>
                ))
              )}
            </Card>
          </Col>
        </Row>
      </Spin>
    </PageContainer>
  );
}