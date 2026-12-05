/**
 * 浅色鎏金主题下 Canvas / JS 渲染必需的色值。
 * 与 uno.config.ts 的主题 token 保持一致；禁止在 .vue 内另写 hex 字面量。
 */
export const THEME_COLORS = {
  pageBg: '#FAF7F2',
  accent: '#9F2236',
  textPrimary: '#231F20',
  textRegular: '#231F20',
  textMuted: '#8A7F76',
  divider: '#E7DFD2',
  qrDark: '#231F20',
  qrLight: '#FFFFFF'
} as const
