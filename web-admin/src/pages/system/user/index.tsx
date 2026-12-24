import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormSelect,
  ProFormText,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Form, Input, Modal, Popconfirm, Select, Switch, message } from 'antd';
import { useRef, useState } from 'react';
import {
  changeUserStatus,
  createUser,
  pageUsers,
  removeUsers,
  resetUserPassword,
  updateUser,
  type SysUser,
} from '@/api/system/user';
import {
  assignUserRoles,
  getUserRoleIds,
  listRoleOptions,
} from '@/api/system/role';
import AuthWrapper from '@/components/AuthWrapper';

/**
 * 用户列表：新增、编辑、删除、启停用、重置密码、分配角色。
 */
export default function UserList() {
  const actionRef = useRef<ActionType>();
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<SysUser | null>(null);
  const [formKey, setFormKey] = useState(0);
  const [roleOpen, setRoleOpen] = useState(false);
  const [roleUserId, setRoleUserId] = useState<number | null>(null);
  const [roleUserName, setRoleUserName] = useState('');
  const [roleOptions, setRoleOptions] = useState<{ label: string; value: number }[]>([]);
  const [selectedRoles, setSelectedRoles] = useState<number[]>([]);
  const [resetUser, setResetUser] = useState<SysUser | null>(null);
  const [resetPassword, setResetPassword] = useState('');

  /** 打开分配角色弹窗：同时拉全部角色和该用户已有角色 */
  const openAssignRole = async (user: SysUser) => {
    setRoleUserId(user.userId);
    setRoleUserName(user.nickname);
    const [roles, own] = await Promise.all([
      listRoleOptions(),
      getUserRoleIds(user.userId),
    ]);
    setRoleOptions(roles.map((role) => ({ label: role.roleName, value: role.roleId })));
    setSelectedRoles(own);
    setRoleOpen(true);
  };

  const openForm = (user: SysUser | null) => {
    setEditing(user);
    setFormKey((k) => k + 1);
    setFormOpen(true);
  };

  const columns: ProColumns<SysUser>[] = [
    { title: '账号', dataIndex: 'username', width: 130 },
    { title: '姓名', dataIndex: 'nickname', width: 110 },
    { title: '部门', dataIndex: 'deptName', hideInSearch: true, width: 130 },
    { title: '手机号', dataIndex: 'phone', hideInSearch: true },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      valueType: 'select',
      valueEnum: {
        0: { text: '正常', status: 'Success' },
        1: { text: '停用', status: 'Error' },
      },
      render: (_, record) => (
        <AuthWrapper perm="system:user:edit">
          <Switch
            size="small"
            checked={record.status === 0}
            checkedChildren="正常"
            unCheckedChildren="停用"
            onChange={async (checked) => {
              await changeUserStatus(record.userId, checked ? 0 : 1);
              message.success(checked ? '已启用' : '已停用');
              actionRef.current?.reload();
            }}
          />
        </AuthWrapper>
      ),
    },
    { title: '创建时间', dataIndex: 'createTime', valueType: 'dateTime', hideInSearch: true, width: 170 },
    {
      title: '操作',
      valueType: 'option',
      width: 260,
      fixed: 'right',
      render: (_, record) => [
        <AuthWrapper perm="system:user:edit" key="role">
          <a onClick={() => openAssignRole(record)}>分配角色</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:user:edit" key="edit">
          <a onClick={() => openForm(record)}>修改</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:user:resetPwd" key="reset">
          <a
            onClick={() => {
              setResetUser(record);
              setResetPassword('');
            }}
          >
            重置密码
          </a>
        </AuthWrapper>,
        <AuthWrapper perm="system:user:remove" key="remove">
          <Popconfirm
            title={`确定删除用户「${record.nickname}」吗？`}
            onConfirm={async () => {
              await removeUsers([record.userId]);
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
      <ProTable<SysUser>
        headerTitle="用户列表"
        rowKey="userId"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1150 }}
        request={async (params) => {
          const result = await pageUsers({
            pageNum: params.current,
            pageSize: params.pageSize,
            username: params.username as string,
            nickname: params.nickname as string,
            status: params.status as number,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="system:user:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增用户
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm
        key={formKey}
        title={editing ? '编辑用户' : '新增用户'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : { status: 0 }}
        onFinish={async (values) => {
          if (editing) {
            await updateUser(editing.userId, {
              nickname: values.nickname,
              phone: values.phone,
              email: values.email,
              status: values.status,
            });
            message.success('更新成功');
          } else {
            await createUser(values as never);
            message.success('新增成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        {!editing && (
          <>
            <ProFormText name="username" label="账号" rules={[{ required: true, message: '请输入账号' }]} />
            <ProFormText.Password
              name="password"
              label="初始密码"
              rules={[{ required: true, message: '请输入初始密码' }, { min: 8, message: '至少 8 位' }]}
            />
          </>
        )}
        <ProFormText name="nickname" label="姓名" rules={[{ required: true, message: '请输入姓名' }]} />
        <ProFormText name="phone" label="手机号" />
        <ProFormText name="email" label="邮箱" />
        <ProFormSelect
          name="status"
          label="状态"
          initialValue={0}
          options={[
            { label: '正常', value: 0 },
            { label: '停用', value: 1 },
          ]}
        />
      </ModalForm>

      <Modal
        title={`分配角色${roleUserName ? ` - ${roleUserName}` : ''}`}
        open={roleOpen}
        onCancel={() => setRoleOpen(false)}
        onOk={async () => {
          if (roleUserId == null) return;
          await assignUserRoles(roleUserId, selectedRoles);
          message.success('分配成功，该用户需重新登录后生效');
          setRoleOpen(false);
          actionRef.current?.reload();
        }}
        destroyOnClose
      >
        <Select
          mode="multiple"
          allowClear
          style={{ width: '100%', marginTop: 12 }}
          placeholder="请选择角色，可多选"
          value={selectedRoles}
          onChange={(values) => setSelectedRoles(values)}
          options={roleOptions}
        />
      </Modal>

      <Modal
        title={`重置密码${resetUser ? ` - ${resetUser.nickname}` : ''}`}
        open={Boolean(resetUser)}
        onCancel={() => setResetUser(null)}
        destroyOnClose
        onOk={async () => {
          if (!resetUser) return;
          if (resetPassword.length < 8) {
            message.warning('密码至少 8 位');
            return;
          }
          await resetUserPassword(resetUser.userId, resetPassword);
          message.success('密码已重置');
          setResetUser(null);
        }}
      >
        <Form layout="vertical">
          <Form.Item label="新密码">
            <Input.Password
              placeholder="请输入至少 8 位新密码"
              value={resetPassword}
              onChange={(e) => setResetPassword(e.target.value)}
            />
          </Form.Item>
        </Form>
      </Modal>
    </PageContainer>
  );
}