import { PlusOutlined, SafetyCertificateOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDigit,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Empty, Modal, Select, Space, Tag, Tree, message } from 'antd';
import type { TreeProps } from 'antd';
import { useMemo, useRef, useState } from 'react';
import {
  DATA_SCOPE_OPTIONS,
  createRole,
  getRole,
  pageRoles,
  removeRoles,
  updateRole,
  type SysRole,
  type SysRoleSave,
} from '@/api/system/role';
import { getMenuTree, type SysMenu } from '@/api/system/menu';
import { getDeptTree, type SysDept } from '@/api/system/dept';
import AuthWrapper from '@/components/AuthWrapper';

interface TreeNode {
  title: string;
  key: number;
  children?: TreeNode[];
}

/** 菜单树 → antd Tree 数据，按钮节点标注权限标识 */
function toMenuTreeData(menus: SysMenu[]): TreeNode[] {
  return menus.map((menu) => ({
    key: menu.menuId,
    title: menu.menuType === 'F' ? `${menu.menuName}（${menu.perms ?? '按钮'}）` : menu.menuName,
    children: menu.children?.length ? toMenuTreeData(menu.children) : undefined,
  }));
}

function toDeptTreeData(depts: SysDept[]): TreeNode[] {
  return depts.map((dept) => ({
    key: dept.deptId,
    title: dept.deptName,
    children: dept.children?.length ? toDeptTreeData(dept.children) : undefined,
  }));
}

/**
 * 叶子节点集合。回显时只传叶子，父节点的全选/半选由 antd 自行推算，
 * 否则传入半选父节点会被渲染成"父选中但子未选"的矛盾状态。
 */
function collectLeafKeys(nodes: TreeNode[], result: number[] = []): number[] {
  nodes.forEach((node) => {
    if (node.children?.length) {
      collectLeafKeys(node.children, result);
    } else {
      result.push(node.key);
    }
  });
  return result;
}

function collectAllKeys(nodes: TreeNode[], result: number[] = []): number[] {
  nodes.forEach((node) => {
    result.push(node.key);
    if (node.children?.length) {
      collectAllKeys(node.children, result);
    }
  });
  return result;
}

/** 弹窗内两栏布局与权限树的样式 */
const styles = `
.role-form-grid {
  display: flex;
  gap: 24px;
  align-items: stretch;
}
.role-form-left {
  flex: 0 0 356px;
  max-width: 356px;
}
.role-form-right {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}
.role-pane-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}
.role-pane-title .anticon {
  margin-right: 6px;
  color: #2563eb;
}
.role-pane-actions {
  display: flex;
  gap: 12px;
  font-size: 12px;
  font-weight: 400;
}
.role-pane-actions a {
  color: #64748b;
}
.role-pane-actions a:hover {
  color: #2563eb;
}
.role-perm-box {
  flex: 1;
  min-height: 392px;
  max-height: 430px;
  padding: 10px 12px;
  overflow: auto;
  background: #fafbfd;
  border: 1px solid #eef2f7;
  border-radius: 10px;
}
.role-perm-box .ant-tree {
  background: transparent;
  font-size: 13px;
}
.role-dept-box {
  max-height: 200px;
  margin-top: 10px;
  padding: 8px 12px;
  overflow: auto;
  background: #fafbfd;
  border: 1px solid #eef2f7;
  border-radius: 10px;
}
.role-auth-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 12px;
  padding: 10px 12px;
  font-size: 12px;
  color: #64748b;
  background: #f6f9ff;
  border: 1px solid #e8f0ff;
  border-radius: 8px;
}
.role-auth-meta .role-key {
  padding: 1px 8px;
  font-size: 12px;
  color: #1a4fd6;
  background: #e8f0ff;
  border-radius: 4px;
}
.role-auth-scope {
  margin-top: 14px;
}
.role-auth-scope .scope-label {
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 600;
  color: #0f172a;
}
@media (max-width: 900px) {
  .role-form-grid { flex-direction: column; }
  .role-form-left { flex: none; max-width: none; }
  .role-perm-box { min-height: 240px; }
}
`;

export default function RoleList() {
  const actionRef = useRef<ActionType>();
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<SysRole | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const [menuTree, setMenuTree] = useState<SysMenu[]>([]);
  const [deptTree, setDeptTree] = useState<SysDept[]>([]);

  /** 编辑弹窗的权限状态 */
  const [checkedMenus, setCheckedMenus] = useState<number[]>([]);
  const [halfMenus, setHalfMenus] = useState<number[]>([]);
  const [checkedDepts, setCheckedDepts] = useState<number[]>([]);
  const [dataScope, setDataScope] = useState<number>(5);

  /** 授权弹窗独立一套状态，避免和编辑弹窗互相污染 */
  const [authOpen, setAuthOpen] = useState(false);
  const [authRole, setAuthRole] = useState<SysRole | null>(null);
  const [authSaving, setAuthSaving] = useState(false);
  const [authChecked, setAuthChecked] = useState<number[]>([]);
  const [authHalf, setAuthHalf] = useState<number[]>([]);
  const [authDepts, setAuthDepts] = useState<number[]>([]);
  const [authScope, setAuthScope] = useState<number>(5);

  const menuTreeData = useMemo(() => toMenuTreeData(menuTree), [menuTree]);
  const deptTreeData = useMemo(() => toDeptTreeData(deptTree), [deptTree]);
  const menuLeafKeys = useMemo(() => new Set(collectLeafKeys(menuTreeData)), [menuTreeData]);
  const deptLeafKeys = useMemo(() => new Set(collectLeafKeys(deptTreeData)), [deptTreeData]);
  const allMenuKeys = useMemo(() => collectAllKeys(menuTreeData), [menuTreeData]);

  /** 每次打开弹窗都重新拉树，避免刚新增的菜单选不到 */
  const loadTrees = async () => {
    const [menus, depts] = await Promise.all([
      getMenuTree().catch(() => [] as SysMenu[]),
      getDeptTree().catch(() => [] as SysDept[]),
    ]);
    setMenuTree(menus);
    setDeptTree(depts);
  };

  const openCreate = async () => {
    setEditing(null);
    setCheckedMenus([]);
    setHalfMenus([]);
    setCheckedDepts([]);
    setDataScope(5);
    setFormOpen(true);
    await loadTrees();
  };

  const openEdit = async (roleId: number) => {
    await loadTrees();
    const detail = await getRole(roleId);
    setEditing(detail);
    setDataScope(detail.dataScope);
    // 只回显叶子，父级状态交给 Tree 推算
    setCheckedMenus((detail.menuIds ?? []).filter((id) => menuLeafKeys.has(id)));
    setCheckedDepts((detail.deptIds ?? []).filter((id) => deptLeafKeys.has(id)));
    setHalfMenus([]);
    setFormOpen(true);
  };

  /** 打开授权弹窗：只带权限信息，不碰角色基础字段 */
  const openAuth = async (roleId: number) => {
    await loadTrees();
    const detail = await getRole(roleId);
    setAuthRole(detail);
    setAuthScope(detail.dataScope);
    setAuthChecked((detail.menuIds ?? []).filter((id) => menuLeafKeys.has(id)));
    setAuthDepts((detail.deptIds ?? []).filter((id) => deptLeafKeys.has(id)));
    setAuthHalf([]);
    setAuthOpen(true);
  };

  const handleMenuCheck: TreeProps['onCheck'] = (checked, info) => {
    const keys = Array.isArray(checked) ? checked : checked.checked;
    setCheckedMenus(keys.map(Number));
    setHalfMenus(((info.halfCheckedKeys ?? []) as (string | number)[]).map(Number));
  };

  const handleDeptCheck: TreeProps['onCheck'] = (checked) => {
    const keys = Array.isArray(checked) ? checked : checked.checked;
    setCheckedDepts(keys.map(Number));
  };

  const handleAuthMenuCheck: TreeProps['onCheck'] = (checked, info) => {
    const keys = Array.isArray(checked) ? checked : checked.checked;
    setAuthChecked(keys.map(Number));
    setAuthHalf(((info.halfCheckedKeys ?? []) as (string | number)[]).map(Number));
  };

  const handleAuthDeptCheck: TreeProps['onCheck'] = (checked) => {
    const keys = Array.isArray(checked) ? checked : checked.checked;
    setAuthDepts(keys.map(Number));
  };

  const handleAuthSave = async () => {
    if (!authRole) {
      return;
    }
    setAuthSaving(true);
    try {
      await updateRole(authRole.roleId, {
        roleName: authRole.roleName,
        roleKey: authRole.roleKey,
        roleSort: authRole.roleSort,
        status: authRole.status,
        remark: authRole.remark,
        dataScope: authScope,
        menuIds: Array.from(new Set([...authChecked, ...authHalf])),
        deptIds: authScope === 2 ? authDepts : [],
      });
      message.success('权限保存成功，相关用户需重新登录生效');
      setAuthOpen(false);
      actionRef.current?.reload();
    } finally {
      setAuthSaving(false);
    }
  };

  const handleRemove = (ids: number[]) => {
    Modal.confirm({
      title: '确认删除',
      content: `确定要删除选中的 ${ids.length} 个角色吗？删除后关联用户将失去该角色权限。`,
      okType: 'danger',
      onOk: async () => {
        await removeRoles(ids);
        message.success('删除成功');
        actionRef.current?.reload();
      },
    });
  };

  const columns: ProColumns<SysRole>[] = [
    { title: '角色名称', dataIndex: 'roleName', width: 160 },
    {
      title: '角色标识',
      dataIndex: 'roleKey',
      width: 160,
      render: (_, record) => <Tag color="blue">{record.roleKey}</Tag>,
    },
    { title: '排序', dataIndex: 'roleSort', width: 80, hideInSearch: true },
    {
      title: '数据范围',
      dataIndex: 'dataScope',
      width: 140,
      hideInSearch: true,
      render: (_, record) => <Tag color="green">{record.dataScopeDesc}</Tag>,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      valueEnum: {
        0: { text: '正常', status: 'Success' },
        1: { text: '停用', status: 'Error' },
      },
    },
    { title: '备注', dataIndex: 'remark', hideInSearch: true, ellipsis: true },
    {
      title: '创建时间',
      dataIndex: 'createTime',
      valueType: 'dateTime',
      width: 170,
      hideInSearch: true,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 190,
      render: (_, record) => [
        <AuthWrapper perm="system:role:edit" key="auth">
          <a onClick={() => openAuth(record.roleId)}>授权</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:role:edit" key="edit">
          <a onClick={() => openEdit(record.roleId)}>修改</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:role:remove" key="remove">
          {record.roleKey === 'admin' ? (
            <span style={{ color: '#bbb' }}>删除</span>
          ) : (
            <a style={{ color: '#ff4d4f' }} onClick={() => handleRemove([record.roleId])}>
              删除
            </a>
          )}
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <style>{styles}</style>

      <ProTable<SysRole>
        headerTitle="角色列表"
        rowKey="roleId"
        actionRef={actionRef}
        columns={columns}
        rowSelection={{}}
        tableAlertRender={({ selectedRowKeys }) => (
          <Space size={16}>
            <span>已选 {selectedRowKeys.length} 项</span>
            <AuthWrapper perm="system:role:remove">
              <a style={{ color: '#ff4d4f' }} onClick={() => handleRemove(selectedRowKeys as number[])}>
                批量删除
              </a>
            </AuthWrapper>
          </Space>
        )}
        request={async (params) => {
          const result = await pageRoles({
            pageNum: params.current,
            pageSize: params.pageSize,
            roleName: params.roleName as string,
            roleKey: params.roleKey as string,
            status: params.status as number,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="system:role:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={openCreate}>
              新增角色
            </Button>
          </AuthWrapper>,
        ]}
      />

      {/* 新增 / 编辑：左侧角色信息，右侧权限信息 */}
      <ModalForm
        key={editing?.roleId ?? 'create'}
        title={editing ? `修改角色 - ${editing.roleName}` : '新增角色'}
        open={formOpen}
        onOpenChange={(open) => {
          setFormOpen(open);
          if (!open) setEditing(null);
        }}
        modalProps={{ width: 920, destroyOnClose: true, maskClosable: false }}
        initialValues={editing ?? { roleSort: 0, dataScope: 5, status: 0 }}
        submitter={{
          submitButtonProps: { loading: submitting },
          searchConfig: { submitText: '保存' },
        }}
        onFinish={async (values) => {
          setSubmitting(true);
          try {
            const payload = {
              ...(values as Record<string, unknown>),
              dataScope,
              // 父级半选也要存，否则生成路由时子菜单会变成孤儿节点
              menuIds: Array.from(new Set([...checkedMenus, ...halfMenus])),
              deptIds: dataScope === 2 ? checkedDepts : [],
            } as SysRoleSave;
            if (editing) {
              await updateRole(editing.roleId, payload);
              message.success('修改成功，相关用户需重新登录生效');
            } else {
              await createRole(payload);
              message.success('新增成功');
            }
            actionRef.current?.reload();
            return true;
          } finally {
            setSubmitting(false);
          }
        }}
      >
        <div className="role-form-grid">
          <div className="role-form-left">
            <div className="role-pane-title">角色信息</div>
            <ProFormText
              name="roleName"
              label="角色名称"
              rules={[{ required: true, message: '请输入角色名称' }, { max: 30 }]}
            />
            <ProFormText
              name="roleKey"
              label="角色标识"
              tooltip="代码里按此标识判断角色，创建后不建议修改"
              rules={[
                { required: true, message: '请输入角色标识' },
                {
                  pattern: /^[a-zA-Z][a-zA-Z0-9_:]*$/,
                  message: '字母开头，只能包含字母、数字、下划线、冒号',
                },
              ]}
            />
            <ProFormDigit name="roleSort" label="排序" min={0} fieldProps={{ precision: 0 }} />
            <ProFormSelect
              name="status"
              label="状态"
              options={[
                { label: '正常', value: 0 },
                { label: '停用', value: 1 },
              ]}
            />
            <ProFormSelect
              name="dataScope"
              label="数据范围"
              options={DATA_SCOPE_OPTIONS}
              tooltip="控制该角色能看到哪些部门的数据"
              fieldProps={{
                onChange: (value) => setDataScope(Number(value)),
              }}
            />
            <ProFormTextArea name="remark" label="备注" fieldProps={{ rows: 2, maxLength: 500 }} />
          </div>

          <div className="role-form-right">
            <div className="role-pane-title">
              <span>
                <SafetyCertificateOutlined />
                权限信息
              </span>
              <span className="role-pane-actions">
                <a onClick={() => { setCheckedMenus(allMenuKeys); setHalfMenus([]); }}>全选</a>
                <a onClick={() => { setCheckedMenus([]); setHalfMenus([]); }}>清空</a>
              </span>
            </div>
            <div className="role-perm-box">
              {menuTreeData.length ? (
                <Tree
                  checkable
                  defaultExpandAll
                  checkedKeys={checkedMenus}
                  treeData={menuTreeData}
                  onCheck={handleMenuCheck}
                />
              ) : (
                <Empty description="暂无菜单数据" image={Empty.PRESENTED_IMAGE_SIMPLE} />
              )}
            </div>

            {dataScope === 2 && (
              <>
                <div className="role-pane-title" style={{ marginTop: 14 }}>
                  <span>可见部门</span>
                  <span className="role-pane-actions">
                    <a onClick={() => setCheckedDepts(collectAllKeys(deptTreeData))}>全选</a>
                    <a onClick={() => setCheckedDepts([])}>清空</a>
                  </span>
                </div>
                <div className="role-dept-box">
                  <Tree
                    checkable
                    defaultExpandAll
                    checkedKeys={checkedDepts}
                    treeData={deptTreeData}
                    onCheck={handleDeptCheck}
                  />
                </div>
              </>
            )}
          </div>
        </div>
      </ModalForm>

      {/* 授权：只改权限，不动角色基础信息 */}
      <Modal
        title={authRole ? `分配权限 - ${authRole.roleName}` : '分配权限'}
        open={authOpen}
        width={620}
        okText="保存"
        cancelText="取消"
        confirmLoading={authSaving}
        onCancel={() => setAuthOpen(false)}
        onOk={handleAuthSave}
        destroyOnClose
      >
        <div className="role-auth-meta">
          <span className="role-key">{authRole?.roleKey}</span>
          <span>调整后相关用户需重新登录才会生效</span>
        </div>

        <div className="role-pane-title">
          <span>
            <SafetyCertificateOutlined />
            菜单与按钮
          </span>
          <span className="role-pane-actions">
            <a onClick={() => { setAuthChecked(allMenuKeys); setAuthHalf([]); }}>全选</a>
            <a onClick={() => { setAuthChecked([]); setAuthHalf([]); }}>清空</a>
          </span>
        </div>
        <div className="role-perm-box" style={{ maxHeight: 380 }}>
          {menuTreeData.length ? (
            <Tree
              checkable
              defaultExpandAll
              checkedKeys={authChecked}
              treeData={menuTreeData}
              onCheck={handleAuthMenuCheck}
            />
          ) : (
            <Empty description="暂无菜单数据" image={Empty.PRESENTED_IMAGE_SIMPLE} />
          )}
        </div>

        <div className="role-auth-scope">
          <div className="scope-label">数据范围</div>
          <Select
            style={{ width: '100%' }}
            value={authScope}
            options={DATA_SCOPE_OPTIONS}
            onChange={(value) => setAuthScope(value)}
          />
          {authScope === 2 && (
            <>
              <div className="role-pane-title" style={{ marginTop: 14 }}>
                <span>可见部门</span>
                <span className="role-pane-actions">
                  <a onClick={() => setAuthDepts(collectAllKeys(deptTreeData))}>全选</a>
                  <a onClick={() => setAuthDepts([])}>清空</a>
                </span>
              </div>
              <div className="role-dept-box">
                <Tree
                  checkable
                  defaultExpandAll
                  checkedKeys={authDepts}
                  treeData={deptTreeData}
                  onCheck={handleAuthDeptCheck}
                />
              </div>
            </>
          )}
        </div>
      </Modal>
    </PageContainer>
  );
}
