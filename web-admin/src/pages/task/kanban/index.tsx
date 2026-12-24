import { PlusOutlined, ReloadOutlined } from '@ant-design/icons';
import { PageContainer } from '@ant-design/pro-components';
import { Avatar, Button, Card, Dropdown, Empty, Input, Progress, Select, Spin, Tag, Tooltip, message } from 'antd';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { allProjects, type PmProject } from '@/api/pm/project';
import {
  changeTaskStatus,
  pageTasks,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_OPTIONS,
  type PmTask,
} from '@/api/pm/task';
import { userOptions } from '@/api/system/user';
import AuthWrapper from '@/components/AuthWrapper';
import TaskDetailDrawer from '@/components/pm/TaskDetailDrawer';
import TaskFormModal from '@/components/pm/TaskFormModal';
import { usePermission } from '@/hooks/usePermission';
import { TASK_PRIORITY_MAP, TASK_STATUS_MAP, renderTag, shortDate } from '@/utils/pm';

const COLUMN_COLORS: Record<string, string> = {
  TODO: '#64748b',
  IN_PROGRESS: '#2563eb',
  TESTING: '#d97706',
  DONE: '#16a34a',
};

export default function TaskKanban() {
  const { hasPermission } = usePermission();
  const [projects, setProjects] = useState<PmProject[]>([]);
  const [users, setUsers] = useState<Array<{ label: string; value: number }>>([]);
  const [projectId, setProjectId] = useState<number | undefined>();
  const [keyword, setKeyword] = useState('');
  const [priority, setPriority] = useState<string | undefined>();
  const [assigneeId, setAssigneeId] = useState<number | undefined>();
  const [loading, setLoading] = useState(false);
  const [tasks, setTasks] = useState<PmTask[]>([]);
  const [detailId, setDetailId] = useState<number | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<PmTask | null>(null);
  const [createStatus, setCreateStatus] = useState<string | undefined>();

  const canStatus = hasPermission('pm:task:status');

  useEffect(() => {
    allProjects()
      .then((list) => {
        setProjects(list ?? []);
        if (list?.length) setProjectId((prev) => prev ?? list[0].id);
      })
      .catch(() => undefined);
    userOptions()
      .then((list) => setUsers((list ?? []).map((u) => ({ label: `${u.nickname}`, value: u.userId }))))
      .catch(() => undefined);
  }, []);

  const load = useCallback(() => {
    if (!projectId) {
      setTasks([]);
      return;
    }
    setLoading(true);
    pageTasks({
      projectId,
      keyword: keyword || undefined,
      priority,
      assigneeId,
      pageNum: 1,
      pageSize: 300,
    })
      .then((res) => setTasks(res.rows ?? []))
      .catch(() => undefined)
      .finally(() => setLoading(false));
  }, [projectId, keyword, priority, assigneeId]);

  useEffect(() => {
    load();
  }, [load]);

  const grouped = useMemo(() => {
    const map: Record<string, PmTask[]> = { TODO: [], IN_PROGRESS: [], TESTING: [], DONE: [] };
    tasks.forEach((task) => {
      const key = map[task.status] ? task.status : 'TODO';
      map[key].push(task);
    });
    return map;
  }, [tasks]);

  const moveTo = async (task: PmTask, status: string) => {
    await changeTaskStatus(task.id, status);
    message.success(`「${task.title}」已流转为 ${TASK_STATUS_MAP.find((o) => o.value === status)?.label ?? status}`);
    load();
  };

  return (
    <PageContainer title="任务看板" extra={<Button icon={<ReloadOutlined />} onClick={load}>刷新</Button>}>
      <div
        style={{
          display: 'flex',
          gap: 10,
          flexWrap: 'wrap',
          alignItems: 'center',
          marginBottom: 14,
          padding: '12px 14px',
          background: '#fff',
          borderRadius: 10,
        }}
      >
        <Select
          style={{ width: 220 }}
          placeholder="选择项目"
          value={projectId}
          onChange={setProjectId}
          options={projects.map((p) => ({ label: p.name, value: p.id }))}
        />
        <Input.Search
          style={{ width: 220 }}
          placeholder="搜索任务标题"
          allowClear
          onSearch={setKeyword}
          onChange={(e) => {
            if (!e.target.value) setKeyword('');
          }}
        />
        <Select
          style={{ width: 120 }}
          placeholder="优先级"
          allowClear
          value={priority}
          onChange={setPriority}
          options={TASK_PRIORITY_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
        />
        <Select
          style={{ width: 140 }}
          placeholder="负责人"
          allowClear
          showSearch
          optionFilterProp="label"
          value={assigneeId}
          onChange={setAssigneeId}
          options={users}
        />
        <div style={{ flex: 1 }} />
        <AuthWrapper perm="pm:task:add">
          <Button
            type="primary"
            icon={<PlusOutlined />}
            disabled={!projectId}
            onClick={() => {
              setEditing(null);
              setCreateStatus(undefined);
              setFormOpen(true);
            }}
          >
            新增任务
          </Button>
        </AuthWrapper>
      </div>

      {!projectId ? (
        <Card>
          <Empty description="请先选择项目" />
        </Card>
      ) : (
        <Spin spinning={loading}>
          <div style={{ display: 'flex', gap: 12, overflowX: 'auto', paddingBottom: 8 }}>
            {TASK_STATUS_OPTIONS.map((col) => {
              const list = grouped[col.value] ?? [];
              return (
                <div
                  key={col.value}
                  style={{
                    flex: '1 0 270px',
                    minWidth: 270,
                    background: '#f1f5f9',
                    borderRadius: 10,
                    padding: 10,
                    display: 'flex',
                    flexDirection: 'column',
                    maxHeight: 'calc(100vh - 250px)',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '2px 4px 10px' }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <span
                        style={{
                          width: 9,
                          height: 9,
                          borderRadius: '50%',
                          background: COLUMN_COLORS[col.value],
                          display: 'inline-block',
                        }}
                      />
                      <span style={{ fontWeight: 600 }}>{col.label}</span>
                      <Tag style={{ marginInlineEnd: 0 }}>{list.length}</Tag>
                    </div>
                    <AuthWrapper perm="pm:task:add">
                      <a
                        onClick={() => {
                          setEditing(null);
                          setCreateStatus(col.value);
                          setFormOpen(true);
                        }}
                      >
                        + 新建
                      </a>
                    </AuthWrapper>
                  </div>

                  <div style={{ overflowY: 'auto', flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
                    {list.length === 0 ? (
                      <div style={{ textAlign: 'center', color: '#94a3b8', fontSize: 12, padding: '20px 0' }}>
                        暂无任务
                      </div>
                    ) : (
                      list.map((task) => (
                        <div
                          key={task.id}
                          style={{
                            background: '#fff',
                            borderRadius: 8,
                            padding: '10px 12px',
                            boxShadow: '0 1px 2px rgba(15,23,42,0.06)',
                            cursor: 'pointer',
                          }}
                          onClick={() => setDetailId(task.id)}
                        >
                          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 6, marginBottom: 6 }}>
                            <span style={{ fontSize: 13, fontWeight: 500, color: '#0f172a' }}>{task.title}</span>
                            {renderTag(TASK_PRIORITY_MAP, task.priority)}
                          </div>
                          {task.moduleName ? (
                            <div style={{ fontSize: 12, color: '#64748b', marginBottom: 6 }}>{task.moduleName}</div>
                          ) : null}
                          <Progress percent={Math.round(Number(task.progress ?? 0))} size="small" style={{ margin: '2px 0 6px' }} />
                          <div
                            style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12 }}
                            onClick={(e) => e.stopPropagation()}
                          >
                            <span style={{ color: '#64748b', display: 'flex', alignItems: 'center', gap: 4 }}>
                              <Avatar size={18} style={{ background: '#2563eb', fontSize: 11 }}>
                                {(task.assigneeName ?? '?').slice(0, 1)}
                              </Avatar>
                              {task.assigneeName ?? '未分配'}
                            </span>
                            <Tooltip title="截止日期">
                              <span
                                style={{
                                  color:
                                    task.dueDate && task.status !== 'DONE' && new Date(task.dueDate).getTime() < Date.now()
                                      ? '#dc2626'
                                      : '#64748b',
                                }}
                              >
                                {shortDate(task.dueDate)}
                              </span>
                            </Tooltip>
                          </div>
                          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 8, marginTop: 6, fontSize: 12 }}>
                            {canStatus && (
                              <Dropdown
                                menu={{
                                  items: TASK_STATUS_OPTIONS.filter((o) => o.value !== task.status).map((o) => ({
                                    key: o.value,
                                    label: `流转为：${o.label}`,
                                  })),
                                  onClick: ({ key }) => moveTo(task, key),
                                }}
                              >
                                <a>流转</a>
                              </Dropdown>
                            )}
                            <AuthWrapper perm="pm:task:edit">
                              <a
                                onClick={() => {
                                  setEditing(task);
                                  setCreateStatus(undefined);
                                  setFormOpen(true);
                                }}
                              >
                                编辑
                              </a>
                            </AuthWrapper>
                          </div>
                        </div>
                      ))
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        </Spin>
      )}

      <TaskFormModal
        open={formOpen}
        task={editing}
        defaultProjectId={projectId}
        onOpenChange={setFormOpen}
        onSaved={load}
      />
      <TaskDetailDrawer
        taskId={detailId}
        open={detailId != null}
        onClose={() => setDetailId(null)}
        onChanged={load}
      />
    </PageContainer>
  );
}