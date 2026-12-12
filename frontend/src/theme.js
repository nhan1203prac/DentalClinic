// Bảng màu và kiểu chữ chung của ứng dụng: xanh lục đậm làm màu chính, nền ấm thay cho xám lạnh mặc định của Ant Design
export const COLORS = {
  primary: '#0f6b5f',
  ink: '#1c2b29',
  paper: '#f6f3ec',
  line: '#e4ded1',
}

export const appTheme = {
  token: {
    colorPrimary: COLORS.primary,
    colorInfo: COLORS.primary,
    colorLink: COLORS.primary,
    colorTextBase: COLORS.ink,
    colorBgLayout: COLORS.paper,
    colorBorderSecondary: COLORS.line,
    colorBorder: '#d6cfbf',
    borderRadius: 4,
    fontFamily: "'Be Vietnam Pro', 'Segoe UI', Arial, sans-serif",
    fontSize: 14,
    fontSizeHeading1: 28,
    fontSizeHeading2: 24,
    fontSizeHeading3: 20,
    fontSizeHeading4: 17,
    boxShadow: '0 4px 14px rgba(28, 43, 41, 0.08)',
    boxShadowSecondary: '0 4px 14px rgba(28, 43, 41, 0.08)',
  },
  components: {
    Layout: { siderBg: COLORS.ink, headerBg: '#fff', headerHeight: 56, headerPadding: '0 20px' },
    Menu: {
      darkItemBg: COLORS.ink,
      darkSubMenuItemBg: COLORS.ink,
      darkItemColor: 'rgba(246, 243, 236, 0.72)',
      darkItemHoverColor: '#fff',
      darkItemSelectedBg: COLORS.primary,
      darkItemSelectedColor: '#fff',
      itemBorderRadius: 4,
    },
    Card: { headerFontSize: 15, borderRadiusLG: 4 },
    Table: { headerBg: '#efeadf', headerColor: COLORS.ink, borderColor: COLORS.line, rowHoverBg: '#faf8f3' },
    Button: { primaryShadow: 'none', defaultShadow: 'none', fontWeight: 500 },
    Typography: { titleMarginBottom: '0.6em' },
    Steps: { navArrowColor: COLORS.line },
  },
}
