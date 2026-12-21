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
import { Button, Modal, Select, message } from 'antd';
import { useRef, useState } from 'react';
import { createUser, pageUsers, type SysUser } from '@/api/system/user';
import {
  assignUserRoles,
  getUserRoleIds,
  listRoleOptions,
} from '@/api/system/role';
import AuthWrapper from '@/components/AuthWrapper';

/**
 * 用户列表标准页模板：ProTable + ModalForm。
 * <p>新页面照抄这个结构即可，只改 columns 与 api 方法。</p>
 */
export default function UserList() {
  const actionRef = useRef<ActionType>();
  const [createOpen, setCreateOpen] = useState(false);
  const [roleOpen, setRoleOpen] = useState(false);
  const [roleUserId, setRoleUserId] = useState<number | null>(null);
  const [roleUserName, setRoleUserName] = useState('');
  const [roleOptions, setRoleOptions] = useState<{ label: string; value: number }[]>([]);
  const [selectedRoles, setSelectedRoles] = useState<number[]>([]);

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

  const columns: ProColumns<SysUser>[] = [
    { title: '账号', dataIndex: 'username', width: 140 },
    { title: '姓名', dataIndex: 'nickname', width: 120 },
    { title: '部门', dataIndex: 'deptName', hideInSearch: true, width: 140 },
    { title: '手机号', dataIndex: 'phone', hideInSearch: true },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      valueEnum: {
        0: { text: '正常', status: 'Success' },
        1: { text: '停用', status: 'Error' },
      },
    },
    { title: '创建时间', dataIndex: 'createTime', valueType: 'dateTime', hideInSearch: true, width: 170 },
    {
      title: '操作',
      valueType: 'option',
      width: 180,
      render: (_, record) => [
        <AuthWrapper perm="system:user:edit" key="role">
          <a onClick={() => openAssignRole(record)}>分配角色</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:user:edit" key="edit">
          <a>修改</a>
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
            <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateOpen(true)}>
              新增用户
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm
        title="新增用户"
        open={createOpen}
        onOpenChange={setCreateOpen}
        modalProps={{ destroyOnClose: true }}
        onFinish={async (values) => {
          await createUser(values as never);
          message.success('新增成功');
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormText name="username" label="账号" rules={[{ required: true, message: '请输入账号' }]} />
        <ProFormText name="nickname" label="姓名" rules={[{ required: true, message: '请输入姓名' }]} />
        <ProFormText.Password
          name="password"
          label="初始密码"
          rules={[{ required: true, message: '请输入初始密码' }, { min: 8, message: '至少 8 位' }]}
        />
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
    </PageContainer>
  );
}
