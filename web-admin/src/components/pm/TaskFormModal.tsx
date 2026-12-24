import {
  ModalForm,
  ProFormDatePicker,
  ProFormDigit,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
} from '@ant-design/pro-components';
import { message } from 'antd';
import { useEffect, useState } from 'react';
import { allProjects } from '@/api/pm/project';
import {
  allIterations,
  createTask,
  TASK_PRIORITY_OPTIONS,
  TASK_STATUS_OPTIONS,
  updateTask,
  type PmTask,
} from '@/api/pm/task';
import { listMilestones, moduleLeaves, type Milestone, type ProjectModule } from '@/api/pm/project';
import { allTeams } from '@/api/system/team';
import { userOptions } from '@/api/system/user';

interface Props {
  open: boolean;
  /** 有值表示编辑 */
  task?: PmTask | null;
  defaultProjectId?: number;
  defaultIterationId?: number;
  onOpenChange: (open: boolean) => void;
  onSaved: () => void;
}

/**
 * 任务新增/编辑弹窗（列表、看板、我的任务、甘特图共用）。
 * 项目、迭代、里程碑、末级模块、负责人、团队均从后端实时拉取。
 */
export default function TaskFormModal({ open, task, defaultProjectId, defaultIterationId, onOpenChange, onSaved }: Props) {
  const [projects, setProjects] = useState<Array<{ label: string; value: number }>>([]);
  const [iterations, setIterations] = useState<Array<{ label: string; value: number }>>([]);
  const [milestones, setMilestones] = useState<Array<{ label: string; value: number }>>([]);
  const [modules, setModules] = useState<Array<{ label: string; value: number }>>([]);
  const [users, setUsers] = useState<Array<{ label: string; value: number }>>([]);
  const [teams, setTeams] = useState<Array<{ label: string; value: number }>>([]);
  const [formKey, setFormKey] = useState(0);

  const loadProjectOptions = async (projectId?: number) => {
    if (!projectId) {
      setIterations([]);
      setMilestones([]);
      setModules([]);
      return;
    }
    const [iters, ms, leaves] = await Promise.all([
      allIterations({ projectId }),
      listMilestones(projectId),
      moduleLeaves(projectId),
    ]);
    setIterations(
      (iters ?? [])
        .filter((it) => it.status !== 'ended')
        .map((it) => ({ label: `${it.name}（${it.status}）`, value: it.id })),
    );
    setMilestones((ms ?? []).map((m: Milestone) => ({ label: m.name, value: m.id })));
    setModules((leaves ?? []).map((m: ProjectModule) => ({ label: m.name, value: m.id })));
  };

  useEffect(() => {
    if (!open) return;
    setFormKey((k) => k + 1);
    allProjects()
      .then((list) => setProjects((list ?? []).map((p) => ({ label: p.name, value: p.id }))))
      .catch(() => undefined);
    userOptions()
      .then((list) => setUsers((list ?? []).map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId }))))
      .catch(() => undefined);
    allTeams()
      .then((list) => setTeams((list ?? []).map((t) => ({ label: t.name, value: t.id }))))
      .catch(() => undefined);
    loadProjectOptions(task?.projectId ?? defaultProjectId);
  }, [open, task, defaultProjectId]);

  const initialValues = task
    ? {
        projectId: task.projectId,
        title: task.title,
        description: task.description,
        priority: task.priority ?? 'MEDIUM',
        status: task.status ?? 'TODO',
        iterationId: task.iterationId ?? undefined,
        milestoneId: task.milestoneId ?? undefined,
        moduleId: task.moduleId ?? undefined,
        assigneeId: task.assigneeId ?? undefined,
        teamId: task.teamId ?? undefined,
        estimatedHours: task.estimatedHours ?? undefined,
        actualHours: task.actualHours ?? undefined,
        startDate: task.startDate ?? undefined,
        dueDate: task.dueDate ?? undefined,
        progress: task.progress ?? 0,
      }
    : {
        projectId: defaultProjectId,
        iterationId: defaultIterationId,
        priority: 'MEDIUM',
        status: 'TODO',
        progress: 0,
      };

  return (
    <ModalForm
      key={formKey}
      title={task ? '编辑任务' : '新增任务'}
      open={open}
      onOpenChange={onOpenChange}
      modalProps={{ destroyOnClose: true }}
      width={640}
      grid
      rowProps={{ gutter: 16 }}
      initialValues={initialValues}
      onFinish={async (values) => {
        const payload = {
          ...values,
          projectId: Number(values.projectId),
          assigneeId: values.assigneeId ? Number(values.assigneeId) : null,
          teamId: values.teamId ? Number(values.teamId) : null,
          iterationId: values.iterationId ? Number(values.iterationId) : null,
          milestoneId: values.milestoneId ? Number(values.milestoneId) : null,
          moduleId: values.moduleId ? Number(values.moduleId) : null,
        };
        if (task) {
          await updateTask(task.id, payload as never);
          message.success('任务已更新');
        } else {
          await createTask(payload as never);
          message.success('任务已创建');
        }
        onOpenChange(false);
        onSaved();
        return true;
      }}
    >
      <ProFormText
        name="title"
        label="任务标题"
        colProps={{ span: 24 }}
        rules={[{ required: true, message: '请输入任务标题' }]}
      />
      <ProFormSelect
        name="projectId"
        label="所属项目"
        colProps={{ span: 12 }}
        disabled={Boolean(task)}
        rules={[{ required: true, message: '请选择项目' }]}
        options={projects}
        fieldProps={{
          onChange: (value: number) => {
            loadProjectOptions(Number(value));
          },
        }}
      />
      <ProFormSelect name="iterationId" label="所属迭代" colProps={{ span: 12 }} allowClear options={iterations} />
      <ProFormSelect name="milestoneId" label="里程碑" colProps={{ span: 12 }} allowClear options={milestones} />
      <ProFormSelect name="moduleId" label="所属模块（末级）" colProps={{ span: 12 }} allowClear options={modules} />
      <ProFormSelect name="assigneeId" label="负责人" colProps={{ span: 12 }} allowClear showSearch options={users} />
      <ProFormSelect name="teamId" label="负责团队" colProps={{ span: 12 }} allowClear options={teams} />
      <ProFormSelect
        name="priority"
        label="优先级"
        colProps={{ span: 12 }}
        options={TASK_PRIORITY_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
      />
      <ProFormSelect
        name="status"
        label="状态"
        colProps={{ span: 12 }}
        options={TASK_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
      />
      <ProFormDatePicker name="startDate" label="开始日期" colProps={{ span: 12 }} fieldProps={{ style: { width: '100%' } }} />
      <ProFormDatePicker name="dueDate" label="截止日期" colProps={{ span: 12 }} fieldProps={{ style: { width: '100%' } }} />
      <ProFormDigit name="estimatedHours" label="预估工时(h)" colProps={{ span: 8 }} min={0} fieldProps={{ precision: 2 }} />
      <ProFormDigit name="actualHours" label="实际工时(h)" colProps={{ span: 8 }} min={0} fieldProps={{ precision: 2 }} />
      <ProFormDigit name="progress" label="进度(%)" colProps={{ span: 8 }} min={0} max={100} fieldProps={{ precision: 0 }} />
      <ProFormTextArea name="description" label="任务描述" colProps={{ span: 24 }} />
    </ModalForm>
  );
}