import { useMemo } from 'react'
import { Avatar, Button, Dropdown, Layout, Menu, Space, Tag } from 'antd'
import { HomeOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth'
import { Brand } from '../components/Brand'
import { NotificationBell } from '../components/NotificationBell'
import { AssistantProvider } from '../pages/assistant/AssistantProvider'
import { menuForRole, ROLE_LABELS } from './appMenu'

export function AppLayout() {
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()

  // ProtectedRoute đã đảm bảo user có giá trị
  const role = user.role
  const items = useMemo(
    () => menuForRole(role).map((item) => ({ key: item.path, icon: item.icon, label: <Link to={item.path}>{item.label}</Link> })),
    [role],
  )

  const layout = (
    <Layout style={{ minHeight: '100vh' }}>
      <Layout.Sider breakpoint="lg" collapsedWidth={0} width={232} theme="dark">
        <div style={{ height: 56, display: 'flex', alignItems: 'center', padding: '0 24px' }}>
          <Brand onDark />
        </div>
        <Menu mode="inline" theme="dark" items={items} selectedKeys={[location.pathname]} style={{ padding: '0 8px', borderInlineEnd: 0 }} />
      </Layout.Sider>
      <Layout>
        <Layout.Header style={{ display: 'flex', alignItems: 'center', justifyContent: 'flex-end', borderBottom: '1px solid #e4ded1' }}>
          <Space>
            {role === 'benh_nhan' && <NotificationBell />}
            <Tag bordered={false} style={{ margin: 0 }}>{ROLE_LABELS[role]}</Tag>
            <Dropdown
              menu={{
                items: [
                  { key: 'profile', icon: <UserOutlined />, label: 'Thông tin tài khoản', onClick: () => navigate('/app/tai-khoan') },
                  { key: 'home', icon: <HomeOutlined />, label: 'Trang chủ', onClick: () => navigate('/') },
                  {
                    key: 'logout',
                    icon: <LogoutOutlined />,
                    label: 'Đăng xuất',
                    onClick: async () => {
                      await logout()
                      navigate('/dang-nhap')
                    },
                  },
                ],
              }}
            >
              <Button icon={user.avatarUrl ? <Avatar size={22} src={user.avatarUrl} /> : <UserOutlined />}>{user.username}</Button>
            </Dropdown>
          </Space>
        </Layout.Header>
        {/* chừa chỗ dưới cho nút trợ lý nổi để không che dòng cuối của bảng */}
        <Layout.Content style={{ padding: role === 'benh_nhan' ? 24 : '24px 24px 88px' }}>
          <Outlet />
        </Layout.Content>
      </Layout>
    </Layout>
  )
  // Trợ lý (icon nổi và khung chat) dành cho nhân viên, bác sĩ, chủ phòng khám (BR-60)
  return role === 'benh_nhan' ? layout : <AssistantProvider>{layout}</AssistantProvider>
}
