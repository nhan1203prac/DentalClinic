import { useEffect, useState } from 'react'
import { Alert, Avatar, Button, DatePicker, Form, Select, Space, Table, Tag, Typography, message } from 'antd'
import { PlusOutlined, UserOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { useDispatch, useSelector } from 'react-redux'
import { adminApi } from '../../api/adminApi'
import { ApiError } from '../../api/client'
import { AccountFields } from '../../components/AccountFields'
import { AvatarUpload } from '../../components/AvatarUpload'
import { EntityFormModal } from '../../components/EntityFormModal'
import { LockAccountButton } from '../../components/LockAccountButton'
import { fetchStaff } from '../../store/staffSlice'

const WORK_STATUS = [
  { value: 'dang_lam', label: 'Đang làm' },
  { value: 'nghi_viec', label: 'Nghỉ việc' },
]

// Form lưu ngày dạng dayjs, backend nhận yyyy-MM-dd
function toPayload({ hireDate, ...rest }) {
  return { ...rest, hireDate: hireDate ? hireDate.format('YYYY-MM-DD') : null }
}

export function StaffPage() {
  const dispatch = useDispatch()
  const { items, status, error } = useSelector((state) => state.staff)
  // editing: null = đóng, {} = tạo mới, {...} = sửa
  const [editing, setEditing] = useState(null)

  useEffect(() => {
    dispatch(fetchStaff())
  }, [dispatch])

  const reload = () => dispatch(fetchStaff())

  async function handleSubmit(values) {
    if (editing.staffId) {
      await adminApi.updateStaff(editing.staffId, toPayload(values))
      message.success('Đã cập nhật nhân viên')
    } else {
      await adminApi.createStaff(toPayload(values))
      message.success('Đã tạo nhân viên')
    }
    setEditing(null)
    reload()
  }

  function handleFieldError(form, e) {
    if (e instanceof ApiError && e.code === 'USERNAME_ALREADY_EXISTS') {
      form.setFields([{ name: 'username', errors: [e.message] }])
      return true
    }
    if (e instanceof ApiError && e.code === 'EMAIL_ALREADY_EXISTS') {
      form.setFields([{ name: 'email', errors: [e.message] }])
      return true
    }
    if (e instanceof ApiError && e.code === 'INVALID_AVATAR_URL') {
      form.setFields([{ name: 'avatarUrl', errors: [e.message] }])
      return true
    }
    return false
  }

  const columns = [
    { title: '', dataIndex: 'avatarUrl', width: 64, render: (url) => <Avatar src={url} icon={<UserOutlined />} /> },
    // Tên đăng nhập xếp dưới họ tên để bảng đủ rộng, nút Sửa/Khóa không bị đẩy ra ngoài khung
    {
      title: 'Họ tên',
      dataIndex: 'fullName',
      render: (name, row) => (
        <>
          <div>{name}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{row.username}</Typography.Text>
        </>
      ),
    },
    { title: 'Số điện thoại', dataIndex: 'phone' },
    { title: 'Email', dataIndex: 'email', responsive: ['lg'], render: (v) => v ?? '—' },
    { title: 'Ngày vào làm', dataIndex: 'hireDate', responsive: ['lg'], render: (v) => (v ? dayjs(v).format('DD/MM/YYYY') : '—') },
    {
      title: 'Làm việc',
      dataIndex: 'employmentStatus',
      render: (v) => (v === 'dang_lam' ? <Tag color="green">Đang làm</Tag> : <Tag>Nghỉ việc</Tag>),
    },
    {
      title: 'Tài khoản',
      dataIndex: 'accountStatus',
      render: (v) => (v === 'khoa' ? <Tag color="red">Đã khóa</Tag> : <Tag color="blue">Hoạt động</Tag>),
    },
    {
      title: '',
      key: 'actions',
      render: (_, row) => (
        <Space size={0}>
          <Button type="link" onClick={() => setEditing(row)}>Sửa</Button>
          <LockAccountButton accountId={row.accountId} locked={row.accountStatus === 'khoa'} onDone={reload} />
        </Space>
      ),
    },
  ]

  const initialValues = editing?.staffId
    ? { ...editing, hireDate: editing.hireDate ? dayjs(editing.hireDate) : null }
    : { employmentStatus: 'dang_lam' }

  return (
    <>
      <Space style={{ width: '100%', justifyContent: 'space-between', marginBottom: 16 }} wrap>
        <Typography.Title level={2} style={{ margin: 0 }}>Nhân viên</Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setEditing({})}>Thêm nhân viên</Button>
      </Space>
      {error && <Alert type="error" showIcon message={error} style={{ marginBottom: 16 }} />}
      <Table rowKey="staffId" columns={columns} dataSource={items} loading={status === 'idle' || status === 'loading'} pagination={false} scroll={{ x: 'max-content' }} />

      <EntityFormModal
        title={editing?.staffId ? 'Sửa nhân viên' : 'Thêm nhân viên'}
        open={editing !== null}
        initialValues={initialValues}
        onCancel={() => setEditing(null)}
        onSubmit={handleSubmit}
        onFieldError={handleFieldError}
      >
        <Form.Item name="avatarUrl" label="Ảnh đại diện">
          <AvatarUpload />
        </Form.Item>
        <AccountFields creating={!editing?.staffId} />
        <Form.Item name="hireDate" label="Ngày vào làm">
          <DatePicker format="DD/MM/YYYY" style={{ width: '100%' }} />
        </Form.Item>
        {editing?.staffId && (
          <Form.Item name="employmentStatus" label="Trạng thái làm việc" rules={[{ required: true }]}>
            <Select options={WORK_STATUS} />
          </Form.Item>
        )}
      </EntityFormModal>
    </>
  )
}
