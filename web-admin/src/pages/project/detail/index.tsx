import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDatePicker,
  ProFormDigit,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
} from '@ant-design/pro-components';
import {
  Button,
  Card,
  Col,
  Descriptions,
  Drawer,
  Empty,
  Modal,
  Popconfirm,
  Progress,
  Row,
  Select,
  Space,
  Statistic,
  Table,
  Tabs,
  Tag,
  Tree,
  message,
} from 'antd';
import { useCallback, useEffect, useMemo, useRef, useState, type ReactNode } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  addProjectMembers,
  changeProjectMemberRole,
  createMilestone,
  createModule,
  deleteMilestone,
  deleteModule,
  getProject,
  getProjectStats,
  listMilestones,
  listProjectMembers,
  moduleTree,
  refreshProjectStats,
  removeProjectMember,
  updateMilestone,
  updateModule,
  type Milestone,
  type PmProject,
  type ProjectMember,
  type ProjectModule,
} from '@/api/pm/project';
import {
  addFromIteration,
  bindIterationTask,
  closeIteration,
  createIteration,
  createNextIteration,
  deleteIteration,
  exportIterationReport,
  iterationReport,
  iterationTasks,
  pageIterations,
  pageTasks,
  publishIteration,
  removeIterationTask,
  revokeIteration,
  updateIteration,
  type IterationMetrics,
  type IterationReportDetail,
  type PmIteration,
  type PmTask,
  type ProgressSnapshot,
} from '@/api/pm/task';
import { userOptions } from '@/api/system/user';
import AuthWrapper from '@/components/AuthWrapper';
import { usePermission } from '@/hooks/usePermission';
import {
  ITERATION_STATUS_OPTIONS,
  MILESTONE_STATUS_OPTIONS,
  PROJECT_ROLE_OPTIONS,
  PROJECT_STATUS_OPTIONS,
  TASK_PRIORITY_MAP,
  TASK_STATUS_MAP,
  renderTag,
  shortDate,
  type OptionItem,
} from '@/utils/pm';

const optionToEnum = (options: OptionItem[]) =>
  Object.fromEntries(options.map((o) => [o.value, { text: o.label }]));

// ========== 概览（含成员） ==========
function OverviewTab({ project, onChanged }: { project: PmProject; onChanged: () => void }) {
  const { hasPermission } = usePermission();
  const canManageMember = hasPermission('pm:project:member');
  const [members, setMembers] = useState<ProjectMember[]>([]);
  const [addOpen, setAddOpen] = useState(false);
  const [userSelectOpen, setUserSelectOpen] = useState(false);
  const [selectedUsers, setSelectedUsers] = useState<number[]>([]);
  const [addRole, setAddRole] = useState('MEMBER');
  const [options, setOptions] = useState<Array<{ label: string; value: number }>>([]);

  const loadMembers = useCallback(() => {
    listProjectMembers(project.id)
      .then((res) => setMembers(res ?? []))
      .catch(() => undefined);
  }, [project.id]);

  useEffect(() => {
    loadMembers();
  }, [loadMembers]);

  const openAdd = async () => {
    setSelectedUsers([]);
    setAddRole('MEMBER');
    setAddOpen(true);
    const users = await userOptions();
    setOptions(users.map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId })));
  };

  const memberColumns = [
    { title: '账号', dataIndex: 'username', width: 130 },
    { title: '姓名', dataIndex: 'nickname', width: 120 },
    {
      title: '项目角色',
      dataIndex: 'role',
      width: 140,
      render: (role: string, record: ProjectMember) =>
        canManageMember ? (
          <Select
            size="small"
            style={{ width: 120 }}
            value={role}
            options={PROJECT_ROLE_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
            onChange={async (value) => {
              await changeProjectMemberRole(project.id, record.userId, value);
              message.success('角色已更新');
              loadMembers();
            }}
          />
        ) : (
          renderTag(PROJECT_ROLE_OPTIONS, role)
        ),
    },
    { title: '加入时间', dataIndex: 'joinedAt', width: 180 },
    {
      title: '操作',
      width: 100,
      render: (_: unknown, record: ProjectMember) => (
        <AuthWrapper perm="pm:project:member">
          <Popconfirm
            title="确定移出该项目成员吗？"
            onConfirm={async () => {
              await removeProjectMember(project.id, record.userId);
              message.success('已移除');
              loadMembers();
              onChanged();
            }}
          >
            <a style={{ color: '#dc2626' }}>移除</a>
          </Popconfirm>
        </AuthWrapper>
      ),
    },
  ];

  return (
    <div>
      <Card>
        <Descriptions column={{ xs: 1, md: 3 }}>
          <Descriptions.Item label="项目名称">{project.name}</Descriptions.Item>
          <Descriptions.Item label="项目编码">{project.code}</Descriptions.Item>
          <Descriptions.Item label="项目状态">{renderTag(PROJECT_STATUS_OPTIONS, project.status)}</Descriptions.Item>
          <Descriptions.Item label="项目经理">{project.managerName ?? '-'}</Descriptions.Item>
          <Descriptions.Item label="计划周期">
            {project.startDate ?? '-'} ~ {project.endDate ?? '-'}
          </Descriptions.Item>
          <Descriptions.Item label="创建时间">{project.createTime ?? '-'}</Descriptions.Item>
          <Descriptions.Item label="项目描述" span={3}>
            {project.description || '暂无描述'}
          </Descriptions.Item>
        </Descriptions>
      </Card>

      <Row gutter={16} style={{ marginTop: 16 }}>
        <Col xs={12} md={6}>
          <Card>
            <Statistic title="任务总数" value={project.totalTasks ?? 0} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic title="已完成任务" value={project.completedTasks ?? 0} valueStyle={{ color: '#16a34a' }} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic title="总工时(h)" value={Number(project.totalHours ?? 0)} precision={1} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card>
            <Statistic title="已完成工时(h)" value={Number(project.completedHours ?? 0)} precision={1} />
          </Card>
        </Col>
      </Row>

      <Card title="项目整体进度" style={{ marginTop: 16 }}>
        <Progress percent={Math.round(Number(project.progress ?? 0))} strokeColor="#2563eb" />
      </Card>

      <Card
        title={`项目成员（${members.length}）`}
        style={{ marginTop: 16 }}
        extra={
          <AuthWrapper perm="pm:project:member">
            <Button type="primary" size="small" icon={<PlusOutlined />} onClick={openAdd}>
              添加成员
            </Button>
          </AuthWrapper>
        }
      >
        <Table<ProjectMember>
          rowKey="userId"
          size="small"
          pagination={false}
          dataSource={members}
          columns={memberColumns}
          locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无成员" /> }}
        />
      </Card>

      <Modal
        title="添加项目成员"
        open={addOpen}
        onCancel={() => setAddOpen(false)}
        destroyOnClose
        onOk={async () => {
          if (selectedUsers.length === 0) {
            message.warning('请选择要添加的成员');
            return;
          }
          await addProjectMembers(project.id, { userIds: selectedUsers, role: addRole });
          message.success('添加成功');
          setAddOpen(false);
          loadMembers();
          onChanged();
        }}
      >
        <div style={{ marginBottom: 12 }}>
          <div style={{ marginBottom: 6 }}>选择人员</div>
          <Select
            mode="multiple"
            showSearch
            optionFilterProp="label"
            style={{ width: '100%' }}
            placeholder="搜索并选择人员"
            open={userSelectOpen}
            onDropdownVisibleChange={setUserSelectOpen}
            value={selectedUsers}
            onChange={setSelectedUsers}
            options={options}
          />
        </div>
        <div>
          <div style={{ marginBottom: 6 }}>项目角色</div>
          <Select
            style={{ width: '100%' }}
            value={addRole}
            onChange={setAddRole}
            options={PROJECT_ROLE_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
          />
        </div>
      </Modal>
    </div>
  );
}

// ========== 里程碑 ==========
function MilestoneTab({ projectId }: { projectId: number }) {
  const [rows, setRows] = useState<Milestone[]>([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Milestone | null>(null);
  const [formKey, setFormKey] = useState(0);

  const load = useCallback(() => {
    listMilestones(projectId)
      .then((res) => setRows(res ?? []))
      .catch(() => undefined);
  }, [projectId]);

  useEffect(() => {
    load();
  }, [load]);

  const columns = [
    { title: '里程碑名称', dataIndex: 'name' },
    { title: '计划日期', dataIndex: 'plannedDate', width: 120, render: (v?: string) => shortDate(v) },
    { title: '实际日期', dataIndex: 'actualDate', width: 120, render: (v?: string) => shortDate(v) },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => renderTag(MILESTONE_STATUS_OPTIONS, v) },
    {
      title: '进度',
      dataIndex: 'progress',
      width: 140,
      render: (v?: number) => <Progress percent={Math.round(Number(v ?? 0))} size="small" />,
    },
    { title: '权重', dataIndex: 'weight', width: 80 },
    {
      title: '操作',
      width: 130,
      render: (_: unknown, record: Milestone) => [
        <AuthWrapper perm="pm:project:milestone" key="edit">
          <a
            onClick={() => {
              setEditing(record);
              setFormKey((k) => k + 1);
              setOpen(true);
            }}
          >
            编辑
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:project:milestone" key="del">
          <Popconfirm
            title="确定删除该里程碑吗？"
            onConfirm={async () => {
              await deleteMilestone(record.id);
              message.success('删除成功');
              load();
            }}
          >
            <a style={{ color: '#dc2626' }}>删除</a>
          </Popconfirm>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <div>
      <div style={{ marginBottom: 12, textAlign: 'right' }}>
        <AuthWrapper perm="pm:project:milestone">
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              setEditing(null);
              setFormKey((k) => k + 1);
              setOpen(true);
            }}
          >
            新增里程碑
          </Button>
        </AuthWrapper>
      </div>
      <Table<Milestone>
        rowKey="id"
        size="small"
        dataSource={rows}
        columns={columns}
        pagination={false}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无里程碑" /> }}
      />

      <ModalForm
        key={formKey}
        title={editing ? '编辑里程碑' : '新增里程碑'}
        open={open}
        onOpenChange={setOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : { status: 'PENDING', weight: 1 }}
        onFinish={async (values) => {
          const payload = { ...values, projectId } as Milestone;
          if (editing) {
            await updateMilestone(editing.id, payload);
          } else {
            await createMilestone(payload);
          }
          message.success('保存成功');
          load();
          return true;
        }}
      >
        <ProFormText name="name" label="里程碑名称" rules={[{ required: true, message: '请输入名称' }]} />
        <ProFormDatePicker name="plannedDate" label="计划日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormDatePicker name="actualDate" label="实际日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormSelect
          name="status"
          label="状态"
          options={MILESTONE_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
        />
        <ProFormDigit name="weight" label="权重" min={0} fieldProps={{ precision: 2 }} />
        <ProFormTextArea name="description" label="说明" />
      </ModalForm>
    </div>
  );
}

// ========== 模块结构 ==========
function ModuleTab({ projectId }: { projectId: number }) {
  const [tree, setTree] = useState<ProjectModule[]>([]);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ProjectModule | null>(null);
  const [parent, setParent] = useState<ProjectModule | null>(null);
  const formRef = useRef({ name: '', phase: '', description: '' });

  const load = useCallback(() => {
    moduleTree(projectId)
      .then((res) => setTree(res ?? []))
      .catch(() => undefined);
  }, [projectId]);

  useEffect(() => {
    load();
  }, [load]);

  /**

   * 树节点渲染：名称 + 进度
   */
  const toTreeData = (nodes: ProjectModule[]): Array<Record<string, unknown>> =>
    nodes.map((node) => ({
      key: node.id,
      title: (
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '2px 0' }}>
          <Tag color={node.level >= 4 ? 'purple' : 'blue'}>L{node.level}</Tag>
          <span style={{ fontWeight: node.level <= 2 ? 600 : 400 }}>{node.name}</span>
          {node.phase && <Tag>{node.phase}</Tag>}
          <span style={{ color: '#94a3b8', fontSize: 12 }}>
            任务 {node.completedTasks ?? 0}/{node.totalTasks ?? 0}
          </span>
          <Progress
            percent={Math.round(Number(node.progress ?? 0))}
            size="small"
            style={{ width: 120, margin: 0 }}
          />
          <Space size={4}>
            <AuthWrapper perm="pm:project:module">
              {node.level < 4 && (
                <a
                  onClick={(e) => {
                    e.stopPropagation();
                    setEditing(null);
                    setParent(node);
                    Object.assign(formRef.current, { name: '', phase: node.phase ?? '', description: '' });
                    setModalOpen(true);
                  }}
                >
                  添加子模块
                </a>
              )}
              <a
                onClick={(e) => {
                  e.stopPropagation();
                  setEditing(node);
                  setParent(null);
                  Object.assign(formRef.current, { name: node.name, phase: node.phase ?? '', description: node.description ?? '' });
                  setModalOpen(true);
                }}
              >
                编辑
              </a>
              <Popconfirm
                title="确定删除该模块吗？"
                onConfirm={async () => {
                  await deleteModule(node.id);
                  message.success('删除成功');
                  load();
                }}
              >
                <a style={{ color: '#dc2626' }} onClick={(e) => e.stopPropagation()}>
                  删除
                </a>
              </Popconfirm>
            </AuthWrapper>
          </Space>
        </div>
      ),
      children: node.children?.length ? toTreeData(node.children) : undefined,
    }));

  return (
    <div>
      <div style={{ marginBottom: 12, display: 'flex', justifyContent: 'space-between' }}>
        <span style={{ color: '#64748b', fontSize: 13 }}>
          模块层级最多 4 级（L1 ~ L4），L4 为末级模块，任务挂在末级模块上
        </span>
        <Space>
          <AuthWrapper perm="pm:project:module">
            <Button
              onClick={async () => {
                await refreshProjectStats(projectId);
                message.success('统计已刷新');
                load();
              }}
            >
              重新计算统计
            </Button>
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                setEditing(null);
                setParent(null);
                Object.assign(formRef.current, { name: '', phase: '', description: '' });
                setModalOpen(true);
              }}
            >
              新增根模块
            </Button>
          </AuthWrapper>
        </Space>
      </div>

      <Card>
        {tree.length === 0 ? (
          <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无模块" />
        ) : (
          <Tree treeData={toTreeData(tree) as never} defaultExpandAll showLine blockNode />
        )}
      </Card>

      <ModalForm
        title={editing ? '编辑模块' : parent ? `在「${parent.name}」下新增子模块` : '新增根模块'}
        open={modalOpen}
        onOpenChange={setModalOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={{ ...formRef.current }}
        onFinish={async (values) => {
          const payload = {
            ...values,
            projectId,
            parentId: parent?.id ?? (editing?.parentId || 0),
          } as ProjectModule;
          if (editing) {
            await updateModule(editing.id, payload);
          } else {
            await createModule(payload);
          }
          message.success('保存成功');
          setModalOpen(false);
          load();
          return true;
        }}
      >
        <ProFormText name="name" label="模块名称" rules={[{ required: true, message: '请输入模块名称' }]} />
        <ProFormText name="phase" label="所属阶段" placeholder="如 需求/设计/开发/测试/上线" />
        <ProFormTextArea name="description" label="说明" />
      </ModalForm>
    </div>
  );
}

// ========== 迭代管理 ==========
function IterationTab({ projectId }: { projectId: number }) {
  const { hasPermission } = usePermission();
  const [rows, setRows] = useState<PmIteration[]>([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<PmIteration | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [taskDrawer, setTaskDrawer] = useState<PmIteration | null>(null);
  const [iterTasks, setIterTasks] = useState<PmTask[]>([]);
  const [projectTasks, setProjectTasks] = useState<PmTask[]>([]);
  const [bindTaskId, setBindTaskId] = useState<number | undefined>(undefined);
  const [report, setReport] = useState<IterationReportDetail | null>(null);
  const [reportOpen, setReportOpen] = useState(false);

  const load = useCallback(() => {
    pageIterations({ projectId, pageNum: 1, pageSize: 100 })
      .then((res) => setRows(res.rows ?? []))
      .catch(() => undefined);
  }, [projectId]);

  useEffect(() => {
    load();
  }, [load]);

  const loadIterTasks = useCallback((iterId: number) => {
    iterationTasks(iterId)
      .then((res) => setIterTasks(res ?? []))
      .catch(() => undefined);
  }, []);

  const openTaskDrawer = async (record: PmIteration) => {
    setTaskDrawer(record);
    setBindTaskId(undefined);
    loadIterTasks(record.id);
    const res = await pageTasks({ projectId, pageNum: 1, pageSize: 500 });
    setProjectTasks(res.rows ?? []);
  };

  const openReport = async (record: PmIteration) => {
    const data = await iterationReport(record.id);
    setReport(data);
    setReportOpen(true);
  };

  const columns = [
    { title: '迭代名称', dataIndex: 'name', render: (name: string) => <b>{name}</b> },
    { title: '状态', dataIndex: 'status', width: 90, render: (v: string) => renderTag(ITERATION_STATUS_OPTIONS, v) },
    {
      title: '周期',
      width: 200,
      render: (_: unknown, record: PmIteration) => `${shortDate(record.startDate)} ~ ${shortDate(record.endDate)}`,
    },
    {
      title: '操作',
      width: 340,
      render: (_: unknown, record: PmIteration) => {
        const actions: ReactNode[] = [];
        actions.push(
          <a key="tasks" onClick={() => openTaskDrawer(record)}>
            任务
          </a>,
        );
        if (record.status === 'planning') {
          actions.push(
            <AuthWrapper perm="pm:iteration:publish" key="publish">
              <Popconfirm
                title="发布迭代将冻结任务基线并生成基线快照，确定继续吗？"
                onConfirm={async () => {
                  const count = await publishIteration(record.id);
                  message.success(`迭代已发布，基线任务 ${count ?? 0} 条`);
                  load();
                }}
              >
                <a>发布</a>
              </Popconfirm>
            </AuthWrapper>,
          );
        }
        if (record.status === 'ongoing') {
          actions.push(
            <AuthWrapper perm="pm:iteration:reportExport" key="report">
              <a onClick={() => openReport(record)}>报告</a>
            </AuthWrapper>,
            <AuthWrapper perm="pm:iteration:close" key="close">
              <Popconfirm
                title="结案后将生成结案快照，且不可再修改任务绑定，确定结案吗？"
                onConfirm={async () => {
                  await closeIteration(record.id);
                  message.success('迭代已结案');
                  load();
                }}
              >
                <a>结案</a>
              </Popconfirm>
            </AuthWrapper>,
            <AuthWrapper perm="pm:iteration:revoke" key="revoke">
              <Popconfirm
                title="撤销发布将回到规划中状态并清除基线/快照，确定继续吗？"
                onConfirm={async () => {
                  await revokeIteration(record.id);
                  message.success('已撤销发布');
                  load();
                }}
              >
                <a style={{ color: '#d97706' }}>撤销发布</a>
              </Popconfirm>
            </AuthWrapper>,
          );
        }
        if (record.status === 'ended') {
          actions.push(
            <a key="report" onClick={() => openReport(record)}>
              报告
            </a>,
          );
        }
        actions.push(
          <AuthWrapper perm="pm:iteration:edit" key="edit">
            <a
              onClick={() => {
                setEditing(record);
                setFormKey((k) => k + 1);
                setOpen(true);
              }}
            >
              编辑
            </a>
          </AuthWrapper>,
        );
        if (record.status === 'planning') {
          actions.push(
            <AuthWrapper perm="pm:iteration:add" key="next">
              <a
                onClick={async () => {
                  await createNextIteration(record.id, { name: `${record.name}-下一迭代`, startDate: record.endDate });
                  message.success('已创建下一迭代');
                  load();
                }}
              >
                下一迭代
              </a>
            </AuthWrapper>,
            <AuthWrapper perm="pm:iteration:remove" key="del">
              <Popconfirm
                title="确定删除该迭代吗？"
                onConfirm={async () => {
                  await deleteIteration(record.id);
                  message.success('删除成功');
                  load();
                }}
              >
                <a style={{ color: '#dc2626' }}>删除</a>
              </Popconfirm>
            </AuthWrapper>,
          );
        }
        return actions;
      },
    },
  ];

  const boundTaskIds = useMemo(() => new Set(iterTasks.map((t) => t.id)), [iterTasks]);
  const bindOptions = projectTasks
    .filter((t) => !boundTaskIds.has(t.id))
    .map((t) => ({ label: `[${t.status}] ${t.title}`, value: t.id }));

  const reportDims = (report?.dimensions ?? []) as ProgressSnapshot[];

  return (
    <div>
      <div style={{ marginBottom: 12, textAlign: 'right' }}>
        <AuthWrapper perm="pm:iteration:add">
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              setEditing(null);
              setFormKey((k) => k + 1);
              setOpen(true);
            }}
          >
            新增迭代
          </Button>
        </AuthWrapper>
      </div>

      <Table<PmIteration>
        rowKey="id"
        size="small"
        dataSource={rows}
        columns={columns}
        pagination={false}
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无迭代" /> }}
      />

      <ModalForm
        key={formKey}
        title={editing ? '编辑迭代' : '新增迭代'}
        open={open}
        onOpenChange={setOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : {}}
        onFinish={async (values) => {
          const payload = { ...values, projectId } as Partial<PmIteration>;
          if (editing) {
            await updateIteration(editing.id, payload);
          } else {
            await createIteration(payload);
          }
          message.success('保存成功');
          load();
          return true;
        }}
      >
        <ProFormText name="name" label="迭代名称" rules={[{ required: true, message: '请输入迭代名称' }]} />
        <ProFormDatePicker name="startDate" label="开始日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormDatePicker name="endDate" label="结束日期" fieldProps={{ style: { width: '100%' } }} />
        <ProFormTextArea name="description" label="迭代目标" />
      </ModalForm>

      <Drawer
        title={taskDrawer ? `迭代任务 - ${taskDrawer.name}` : '迭代任务'}
        open={Boolean(taskDrawer)}
        width={860}
        onClose={() => setTaskDrawer(null)}
        extra={
          taskDrawer && taskDrawer.status !== 'ended' && hasPermission('pm:iteration:bind') ? (
            <Space>
              <Select
                showSearch
                optionFilterProp="label"
                style={{ width: 320 }}
                placeholder="选择项目任务绑定到本迭代"
                value={bindTaskId}
                onChange={setBindTaskId}
                options={bindOptions}
              />
              <Button
                type="primary"
                disabled={!bindTaskId}
                onClick={async () => {
                  if (!bindTaskId || !taskDrawer) return;
                  await bindIterationTask({ taskId: bindTaskId, iterationId: taskDrawer.id });
                  message.success('绑定成功');
                  setBindTaskId(undefined);
                  loadIterTasks(taskDrawer.id);
                  load();
                }}
              >
                绑定
              </Button>
            </Space>
          ) : undefined
        }
      >
        <Table<PmTask>
          rowKey="id"
          size="small"
          dataSource={iterTasks}
          pagination={false}
          columns={[
            { title: '任务名称', dataIndex: 'title' },
            { title: '优先级', dataIndex: 'priority', width: 80, render: (v: string) => renderTag(TASK_PRIORITY_MAP, v) },
            { title: '状态', dataIndex: 'status', width: 90, render: (v: string) => renderTag(TASK_STATUS_MAP, v) },
            { title: '负责人', dataIndex: 'assigneeName', width: 100, render: (v?: string) => v ?? '-' },
            {
              title: '进度',
              dataIndex: 'progress',
              width: 130,
              render: (v?: number) => <Progress percent={Math.round(Number(v ?? 0))} size="small" />,
            },
            {
              title: '操作',
              width: 80,
              render: (_: unknown, record: PmTask) =>
                taskDrawer && taskDrawer.status !== 'ended' ? (
                  <AuthWrapper perm="pm:iteration:bind">
                    <Popconfirm
                      title="确定将该任务移出迭代吗？"
                      onConfirm={async () => {
                        await removeIterationTask(taskDrawer.id, record.id);
                        message.success('已移出');
                        loadIterTasks(taskDrawer.id);
                        load();
                      }}
                    >
                      <a style={{ color: '#dc2626' }}>移出</a>
                    </Popconfirm>
                  </AuthWrapper>
                ) : null,
            },
          ]}
          locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无绑定任务" /> }}
        />
        {taskDrawer && taskDrawer.status === 'planning' && taskDrawer.prevIterId ? (
          <Button
            style={{ marginTop: 12 }}
            onClick={async () => {
              await addFromIteration(taskDrawer.id, { sourceIterationId: taskDrawer.prevIterId as number });
              message.success('已从上一迭代同步任务');
              loadIterTasks(taskDrawer.id);
              load();
            }}
          >
            从上一迭代同步任务
          </Button>
        ) : null}
      </Drawer>

      <Modal
        title={taskDrawer ? `迭代报告 - ${taskDrawer.name}` : '迭代报告'}
        open={reportOpen}
        onCancel={() => setReportOpen(false)}
        footer={[
          taskDrawer && hasPermission('pm:iteration:reportExport') ? (
            <Button key="export" type="primary" onClick={() => exportIterationReport(taskDrawer.id)}>
              导出 Excel
            </Button>
          ) : null,
          <Button key="close" onClick={() => setReportOpen(false)}>
            关闭
          </Button>,
        ]}
        width={960}
        destroyOnClose
      >
        {report?.metrics ? (
          <>
            <Descriptions bordered size="small" column={3}>
              <Descriptions.Item label="迭代状态">
                {renderTag(ITERATION_STATUS_OPTIONS, report.metrics.status)}
              </Descriptions.Item>
              <Descriptions.Item label="任务总数">{report.metrics.totalTasks ?? 0}</Descriptions.Item>
              <Descriptions.Item label="已完成">{report.metrics.completedTasks ?? 0}</Descriptions.Item>
              <Descriptions.Item label="权重进度">
                {report.metrics.weightedProgress != null ? `${report.metrics.weightedProgress}%` : '-'}
              </Descriptions.Item>
              <Descriptions.Item label="计划进度">
                {report.metrics.plannedProgress != null ? `${report.metrics.plannedProgress}%` : '-'}
              </Descriptions.Item>
              <Descriptions.Item label="预测进度">
                {report.metrics.predictedProgress != null ? `${report.metrics.predictedProgress}%` : '-'}
              </Descriptions.Item>
            </Descriptions>
            <div style={{ marginTop: 14, fontWeight: 600 }}>各维度进度</div>
            <Table<ProgressSnapshot>
              rowKey={(record, index) => `${record.id ?? ''}-${index}`}
              size="small"
              style={{ marginTop: 8 }}
              dataSource={reportDims}
              pagination={false}
              columns={[
                { title: '维度', dataIndex: 'dimensionType', width: 110 },
                { title: '维度值', dataIndex: 'dimensionValue', render: (v?: string) => v ?? '-' },
                { title: '任务数', dataIndex: 'taskCount', width: 80 },
                { title: '完成数', dataIndex: 'completedCount', width: 80 },
                {
                  title: '计划进度',
                  dataIndex: 'plannedProgress',
                  width: 100,
                  render: (v?: number) => (v != null ? `${v}%` : '-'),
                },
                {
                  title: '实际进度',
                  dataIndex: 'actualProgress',
                  width: 100,
                  render: (v?: number) => (v != null ? `${v}%` : '-'),
                },
              ]}
              locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="暂无快照数据" /> }}
            />
          </>
        ) : (
          <Empty description="暂无报告数据" />
        )}
      </Modal>
    </div>
  );
}

// ========== 页面入口 ==========
export default function ProjectDetail() {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const projectId = Number(id);
  const [project, setProject] = useState<PmProject | null>(null);

  const load = useCallback(() => {
    if (!projectId) return;
    Promise.all([getProject(projectId), getProjectStats(projectId)])
      .then(([p]) => setProject(p))
      .catch(() => undefined);
  }, [projectId]);

  useEffect(() => {
    load();
  }, [load]);

  if (!project) {
    return (
      <PageContainer title="项目详情" onBack={() => navigate('/project')}>
        <Card>
          <Empty description="加载中或项目不存在" />
        </Card>
      </PageContainer>
    );
  }

  return (
    <PageContainer
      title={
        <Space>
          {project.name}
          {renderTag(PROJECT_STATUS_OPTIONS, project.status)}
        </Space>
      }
      subTitle={project.code}
      onBack={() => navigate('/project')}
      extra={
        <Button onClick={load}>刷新</Button>
      }
    >
      <Tabs
        defaultActiveKey="overview"
        items={[
          { key: 'overview', label: '项目概览', children: <OverviewTab project={project} onChanged={load} /> },
          { key: 'milestone', label: '里程碑', children: <MilestoneTab projectId={projectId} /> },
          { key: 'module', label: '模块结构', children: <ModuleTab projectId={projectId} /> },
          { key: 'iteration', label: '迭代管理', children: <IterationTab projectId={projectId} /> },
        ]}
      />
    </PageContainer>
  );
}