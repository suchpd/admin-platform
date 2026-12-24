import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Drawer, Modal, Popconfirm, Select, Table, message } from 'antd';
import { useRef, useState } from 'react';
import {
  addTeamMembers,
  changeTeamMemberRole,
  createTeam,
  listTeamMembers,
  pageTeams,
  removeTeam,
  removeTeamMember,
  updateTeam,
  type SysTeam,
  type TeamMember,
  type TeamSaveReq,
} from '@/api/system/team';
import { userOptions } from '@/api/system/user';
import AuthWrapper from '@/components/AuthWrapper';
import { usePermission } from '@/hooks/usePermission';

export const TEAM_ROLE_OPTIONS = [
  { value: 'LEADER', label: '负责人' },
  { value: 'DEV', label: '开发' },
  { value: 'TEST', label: '测试' },
  { value: 'DESIGN', label: '设计' },
  { value: 'IMPL', label: '实施' },
  { value: 'MEMBER', label: '成员' },
];

export default function TeamPage() {
  const actionRef = useRef<ActionType>();
  const { hasPermission } = usePermission();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<SysTeam | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [membersTeam, setMembersTeam] = useState<SysTeam | null>(null);
  const [members, setMembers] = useState<TeamMember[]>([]);
  const [addOpen, setAddOpen] = useState(false);
  const [userList, setUserList] = useState<Array<{ label: string; value: number }>>([]);
  const [selectedUsers, setSelectedUsers] = useState<number[]>([]);
  const [addRole, setAddRole] = useState('MEMBER');

  const canMember = hasPermission('pm:team:member');

  const loadMembers = (teamId: number) => {
    listTeamMembers(teamId)
      .then((res) => setMembers(res ?? []))
      .catch(() => undefined);
  };

  const openMembers = (record: SysTeam) => {
    setMembersTeam(record);
    loadMembers(record.id);
  };

  const openForm = (record: SysTeam | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setOpen(true);
  };

  const columns: ProColumns<SysTeam>[] = [
    {
      title: '团队名称',
      dataIndex: 'name',
      render: (_, record) => <a onClick={() => openMembers(record)}>{record.name}</a>,
    },
    { title: '负责人', dataIndex: 'leaderName', hideInSearch: true, width: 120, render: (_, record) => record.leaderName ?? '-' },
    { title: '成员数', dataIndex: 'memberCount', hideInSearch: true, width: 90 },
    { title: '说明', dataIndex: 'description', hideInSearch: true, ellipsis: true },
    { title: '创建时间', dataIndex: 'createTime', hideInSearch: true, width: 170 },
    {
      title: '操作',
      valueType: 'option',
      width: 200,
      fixed: 'right',
      render: (_, record) => [
        <a key="members" onClick={() => openMembers(record)}>
          成员管理
        </a>,
        <AuthWrapper perm="pm:team:edit" key="edit">
          <a onClick={() => openForm(record)}>编辑</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:team:remove" key="remove">
          <Popconfirm
            title="确定删除该团队吗？"
            onConfirm={async () => {
              await removeTeam(record.id);
              message.success('删除成功');
              actionRef.current?.reload();
            }}
          >
            <a style={{ color: '#dc2626' }}>删除</a>
          </Popconfirm>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<SysTeam>
        headerTitle="团队管理"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 950 }}
        request={async (params) => {
          const result = await pageTeams({
            pageNum: params.current,
            pageSize: params.pageSize,
            name: params.name as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:team:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增团队
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<TeamSaveReq>
        key={formKey}
        title={editing ? '编辑团队' : '新增团队'}
        open={open}
        onOpenChange={setOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : {}}
        onFinish={async (values) => {
          const payload = { ...values, leaderId: values.leaderId ? Number(values.leaderId) : undefined } as TeamSaveReq;
          if (editing) {
            await updateTeam(editing.id, payload);
            message.success('更新成功');
          } else {
            await createTeam(payload);
            message.success('创建成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormText name="name" label="团队名称" rules={[{ required: true, message: '请输入团队名称' }]} />
        <ProFormSelect
          name="leaderId"
          label="团队负责人"
          showSearch
          allowClear
          request={async () => {
            const users = await userOptions();
            return users.map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId }));
          }}
        />
        <ProFormTextArea name="description" label="团队说明" />
      </ModalForm>

      <Drawer
        title={membersTeam ? `团队成员 - ${membersTeam.name}` : '团队成员'}
        open={Boolean(membersTeam)}
        width={720}
        onClose={() => setMembersTeam(null)}
        extra={
          <AuthWrapper perm="pm:team:member">
            <Button
              type="primary"
              size="small"
              icon={<PlusOutlined />}
              onClick={async () => {
                setSelectedUsers([]);
                setAddRole('MEMBER');
                setAddOpen(true);
                const users = await userOptions();
                setUserList(users.map((u) => ({ label: `${u.nickname}(${u.username})`, value: u.userId })));
              }}
            >
              添加成员
            </Button>
          </AuthWrapper>
        }
      >
        <Table<TeamMember>
          rowKey="userId"
          size="small"
          pagination={false}
          dataSource={members}
          columns={[
            { title: '账号', dataIndex: 'username', width: 130 },
            { title: '姓名', dataIndex: 'nickname', width: 120 },
            {
              title: '团队角色',
              dataIndex: 'role',
              width: 150,
              render: (role: string, record: TeamMember) =>
                canMember && membersTeam ? (
                  <Select
                    size="small"
                    style={{ width: 110 }}
                    value={role}
                    options={TEAM_ROLE_OPTIONS}
                    onChange={async (value) => {
                      await changeTeamMemberRole(membersTeam.id, record.userId, value);
                      message.success('角色已更新');
                      loadMembers(membersTeam.id);
                    }}
                  />
                ) : (
                  TEAM_ROLE_OPTIONS.find((o) => o.value === role)?.label ?? role
                ),
            },
            {
              title: '操作',
              width: 80,
              render: (_: unknown, record: TeamMember) =>
                canMember && membersTeam ? (
                  <Popconfirm
                    title="确定将该成员移出团队吗？"
                    onConfirm={async () => {
                      await removeTeamMember(membersTeam.id, record.userId);
                      message.success('已移除');
                      loadMembers(membersTeam.id);
                      actionRef.current?.reload();
                    }}
                  >
                    <a style={{ color: '#dc2626' }}>移除</a>
                  </Popconfirm>
                ) : null,
            },
          ]}
        />
      </Drawer>

      <Modal
        title="添加团队成员"
        open={addOpen}
        onCancel={() => setAddOpen(false)}
        destroyOnClose
        onOk={async () => {
          if (!membersTeam) return;
          if (selectedUsers.length === 0) {
            message.warning('请选择人员');
            return;
          }
          await addTeamMembers(membersTeam.id, { userIds: selectedUsers, role: addRole });
          message.success('添加成功');
          setAddOpen(false);
          loadMembers(membersTeam.id);
          actionRef.current?.reload();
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
            value={selectedUsers}
            onChange={setSelectedUsers}
            options={userList}
          />
        </div>
        <div>
          <div style={{ marginBottom: 6 }}>团队角色</div>
          <Select style={{ width: '100%' }} value={addRole} onChange={setAddRole} options={TEAM_ROLE_OPTIONS} />
        </div>
      </Modal>
    </PageContainer>
  );
}