import { useCallback, useEffect, useMemo, useState } from 'react'
import { Alert, Button, Form, Input, Modal, Popconfirm, Select, Space, Table, Tag, Tooltip, Typography, Upload, message } from 'antd'
import { DeleteOutlined, FileWordOutlined, FilePdfOutlined, SyncOutlined, UploadOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { documentApi } from '../../api/assistantApi'
import { useAuth } from '../../auth/useAuth'
import { DOCUMENT_TYPES, documentTypeInfo, manageableTypes, openDocumentFile } from '../../utils/documents'

const ACCEPT = '.pdf,.docx'

// Quản lý tài liệu cho trợ lý: tải lên, thay file, xóa (requirements 4.2); bác sĩ chỉ xem
export function DocumentPage() {
  const { user } = useAuth()
  const types = manageableTypes(user.role)
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [typeFilter, setTypeFilter] = useState()
  const [keyword, setKeyword] = useState('')
  // editing: null = đóng, {} = tải lên mới, {...} = thay file của tài liệu đó
  const [editing, setEditing] = useState(null)

  const load = useCallback(async () => {
    setLoading(true)
    try {
      setItems(await documentApi.list())
      setError(null)
    } catch (e) {
      setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    documentApi
      .list()
      .then(setItems)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [])

  async function handleDelete(row) {
    try {
      await documentApi.remove(row.documentId)
      message.success('Đã xóa tài liệu khỏi tra cứu')
      load()
    } catch (e) {
      message.error(e.message)
    }
  }

  const visible = useMemo(() => {
    const text = keyword.trim().toLowerCase()
    return items.filter(
      (d) => (!typeFilter || d.documentType === typeFilter) && (!text || d.documentName.toLowerCase().includes(text)),
    )
  }, [items, typeFilter, keyword])

  const canManage = (row) => types.some((t) => t.value === row.documentType)

  const columns = [
    {
      title: 'Tài liệu',
      dataIndex: 'documentName',
      render: (name, row) => (
        <Space align="start">
          {row.fileType === 'pdf' ? <FilePdfOutlined style={{ color: '#d4380d' }} /> : <FileWordOutlined style={{ color: '#0f6b5f' }} />}
          <div>
            <Typography.Link onClick={() => openDocumentFile(row.documentId, row.documentName)}>{name}</Typography.Link>
            <div>
              <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                Tải lên bởi {row.uploadedBy}
              </Typography.Text>
            </div>
          </div>
        </Space>
      ),
    },
    {
      title: 'Loại',
      dataIndex: 'documentType',
      render: (type) => {
        const info = documentTypeInfo(type)
        return <Tag color={info.color}>{info.label}</Tag>
      },
    },
    {
      title: 'Số đoạn',
      dataIndex: 'chunkCount',
      align: 'right',
      responsive: ['md'],
      render: (count) =>
        count == null ? (
          <Tooltip title="Kho tài liệu của trợ lý chưa sẵn sàng">—</Tooltip>
        ) : count === 0 ? (
          <Tooltip title="Đã gỡ khỏi tra cứu, giữ lại vì đã được trích dẫn">
            <Tag>Đã gỡ</Tag>
          </Tooltip>
        ) : (
          count
        ),
    },
    {
      title: 'Cập nhật',
      dataIndex: 'updatedAt',
      responsive: ['sm'],
      render: (v, row) => dayjs(v ?? row.createdAt).format('DD/MM/YYYY HH:mm'),
    },
    ...(types.length
      ? [
          {
            title: '',
            key: 'actions',
            align: 'right',
            render: (_, row) =>
              canManage(row) && (
                <Space size={0}>
                  <Tooltip title="Tải file mới thay thế">
                    <Button type="text" icon={<SyncOutlined />} onClick={() => setEditing(row)} />
                  </Tooltip>
                  <Popconfirm
                    title="Xóa tài liệu này?"
                    description="Trợ lý sẽ không tra cứu được tài liệu này nữa."
                    okText="Xóa"
                    cancelText="Không"
                    okButtonProps={{ danger: true }}
                    onConfirm={() => handleDelete(row)}
                  >
                    <Button type="text" danger icon={<DeleteOutlined />} />
                  </Popconfirm>
                </Space>
              ),
          },
        ]
      : []),
  ]

  return (
    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
      <Space style={{ width: '100%', justifyContent: 'space-between' }} wrap>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Tài liệu nội bộ
        </Typography.Title>
        {types.length > 0 && (
          <Button type="primary" icon={<UploadOutlined />} onClick={() => setEditing({})}>
            Tải lên tài liệu
          </Button>
        )}
      </Space>
      <Typography.Text type="secondary">
        Trợ lý chỉ trả lời dựa trên các tài liệu này. Nhận file PDF (dạng chữ, không phải ảnh scan) hoặc DOCX, tối đa 20MB.
      </Typography.Text>
      {error && <Alert type="error" showIcon message={error} />}
      <Space wrap>
        <Input.Search allowClear placeholder="Tìm theo tên" onChange={(e) => setKeyword(e.target.value)} style={{ width: 240 }} />
        <Select
          allowClear
          placeholder="Tất cả loại"
          style={{ width: 200 }}
          value={typeFilter}
          onChange={setTypeFilter}
          options={DOCUMENT_TYPES.filter((t) => items.some((d) => d.documentType === t.value))}
        />
      </Space>
      <Table rowKey="documentId" loading={loading} columns={columns} dataSource={visible} pagination={{ pageSize: 10, hideOnSinglePage: true }} />
      {editing && (
        <UploadModal
          target={editing.documentId ? editing : null}
          types={types}
          onClose={() => setEditing(null)}
          onDone={() => {
            setEditing(null)
            load()
          }}
        />
      )}
    </Space>
  )
}

// Tải lên mới hoặc thay file; đọc chữ và tạo embedding mất vài giây nên khóa nút trong lúc chờ
function UploadModal({ target, types, onClose, onDone }) {
  const [form] = Form.useForm()
  const [files, setFiles] = useState([])
  const [saving, setSaving] = useState(false)

  async function handleOk() {
    const values = await form.validateFields()
    if (!files.length) {
      message.warning('Vui lòng chọn file')
      return
    }
    setSaving(true)
    try {
      const result = target
        ? await documentApi.replace(target.documentId, files[0], values.name)
        : await documentApi.upload(files[0], values.type, values.name)
      message.success(`Đã nạp "${result.documentName}" (${result.chunkCount} đoạn)`)
      onDone()
    } catch (e) {
      message.error(e.message)
    } finally {
      setSaving(false)
    }
  }

  function beforeUpload(file) {
    if (!/\.(pdf|docx)$/i.test(file.name)) {
      message.error('Chỉ nhận file PDF hoặc DOCX')
      return Upload.LIST_IGNORE
    }
    setFiles([file])
    if (!target && !form.getFieldValue('name')) {
      form.setFieldValue('name', file.name.replace(/\.(pdf|docx)$/i, ''))
    }
    return false
  }

  return (
    <Modal
      open
      title={target ? `Thay file: ${target.documentName}` : 'Tải lên tài liệu'}
      okText={saving ? 'Đang nạp tài liệu...' : target ? 'Thay file' : 'Tải lên'}
      cancelText="Hủy"
      onOk={handleOk}
      onCancel={saving ? undefined : onClose}
      confirmLoading={saving}
      closable={!saving}
      maskClosable={false}
      destroyOnClose
    >
      <Form form={form} layout="vertical" name="document" initialValues={{ name: target?.documentName }}>
        <Form.Item label="File">
          <Upload accept={ACCEPT} maxCount={1} beforeUpload={beforeUpload} fileList={files} onRemove={() => setFiles([])}>
            <Button icon={<UploadOutlined />}>Chọn file PDF hoặc DOCX</Button>
          </Upload>
        </Form.Item>
        <Form.Item name="name" label="Tên tài liệu" rules={[{ max: 200, message: 'Tối đa 200 ký tự' }]}>
          <Input placeholder="Để trống thì lấy tên file" />
        </Form.Item>
        {!target && (
          <Form.Item name="type" label="Loại tài liệu" rules={[{ required: true, message: 'Vui lòng chọn loại tài liệu' }]}>
            <Select placeholder="Chọn loại" options={types} />
          </Form.Item>
        )}
        {target && (
          <Typography.Text type="secondary">
            Nội dung cũ trong kho tra cứu sẽ được thay bằng nội dung file mới.
          </Typography.Text>
        )}
      </Form>
    </Modal>
  )
}
