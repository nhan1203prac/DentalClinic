import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { ConfigProvider } from 'antd'
import viVN from 'antd/locale/vi_VN'
import dayjs from 'dayjs'
import 'dayjs/locale/vi'
import { Provider } from 'react-redux'
import { BrowserRouter } from 'react-router-dom'
import App from './App'
import { restoreSession } from './store/authSlice'
import { store } from './store/store'
import { appTheme } from './theme'
import '@fontsource/be-vietnam-pro/400.css'
import '@fontsource/be-vietnam-pro/500.css'
import '@fontsource/be-vietnam-pro/600.css'
import './index.css'

dayjs.locale('vi')

// File locale của antd là CommonJS nên Vite bọc thêm một lớp; không mở lớp này thì ô ngày/giờ hiện tiếng Anh
const locale = viVN.default ?? viVN

// message.success(...) gọi tĩnh không đọc được theme của ConfigProvider nên khai báo thêm ở đây
ConfigProvider.config({ theme: appTheme })

store.dispatch(restoreSession())

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <ConfigProvider locale={locale} theme={appTheme}>
      <Provider store={store}>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </Provider>
    </ConfigProvider>
  </StrictMode>,
)
