import { Avatar, Button, Dropdown, Layout, Menu, Space } from 'antd'
import { LogoutOutlined, UserOutlined } from '@ant-design/icons'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { Brand } from '../components/Brand'
import { ROLE_LABELS } from './appMenu'

const NAV_ITEMS = [
  { key: '/', label: <Link to="/">Trang chủ</Link> },
  { key: '/bac-si', label: <Link to="/bac-si">Bác sĩ</Link> },
  { key: '/dich-vu', label: <Link to="/dich-vu">Dịch vụ và bảng giá</Link> },
  { key: '/phong-kham', label: <Link to="/phong-kham">Thông tin phòng khám</Link> },
]

export function PublicLayout() {
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()

  // /bac-si/3 vẫn sáng mục "Bác sĩ"
  const selectedKey = NAV_ITEMS.map((item) => item.key)
    .filter((key) => (key === '/' ? location.pathname === '/' : location.pathname.startsWith(key)))
    .at(-1)

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Layout.Header style={{ borderBottom: '1px solid #e4ded1', padding: 0 }}>
        {/* cùng khung rộng 1200 với nội dung và chân trang để logo, nội dung, chân trang thẳng một lề trái */}
        <div style={{ display: 'flex', alignItems: 'center', gap: 16, maxWidth: 1200, margin: '0 auto', padding: '0 16px', height: '100%' }}>
          <Link to="/"><Brand /></Link>
          <Menu
            mode="horizontal"
            items={NAV_ITEMS}
            selectedKeys={selectedKey ? [selectedKey] : []}
            style={{ flex: 1, minWidth: 0, borderBottom: 'none' }}
          />
          {user ? (
            <Dropdown
              menu={{
                items: [
                  { key: 'app', icon: <UserOutlined />, label: 'Vào hệ thống', onClick: () => navigate('/app') },
                  {
                    key: 'logout',
                    icon: <LogoutOutlined />,
                    label: 'Đăng xuất',
                    onClick: async () => {
                      await logout()
                      navigate('/')
                    },
                  },
                ],
              }}
            >
              <Button icon={user.avatarUrl ? <Avatar size={22} src={user.avatarUrl} /> : <UserOutlined />}>{user.username} ({ROLE_LABELS[user.role]})</Button>
            </Dropdown>
          ) : (
            <Space>
              <Link to="/dang-nhap"><Button>Đăng nhập</Button></Link>
              <Link to="/dang-ky"><Button type="primary">Đăng ký</Button></Link>
            </Space>
          )}
        </div>
      </Layout.Header>
      <Layout.Content style={{ padding: '24px 16px', maxWidth: 1200, width: '100%', margin: '0 auto' }}>
        <Outlet />
      </Layout.Content>
      <Layout.Footer style={{ background: 'transparent', color: '#6b7672', fontSize: 13, maxWidth: 1200, width: '100%', margin: '0 auto', padding: '24px 16px' }}>Phòng khám nha khoa · Đồ án tốt nghiệp</Layout.Footer>
    </Layout>
  )
}
