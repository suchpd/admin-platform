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
import { Button, Empty, Modal, Tag, message } from 'antd';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  createDept,
  getDeptTreeAll,
  removeDept,
  updateDept,
  type SysDept,
  type SysDeptSave,
} from '@/api/system/dept';
import AuthWrapper from '@/components/AuthWrapper';

/** 父级选择项，过滤掉自己及自己的子孙，避免形成环 */
function toParentOptions(depts: SysDept[], selfId?: number): SysDept[] {
  return depts
    .filter((dept) => dept.deptId !== selfId)
    .map((dept) => ({
      ...dept,
      children: dept.children?.length ? toParentOptions(dept.children, selfId) : undefined,
    }));
}

export default function DeptList() {
  const actionRef = useRef<ActionType>();
  const [tree, setTree] = useState<SysDept[]>([]);
  const [loading, setLoading] = useState(false);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<SysDept | null>(null);
  const [parentPreset, setParentPreset] = useState<number>(0);
  const [submitting, setSubmitting] = useState(false);

  const loadTree = useCallback(async () => {
    setLoading(true);
    try {
      const data = await getDeptTreeAll();
      setTree(data);
    } catch {
      // 拦截器已提示，这里只需保证表格不被卡住
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadTree();
  }, [loadTree]);

  const tableParams = useMemo(() => ({ tree }), [tree]);

  const parentTreeData = useMemo(
    () => [
      {
        deptId: 0,
        deptName: '顶级部门',
        children: toParentOptions(tree, editing?.deptId),
      },
    ],
    [tree, editing?.deptId],
  );

  const openCreate = (parentId = 0) => {
    setEditing(null);
    setParentPreset(parentId);
    setFormOpen(true);
  };

  const openEdit = (record: SysDept) => {
    setEditing(record);
    setParentPreset(record.parentId);
    setFormOpen(true);
  };

  const handleRemove = (record: SysDept) => {
    Modal.confirm({
      title: '确认删除',
      content: `确定删除「${record.deptName}」吗？存在下级部门或该部门下还有用户时会被拒绝。`,
      okType: 'danger',
      onOk: async () => {
        await removeDept(record.deptId);
        message.success('删除成功');
        await loadTree();
      },
    });
  };

  const columns: ProColumns<SysDept>[] = [
    { title: '部门名称', dataIndex: 'deptName', width: 220 },
    {
      title: '部门编码',
      dataIndex: 'deptCode',
      width: 140,
      render: (_, record) => record.deptCode || '-',
    },
    {
      title: '负责人',
      dataIndex: 'leader',
      width: 110,
      render: (_, record) => record.leader || '-',
    },
    {
      title: '联系电话',
      dataIndex: 'phone',
      width: 130,
      render: (_, record) => record.phone || '-',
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
      title: '创建时间',
      dataIndex: 'createTime',
      valueType: 'dateTime',
      width: 170,
      render: (_, record) => record.createTime || '-',
    },
    {
      title: '操作',
      valueType: 'option',
      width: 180,
      render: (_, record) => [
        <AuthWrapper perm="system:dept:add" key="addChild">
          <a onClick={() => openCreate(record.deptId)}>新增下级</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:dept:edit" key="edit">
          <a onClick={() => openEdit(record)}>修改</a>
        </AuthWrapper>,
        <AuthWrapper perm="system:dept:remove" key="remove">
          <a style={{ color: '#ff4d4f' }} onClick={() => handleRemove(record)}>
            删除
          </a>
        </AuthWrapper>,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<SysDept>
        headerTitle="组织架构"
        rowKey="deptId"
        actionRef={actionRef}
        columns={columns}
        loading={loading}
        pagination={false}
        search={false}
        /* tree 变化后要重新请求，否则首次挂载拿到的是空数组 */
        params={tableParams}
        request={async () => ({ data: tree, success: true })}
        expandable={{ defaultExpandAllRows: true }}
        locale={{ emptyText: <Empty description="暂无部门数据" image={Empty.PRESENTED_IMAGE_SIMPLE} /> }}
        toolBarRender={() => [
          <AuthWrapper perm="system:dept:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openCreate(0)}>
              新增部门
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<SysDeptSave>
        key={editing?.deptId ?? `create-${parentPreset}`}
        title={editing ? `修改部门 - ${editing.deptName}` : '新增部门'}
        open={formOpen}
        onOpenChange={(open) => {
          setFormOpen(open);
          if (!open) {
            setEditing(null);
          }
        }}
        modalProps={{ width: 620, destroyOnClose: true, maskClosable: false }}
        initialValues={
          editing ?? { parentId: parentPreset, orderNum: 0, status: 0 }
        }
        submitter={{
          submitButtonProps: { loading: submitting },
          searchConfig: { submitText: '保存' },
        }}
        onFinish={async (values) => {
          setSubmitting(true);
          try {
            if (editing) {
              await updateDept(editing.deptId, values);
              message.success('修改成功');
            } else {
              await createDept(values);
              message.success('新增成功');
            }
            await loadTree();
            actionRef.current?.reload();
            return true;
          } finally {
            setSubmitting(false);
          }
        }}
      >
        <ProFormTreeSelect
          name="parentId"
          label="上级部门"
          fieldProps={{
            treeData: parentTreeData,
            fieldNames: { label: 'deptName', value: 'deptId', children: 'children' },
            treeDefaultExpandAll: true,
            showSearch: true,
            treeNodeFilterProp: 'deptName',
          }}
          rules={[{ required: true, message: '请选择上级部门' }]}
        />
        <ProFormText
          name="deptName"
          label="部门名称"
          rules={[{ required: true, message: '请输入部门名称' }, { max: 50 }]}
        />
        <ProFormText
          name="deptCode"
          label="部门编码"
          tooltip="全局唯一，可留空；用于对外系统对接时的稳定标识"
          rules={[{ max: 64 }]}
        />
        <ProFormDigit name="orderNum" label="排序" min={0} fieldProps={{ precision: 0 }} />
        <ProFormText name="leader" label="负责人" rules={[{ max: 30 }]} />
        <ProFormText name="phone" label="联系电话" rules={[{ max: 20 }]} />
        <ProFormText
          name="email"
          label="邮箱"
          rules={[{ max: 64 }, { type: 'email', message: '邮箱格式不正确' }]}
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
