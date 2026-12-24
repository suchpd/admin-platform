import { PlusOutlined } from '@ant-design/icons';
import {
  ModalForm,
  PageContainer,
  ProFormDateTimePicker,
  ProFormSelect,
  ProFormText,
  ProFormTextArea,
  ProTable,
  type ActionType,
  type ProColumns,
} from '@ant-design/pro-components';
import { Button, Popconfirm, message } from 'antd';
import { useEffect, useRef, useState } from 'react';
import {
  activeRooms,
  cancelReservation,
  createReservation,
  pageReservations,
  RESERVATION_STATUS_MAP,
  updateReservation,
  type MeetingReservation,
  type ReservationSaveReq,
} from '@/api/pm/meeting';
import AuthWrapper from '@/components/AuthWrapper';
import { RESERVATION_STATUS_OPTIONS, renderTag } from '@/utils/pm';

const toIso = (value?: string) => (value ? value.replace(' ', 'T') : undefined);

export default function ReservationPage() {
  const actionRef = useRef<ActionType>();
  const [rooms, setRooms] = useState<Array<{ label: string; value: number }>>([]);
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState<MeetingReservation | null>(null);
  const [formKey, setFormKey] = useState(0);

  const loadRooms = () => {
    activeRooms()
      .then((list) => setRooms((list ?? []).map((r) => ({ label: `${r.name}（${r.building ?? ''}${r.floor ?? ''}）`, value: r.id }))))
      .catch(() => undefined);
  };

  useEffect(() => {
    loadRooms();
  }, []);

  const openForm = (record: MeetingReservation | null) => {
    setEditing(record);
    setFormKey((k) => k + 1);
    setFormOpen(true);
  };

  const columns: ProColumns<MeetingReservation>[] = [
    {
      title: '会议主题',
      dataIndex: 'subject',
      ellipsis: true,
      render: (_, record) => <b>{record.subject}</b>,
    },
    {
      title: '会议室',
      dataIndex: 'roomId',
      width: 160,
      valueType: 'select',
      valueEnum: Object.fromEntries(rooms.map((r) => [r.value, { text: r.label }])),
      render: (_, record) => record.roomName ?? rooms.find((r) => r.value === record.roomId)?.label ?? '-',
    },
    { title: '预约人', dataIndex: 'userName', hideInSearch: true, width: 100, render: (_, record) => record.userName ?? '-' },
    {
      title: '开始时间',
      dataIndex: 'startTime',
      hideInSearch: true,
      width: 170,
      render: (_, record) => record.startTime?.replace('T', ' ').slice(0, 16) ?? '-',
    },
    {
      title: '结束时间',
      dataIndex: 'endTime',
      hideInSearch: true,
      width: 170,
      render: (_, record) => record.endTime?.replace('T', ' ').slice(0, 16) ?? '-',
    },
    { title: '关键字', dataIndex: 'keyword', hideInTable: true },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      valueType: 'select',
      valueEnum: Object.fromEntries(RESERVATION_STATUS_OPTIONS.map((o) => [o.value, { text: o.label }])),
      render: (_, record) => renderTag(RESERVATION_STATUS_OPTIONS, record.status),
    },
    { title: '备注', dataIndex: 'remark', hideInSearch: true, ellipsis: true },
    {
      title: '操作',
      valueType: 'option',
      width: 140,
      fixed: 'right',
      render: (_, record) => [
        record.status === 'CONFIRMED' || record.status === 'IN_PROGRESS' ? (
          <AuthWrapper perm="pm:meeting:reservation:edit" key="edit">
            <a onClick={() => openForm(record)}>修改</a>
          </AuthWrapper>
        ) : null,
        record.status === 'CONFIRMED' || record.status === 'IN_PROGRESS' ? (
          <AuthWrapper perm="pm:meeting:reservation:cancel" key="cancel">
            <Popconfirm
              title="确定取消该预约吗？"
              onConfirm={async () => {
                await cancelReservation(record.id);
                message.success('已取消预约');
                actionRef.current?.reload();
              }}
            >
              <a style={{ color: '#dc2626' }}>取消</a>
            </Popconfirm>
          </AuthWrapper>
        ) : null,
      ],
    },
  ];

  return (
    <PageContainer>
      <ProTable<MeetingReservation>
        headerTitle="会议室预约"
        rowKey="id"
        actionRef={actionRef}
        columns={columns}
        scroll={{ x: 1200 }}
        request={async (params) => {
          const result = await pageReservations({
            pageNum: params.current,
            pageSize: params.pageSize,
            roomId: params.roomId ? Number(params.roomId) : undefined,
            status: params.status as string | undefined,
            keyword: params.keyword as string | undefined,
          });
          return { data: result.rows, total: result.total, success: true };
        }}
        toolBarRender={() => [
          <AuthWrapper perm="pm:meeting:reservation:add" key="add">
            <Button
              type="primary"
              icon={<PlusOutlined />}
              onClick={() => {
                loadRooms();
                openForm(null);
              }}
            >
              新建预约
            </Button>
          </AuthWrapper>,
        ]}
      />

      <ModalForm<ReservationSaveReq>
        key={formKey}
        title={editing ? '修改预约' : '新建预约'}
        open={formOpen}
        onOpenChange={setFormOpen}
        modalProps={{ destroyOnClose: true }}
        initialValues={editing ? { ...editing } : {}}
        onFinish={async (values) => {
          const payload = {
            ...values,
            roomId: Number(values.roomId),
            startTime: toIso(values.startTime) as string,
            endTime: toIso(values.endTime) as string,
          } as ReservationSaveReq;
          if (editing) {
            await updateReservation(editing.id, payload);
            message.success('修改成功');
          } else {
            await createReservation(payload);
            message.success('预约成功');
          }
          actionRef.current?.reload();
          return true;
        }}
      >
        <ProFormSelect
          name="roomId"
          label="会议室"
          rules={[{ required: true, message: '请选择会议室' }]}
          options={rooms}
          showSearch
          placeholder="请选择可用会议室"
        />
        <ProFormDateTimePicker
          name="startTime"
          label="开始时间"
          rules={[{ required: true, message: '请选择开始时间' }]}
          fieldProps={{ style: { width: '100%' }, format: 'YYYY-MM-DD HH:mm' }}
        />
        <ProFormDateTimePicker
          name="endTime"
          label="结束时间"
          rules={[{ required: true, message: '请选择结束时间' }]}
          fieldProps={{ style: { width: '100%' }, format: 'YYYY-MM-DD HH:mm' }}
        />
        <ProFormText name="subject" label="会议主题" rules={[{ required: true, message: '请输入会议主题' }]} />
        <ProFormText name="attendees" label="参会人员" placeholder="多人用逗号分隔" />
        <ProFormTextArea name="remark" label="备注" />
      </ModalForm>
    </PageContainer>
  );
}