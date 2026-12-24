import { Button, Descriptions, Divider, Drawer, Empty, Input, InputNumber, List, Progress, Select, Space, Tabs, Tag, message } from 'antd';
import { useCallback, useEffect, useState } from 'react';
import {
  addComment,
  assignTask,
  changeTaskProgress,
  changeTaskStatus,
  deleteComment,
  getTask,
  listComments,
  listProgressLogs,
  listTaskLogs,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_OPTIONS,
  type PmTask,
  type ProgressLog,
  type TaskComment,
  type TaskLog,
} from '@/api/pm/task';
import { userOptions } from '@/api/system/user';
import { usePermission } from '@/hooks/usePermission';
import { TASK_PRIORITY_MAP, TASK_STATUS_MAP, renderTag, shortDate } from '@/utils/pm';

interface Props {
  taskId: number | null;
  open: boolean;
  onClose: () => void;
  onChanged?: () => void;
}

/** 任务详情抽屉：状态流转、进度更新、负责人调整、评论、操作日志 */
export default function TaskDetailDrawer({ taskId, open, onClose, onChanged }: Props) {
  const { hasPermission } = usePermission();
  const [task, setTask] = useState<PmTask | null>(null);
  const [comments, setComments] = useState<TaskComment[]>([]);
  const [logs, setLogs] = useState<TaskLog[]>([]);
  const [progressLogs, setProgressLogs] = useState<ProgressLog[]>([]);
  const [commentText, setCommentText] = useState('');
  const [progressValue, setProgressValue] = useState<number>(0);
  const [progressRemark, setProgressRemark] = useState('');
  const [users, setUsers] = useState<Array<{ label: string; value: number }>>([]);

  const canStatus = hasPermission('pm:task:status');
  const canProgress = hasPermission('pm:task:edit') || hasPermission('pm:task:batchProgress');
  const canAssign = hasPermission('pm:task:edit') || hasPermission('pm:task:batchAssign');
  const canComment = hasPermission('pm:task:comment');

  const loadDetail = useCallback(() => {
    if (!taskId) return;
    Promise.all([
      getTask(taskId),
      listComments(taskId),
      listTaskLogs(taskId),
      listProgressLogs(taskId),
    ])
      .then(([t, c, l, p]) => {
        setTask(t);
        setProgressValue(Number(t.progress ?? 0));
        setComments(c ?? []);
        setLogs(l ?? []);
        setProgressLogs(p ?? []);
      })
      .catch(() => undefined);
  }, [taskId]);

  useEffect(() => {
    if (open && taskId) {
      setCommentText('');
      setProgressRemark('');
      loadDetail();
      userOptions()
        .then((list) => setUsers((list ?? []).map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId }))))
        .catch(() => undefined);
    } else if (!open) {
      setTask(null);
    }
  }, [open, taskId, loadDetail]);

  const changed = () => {
    loadDetail();
    onChanged?.();
  };

  return (
    <Drawer
      title={task ? task.title : '任务详情'}
      open={open}
      onClose={onClose}
      width={680}
      destroyOnClose
    >
      {!task ? (
        <Empty description="暂无数据" />
      ) : (
        <>
          <Space wrap style={{ marginBottom: 12 }}>
            {renderTag(TASK_STATUS_MAP, task.status)}
            {renderTag(TASK_PRIORITY_MAP, task.priority)}
            {canStatus && (
              <Select
                size="small"
                style={{ width: 130 }}
                placeholder="流转状态"
                value={undefined}
                options={TASK_STATUS_OPTIONS.map((o) => ({ label: `流转为：${o.label}`, value: o.value }))}
                onChange={async (value) => {
                  if (!value) return;
                  await changeTaskStatus(task.id, value);
                  message.success('状态已更新');
                  changed();
                }}
              />
            )}
            {canAssign && (
              <Select
                size="small"
                style={{ width: 170 }}
                placeholder="重新分配负责人"
                showSearch
                optionFilterProp="label"
                value={undefined}
                options={users}
                onChange={async (value) => {
                  if (!value) return;
                  await assignTask(task.id, value);
                  message.success('负责人已更新');
                  changed();
                }}
              />
            )}
          </Space>

          {canProgress && (
            <div
              style={{
                padding: '10px 12px',
                background: '#f8fafc',
                borderRadius: 8,
                marginBottom: 14,
                display: 'flex',
                gap: 8,
                alignItems: 'center',
                flexWrap: 'wrap',
              }}
            >
              <span style={{ fontSize: 13 }}>更新进度</span>
              <InputNumber min={0} max={100} value={progressValue} onChange={(v) => setProgressValue(Number(v ?? 0))} />
              <Input
                style={{ width: 220 }}
                placeholder="备注（选填）"
                value={progressRemark}
                onChange={(e) => setProgressRemark(e.target.value)}
              />
              <Button
                type="primary"
                size="small"
                onClick={async () => {
                  await changeTaskProgress(task.id, progressValue, progressRemark || undefined);
                  message.success('进度已更新');
                  setProgressRemark('');
                  changed();
                }}
              >
                保存进度
              </Button>
            </div>
          )}

          <Descriptions bordered size="small" column={2}>
            <Descriptions.Item label="当前进度" span={2}>
              <Progress percent={Math.round(Number(task.progress ?? 0))} size="small" />
            </Descriptions.Item>
            <Descriptions.Item label="负责人">{task.assigneeName ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="所属迭代">{task.iterationName ?? task.iterationId ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="里程碑">{task.milestoneId ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="所属模块">{task.moduleName ?? task.moduleId ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="开始日期">{shortDate(task.startDate)}</Descriptions.Item>
            <Descriptions.Item label="截止日期">{shortDate(task.dueDate)}</Descriptions.Item>
            <Descriptions.Item label="预估工时">{task.estimatedHours ?? '-'} h</Descriptions.Item>
            <Descriptions.Item label="实际工时">{task.actualHours ?? '-'} h</Descriptions.Item>
            <Descriptions.Item label="创建时间">{task.createTime ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="完成时间">{task.completedAt ?? '-'}</Descriptions.Item>
            <Descriptions.Item label="任务描述" span={2}>
              {task.description || '暂无描述'}
            </Descriptions.Item>
          </Descriptions>

          <Divider />
          <Tabs
            size="small"
            items={[
              {
                key: 'comments',
                label: `评论（${comments.length}）`,
                children: (
                  <>
                    {canComment && (
                      <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
                        <Input.TextArea
                          rows={2}
                          placeholder="输入评论内容"
                          value={commentText}
                          onChange={(e) => setCommentText(e.target.value)}
                        />
                        <Button
                          type="primary"
                          disabled={!commentText.trim()}
                          onClick={async () => {
                            await addComment(task.id, commentText.trim());
                            setCommentText('');
                            loadDetail();
                          }}
                        >
                          发表
                        </Button>
                      </div>
                    )}
                    <List
                      size="small"
                      dataSource={comments}
                      locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无评论" /> }}
                      renderItem={(item) => (
                        <List.Item
                          actions={
                            canComment
                              ? [
                                  <a
                                    key="del"
                                    style={{ color: '#dc2626' }}
                                    onClick={async () => {
                                      await deleteComment(item.id);
                                      message.success('已删除');
                                      loadDetail();
                                    }}
                                  >
                                    删除
                                  </a>,
                                ]
                              : undefined
                          }
                        >
                          <List.Item.Meta
                            title={
                              <span style={{ fontSize: 13 }}>
                                {item.userName ?? '用户'} <span style={{ color: '#94a3b8', fontWeight: 400 }}>{item.createTime}</span>
                              </span>
                            }
                            description={<span style={{ color: '#334155' }}>{item.content}</span>}
                          />
                        </List.Item>
                      )}
                    />
                  </>
                ),
              },
              {
                key: 'logs',
                label: `操作日志（${logs.length}）`,
                children: (
                  <List
                    size="small"
                    dataSource={logs}
                    locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无日志" /> }}
                    renderItem={(item) => (
                      <List.Item>
                        <div style={{ width: '100%' }}>
                          <Tag>{item.action}</Tag>
                          <span>{item.detail}</span>
                          <div style={{ fontSize: 12, color: '#94a3b8' }}>
                            {item.userName ?? ''} {item.createTime ?? ''}
                          </div>
                        </div>
                      </List.Item>
                    )}
                  />
                ),
              },
              {
                key: 'progress',
                label: `进度记录（${progressLogs.length}）`,
                children: (
                  <List
                    size="small"
                    dataSource={progressLogs}
                    locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无进度记录" /> }}
                    renderItem={(item) => (
                      <List.Item>
                        <div style={{ width: '100%' }}>
                          <b>{item.oldProgress ?? 0}% → {item.newProgress ?? 0}%</b>
                          {item.remark ? <span style={{ marginLeft: 8 }}>{item.remark}</span> : null}
                          <div style={{ fontSize: 12, color: '#94a3b8' }}>
                            {item.userName ?? ''} {item.createTime ?? ''}
                          </div>
                        </div>
                      </List.Item>
                    )}
                  />
                ),
              },
            ]}
          />
        </>
      )}
    </Drawer>
  );
}