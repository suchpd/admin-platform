import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDigit,
  ProFormSelect,
  ProFormText,
  ProFormTreeSelect,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Modal, Tag, message } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import { useRef } from 'react';
import {
  MENU_TYPE_OPTIONS,
  createMenu,
  getMenuTree,
  removeMenu,
  updateMenu,
  type SysMenu,
} from '@/api/system/menu';
import { getRouters } from '@/api/auth';
import { useUserStore } from '@/store/user';
import AuthWrapper from '@/components/AuthWrapper';

const TYPE_COLOR: Record<string, string> = {
  M: 'blue',
  C: 'green',
  F: 'orange',
};

const TYPE_TEXT: Record<string, string> = {
  M: '目录',
  C: '菜单',
  F: '按钮',
};

export default function MenuList() {
  const actionRef = useRef<ActionType>();
  const [tree, setTree] = useState<SysMenu[]>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<SysMenu | null>(null);
  const [parentPreset, setParentPreset] = useState<number>(0);
  const setRouters = useUserStore((state) => state.setRouters);

  const loadTree = async () => {
    const data = await getMenuTree();
    setTree(data);
  };

  /** 菜单变动后重新拉取当前用户路由，侧边栏立即同步，不用重新登录 */
  const refreshRouters = async () => {
    const list = await getRouters().catch(() => null);
    if (list) {
      setRouters(list);
    }
  };

  useEffect(() => {
    loadTree().catch(() => undefined);
  }, []);

  /** 引用稳定，只在 tree 真正变化时让 ProTable 重新请求 */
  const tableParams = useMemo(() => ({ tree }), [tree]);

  const openCreate = (parentId = 0) => {
    setEditing(null);
    setParentPreset(parentId);
    setFormOpen(true);
  };

  const openEdit = (record: SysMenu) => {
    setEditing(record);
    setParentPreset(record.parentId);
    setFormOpen(true);
  };

  const handleRemove = (record: SysMenu) => {
    Modal.confirm({
      title: '确认删除',
      content: `确定删除「${record.menuName}」吗？存在子菜单或已分配给角色时会被拒绝。`,
      okType: 'danger',
      onOk: async () => {
        await removeMenu(record.menuId);
        message.success('删除成功');
        await loadTree();
        await refreshRouters();
        actionRef.current?.reload();
      },
    });
  };

  /** 上级菜单可选项：根节点 + 全量菜单，按钮不应作为父级 */
  const parentTreeData = [
    {
      menuId: 0,
      menuName: '主目录',
      children: tree.filter((node) => node.menuType !== 'F'),
    },
  ];

  const columns: ProColumns<SysMenu>[] = [
    { title: '菜单名称', dataIndex: 'menuName', width: 200 },
    {
      title: '类型',
      dataIndex: 'menuType',
      width: 90,
      render: (_, record) => (
        <Tag color={TYPE_COLOR[record.menuType]}>{TYPE_TEXT[record.menuType]}</Tag>
      ),
    },
    { title: '路由地址', dataIndex: 'path', width: 160 },
    { title: '组件路径', dataIndex: 'component', width: 200 },
    {
      title: '权限标识',
      dataIndex: 'perms',
      width: 180,
      render: (_, record) => (record.perms ? <Tag>{record.perms}</Tag> : '-'),
    },
    { title: '排序', dataIndex: 'orderNum', width: 70 },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (_, record) =>
        record.status === 0 ? <Tag color="success">正常</Tag> : <Tag color="error">停用</Tag>,
    },
    {
      title: '操作',
      valueType: 'option',
      width: 200,
      render: (_, record) => [
        record.menuType !== 'F' && (
          <AuthWrapper perm="system:menu:add" key="addChild">
            <a onClick={() => openCreate(record.menuId)}>新增子项</a>
          </AuthWrapper>
        ),
        <AuthWrapper perm="system:menu:edit" key="edit">
          <a onClick={() => openEdit(record)}>修改</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:menu:remove" key="remove">
          <a style={{ color: '#ff4d4f' }} onClick={() => handleRemove(record)}>
            删除
          </a>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<SysMenu>
        headerTitle="菜单列表"
        rowKey="menuId"
        actionRef={actionRef}
        columns={columns}
        pagination={false}
        search={false}
        /* tree 变化时触发重新请求；否则首次挂载拿到的是空数组，接口回来后表格不会刷新 */
        params={tableParams}
        request={async () => ({ data: tree, success: true })}
        toolBarRender={() => [
          <AuthWrapper perm="system:menu:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate(0)}>
              新增菜单
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm
        key={editing?.menuId ?? `create-${parentPreset}`}
        title={editing ? `修改菜单 - ${editing.menuName}` : '新增菜单'}
        open={formOpen}
        onOpenChange={(open) => {
          setFormOpen(open);
          if (!open) setEditing(null);
        }}
        modalProps={{ width: 640, destroyOnClose: true }}
        initialValues={editing ?? { parentId: parentPreset, menuType: 'C', orderNum: 0, visible: 0, status: 0 }}
        onFinish={async (values) => {
          if (editing) {
            await updateMenu(editing.menuId, values as never);
            message.success('修改成功');
          } else {
            await createMenu(values as never);
            message.success('新增成功');
          }
          await loadTree();
          await refreshRouters();
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormTreeSelect
          name="parentId"
          label="上级菜单"
          fieldProps={{
            treeData: parentTreeData,
            fieldNames: { label: 'menuName', value: 'menuId', children: 'children' },
            treeDefaultExpandAll: true,
            allowClear: true,
          }}
          rules={[{ required: true, message: '请选择上级菜单' }]}
        />
        <ProFormText
          name="menuName"
          label="菜单名称"
          rules={[{ required: true, message: '请输入菜单名称' }, { max: 50 }]}
        />
        <ProFormSelect
          name="menuType"
          label="类型"
          options={MENU_TYPE_OPTIONS}
          rules={[{ required: true, message: '请选择类型' }]}
          tooltip="目录 M 只做导航；菜单 C 对应一个页面；按钮 F 只提供权限标识"
        />
        <ProFormText
          name="path"
          label="路由地址"
          tooltip="如 /system/role，目录与菜单必填"
          rules={[{ max: 200 }]}
        />
        <ProFormText
          name="component"
          label="组件路径"
          tooltip="如 system/role/index，对应前端 pages 下的文件"
          rules={[{ max: 255 }]}
        />
        <ProFormText
          name="perms"
          label="权限标识"
          tooltip="如 system:role:add，后端 @PreAuthorize 与前端按钮鉴权都用它"
          rules={[{ max: 100 }]}
        />
        <ProFormText name="icon" label="图标" tooltip="antd 图标名，如 TeamOutlined" />
        <ProFormDigit name="orderNum" label="排序" min={0} fieldProps={{ precision: 0 }} />
        <ProFormSelect
          name="visible"
          label="显示状态"
          options={[
            { label: '显示', value: 0 },
            { label: '隐藏', value: 1 },
          ]}
        />
        <ProFormSelect
          name="status"
          label="状态"
          options={[
            { label: '正常', value: 0 },
            { label: '停用', value: 1 },
          ]}
        />
      </ModalForm>
    </PageContainer>
  );
}
