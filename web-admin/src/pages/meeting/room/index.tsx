import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDigit,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProFormTimePicker,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Popconfirm, message } from 'antd';
import { useRef, useState } from 'react';
import {
  createRoom,
  pageRooms,
  removeRoom,
  updateRoom,
  type MeetingRoom,
  type RoomSaveReq,
} from '@/api/pm/meeting';
import AuthWrapper from '@/components/AuthWrapper';
import { ROOM_STATUS_OPTIONS, renderTag } from '@/utils/pm';

export default function MeetingRoomPage() {
  const actionRef = useRef<ActionType>();
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<MeetingRoom | null>(null);
  const [formKey, setFormKey] = useState(0);

  const openForm = (record: MeetingRoom | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setOpen(true);
  };

  const columns: ProColumns<MeetingRoom>[] = [
    {
      title: '会议室名称',
      dataIndex: 'name',
      render: (_, record) => <b>{record.name}</b>,
    },
    { title: '楼栋', dataIndex: 'building', width: 110 },
    { title: '楼层', dataIndex: 'floor', width: 90 },
    { title: '容纳人数', dataIndex: 'capacity', hideInSearch: true, width: 100 },
    {
      title: '开放时间',
      hideInSearch: true,
      width: 180,
      render: (_, record) => `${record.openStart ?? '-'} ~ ${record.openEnd ?? '-'}`,
    },
    { title: '设备', dataIndex: 'equipments', hideInSearch: true, ellipsis: true },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      valueType: 'select',
      valueEnum: Object.fromEntries(ROOM_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(ROOM_STATUS_OPTIONS, record.status),
    },
    {
      title: '操作',
      valueType: 'option',
      width: 130,
      fixed: 'right',
      render: (_, record) => [
        <AuthWrapper perm="pm:meeting:room:edit" key="edit">
          <a onClick={() => openForm(record)}>编辑</a>
        </AuthWrapper>,
        <AuthWrapper perm="pm:meeting:room:remove" key="remove">
          <Popconfirm
            title="确定删除该会议室吗？"
            onConfirm={async () => {
              await removeRoom(record.id);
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
      <ProTable<MeetingRoom>
        headerTitle="会议室管理"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1000 }}
        request={async (params) => {
          const result = await pageRooms({
            pageNum: params.current,
            pageSize: params.pageSize,
            name: params.name as string | undefined,
            status: params.status as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:meeting:room:add" key="add">
            <Button type="primary" icon={<PlusOutlined />} onClick={() => openForm(null)}>
              新增会议室
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<RoomSaveReq>
        key={formKey}
        title={editing ? '编辑会议室' : '新增会议室'}
        open={open}
        onOpenChange={setOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : { status: 'ACTIVE', openStart: '08:00:00', openEnd: '20:00:00' }}
        onFinish={async (values) => {
          const payload = { ...values } as RoomSaveReq;
          if (editing) {
            await updateRoom(editing.id, payload);
            message.success('更新成功');
          } else {
            await createRoom(payload);
            message.success('创建成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormText name="name" label="会议室名称" rules={[{ required: true, message: '请输入会议室名称' }]} />
        <ProFormText name="building" label="楼栋" />
        <ProFormText name="floor" label="楼层" />
        <ProFormDigit name="capacity" label="容纳人数" min={1} />
        <ProFormTimePicker
          name="openStart"
          label="开放开始时间"
          fieldProps={{ format: 'HH:mm:ss', style: { width: '100%' } }}
        />
        <ProFormTimePicker
          name="openEnd"
          label="开放结束时间"
          fieldProps={{ format: 'HH:mm:ss', style: { width: '100%' } }}
        />
        <ProFormText name="equipments" label="设备配置" placeholder="如 投影、白板、视频会议" />
        <ProFormSelect
          name="status"
          label="状态"
          options={ROOM_STATUS_OPTIONS.map((o) => ({ label: o.label, value: o.value }))}
        />
        <ProFormTextArea name="description" label="说明" />
      </ModalForm>
    </PageContainer>
  );
}