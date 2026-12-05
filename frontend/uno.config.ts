import {
  defineConfig,
  presetAttributify,
  presetIcons,
  presetTypography,
  presetWebFonts,
  presetWind3,
  transformerDirectives,
  transformerVariantGroup
} from 'unocss'

export default defineConfig({
  presets: [
    presetWind3(),
    presetAttributify(),
    // 图标：@iconify-json/tabler 已安装，i-tabler-* 按需生成；Element Plus 图标单独走 @element-plus/icons-vue
    presetIcons({
      scale: 1,
      warn: true,
      extraProperties: {
        display: 'inline-block',
        'vertical-align': 'middle'
      }
    }),
    presetTypography(),
    presetWebFonts({
      fonts: {
        // ...
      }
    })
  ],
  transformers: [transformerDirectives(), transformerVariantGroup()],
  theme: {
    // 设计稿按 1920 桌面稿标注，数字工具类统一按真实像素输出（大写 PX 不会被 postcss 转成 vw）
    spacing: Object.fromEntries(
      Array.from({ length: 1001 }, (_, i) => [String(i), i + 'PX'])
    ),
    colors: {
      // 主色深红：主按钮、链接、kicker、分段选中、开关、状态强调
      'theme-color': '#9F2236',
      // 香槟金：仅小面积点缀（侧栏竖条、hero 光线/数字/进度条、成功圆环）
      gold: '#D6B36A',
      // 表面层级：白卡 → 米灰表面 → 米灰描边
      card: '#FFFFFF',
      surface: '#F1ECE3',
      line: '#E7DFD2',
      // 文字层级：深褐黑标题 → 暖灰辅助
      ink: '#231F20',
      muted: '#8A7F76',
      // 深酒红层级：品牌区/hero 底 → 侧栏/kiosk 近黑底
      wine: '#3A151C',
      'wine-dark': '#241012',
      // 语义色：只表示签到状态，不做装饰
      success: '#9F2236',
      danger: '#C0394A',
      // 禁用态
      disabled: 'rgba(35,31,32,0.25)'
    }
  },
  shortcuts: [
    {
      'flex-center': 'flex items-center justify-center'
    },
    {
      'flex-col-center': 'flex flex-col items-center justify-center'
    },
    // 卡片：白底 + 1px 米灰线 + 12px 圆角 + 轻阴影
    {
      'card-base': 'bg-card border border-line rounded-12 shadow-sm'
    },
    // 标题：深褐黑 + 28 + 半粗
    {
      'text-title': 'text-ink font-28 font-semibold leading-36'
    },
    // 辅助信息：暖灰 + 14
    {
      'text-meta': 'text-muted font-14 leading-22'
    }
  ],
  rules: [
    // 后台画布：米白暖灰平涂，无网格与大光斑
    [
      'bg-admin-canvas',
      {
        'background-color': '#FAF7F2'
      }
    ],
    [
      'page-kicker',
      {
        'font-size': '12PX',
        'line-height': '16PX',
        'letter-spacing': '1.6PX',
        'font-weight': '600',
        color: '#9F2236'
      }
    ],
    [
      'p-safe',
      {
        padding:
          'env(safe-area-inset-top) env(safe-area-inset-right) env(safe-area-inset-bottom) env(safe-area-inset-left)'
      }
    ],
    ['pt-safe', { 'padding-top': 'env(safe-area-inset-top)' }],
    ['pb-safe', { 'padding-bottom': 'env(safe-area-inset-bottom)' }],
    [
      'ptb-safe',
      {
        'padding-top': 'env(safe-area-inset-top)',
        'padding-bottom': 'env(safe-area-inset-bottom)'
      }
    ],
    [
      'page-bg-color',
      {
        'background-color': '#FAF7F2'
      }
    ],
    [
      'main-text-color',
      {
        color: '#231F20'
      }
    ],
    [/^font-(\d+)$/, ([, d]) => ({ 'font-size': `${Number(d)}PX !important` })],
    [/^m-(\d+)$/, ([, d]) => ({ margin: `${Number(d)}PX !important` })],
    [/^gap-(\d+)$/, ([, d]) => ({ gap: `${Number(d)}PX !important` })],
    [/^p-(\d+)$/, ([, d]) => ({ padding: `${Number(d)}PX !important` })],
    [/^pt-(\d+)$/, ([, d]) => ({ 'padding-top': `${Number(d)}PX !important` })],
    [
      /^pb-(\d+)$/,
      ([, d]) => {
        return { 'padding-bottom': `${Number(d)}PX !important` }
      }
    ],
    [
      /^pl-(\d+)$/,
      ([, d]) => ({ 'padding-left': `${Number(d)}PX !important` })
    ],
    [
      /^pr-(\d+)$/,
      ([, d]) => ({ 'padding-right': `${Number(d)}PX !important` })
    ],
    [/^mt-(\d+)$/, ([, d]) => ({ 'margin-top': `${Number(d)}PX !important` })],
    [
      /^mb-(\d+)$/,
      ([, d]) => ({ 'margin-bottom': `${Number(d)}PX !important` })
    ],
    [/^ml-(\d+)$/, ([, d]) => ({ 'margin-left': `${Number(d)}PX !important` })],
    [
      /^mr-(\d+)$/,
      ([, d]) => ({ 'margin-right': `${Number(d)}PX !important` })
    ],
    [/^w-(\d+)$/, ([, d]) => ({ width: `${Number(d)}PX !important` })],
    [/^h-(\d+)$/, ([, d]) => ({ height: `${Number(d)}PX !important` })],
    [
      /^leading-(\d+)$/,
      ([, d]) => ({ 'line-height': `${Number(d)}PX !important` })
    ],
    [/^tracking-(\d+)$/, ([, d]) => ({ 'letter-spacing': `${Number(d)}PX` })],
    [
      /^mx-(\d+)$/,
      ([, d]) => ({
        'margin-left': `${Number(d)}PX !important`,
        'margin-right': `${Number(d)}PX !important`
      })
    ],
    [
      /^my-(\d+)$/,
      ([, d]) => ({
        'margin-top': `${Number(d)}PX !important`,
        'margin-bottom': `${Number(d)}PX !important`
      })
    ],
    [
      /^px-(\d+)$/,
      ([, d]) => ({
        'padding-left': `${Number(d)}PX !important`,
        'padding-right': `${Number(d)}PX !important`
      })
    ],
    [
      /^py-(\d+)$/,
      ([, d]) => ({
        'padding-top': `${Number(d)}PX !important`,
        'padding-bottom': `${Number(d)}PX !important`
      })
    ],
    [
      /^rounded-(\d+)$/,
      ([, d]) => ({ 'border-radius': `${Number(d)}PX !important` })
    ],
    [
      /^rounded-t-(\d+)$/,
      ([, d]) => ({
        'border-top-left-radius': `${Number(d)}PX !important`,
        'border-top-right-radius': `${Number(d)}PX !important`
      })
    ],
    [
      /^rounded-b-(\d+)$/,
      ([, d]) => ({
        'border-bottom-left-radius': `${Number(d)}PX !important`,
        'border-bottom-right-radius': `${Number(d)}PX !important`
      })
    ],
    [
      /^rounded-l-(\d+)$/,
      ([, d]) => ({
        'border-top-left-radius': `${Number(d)}PX !important`,
        'border-bottom-left-radius': `${Number(d)}PX !important`
      })
    ],
    [
      /^rounded-r-(\d+)$/,
      ([, d]) => ({
        'border-top-right-radius': `${Number(d)}PX !important`,
        'border-bottom-right-radius': `${Number(d)}PX !important`
      })
    ],
    [
      /^max-w-(\d+)$/,
      ([, d]) => ({ 'max-width': `${Number(d)}PX !important` })
    ],
    [
      /^min-w-(\d+)$/,
      ([, d]) => ({ 'min-width': `${Number(d)}PX !important` })
    ],
    [
      /^max-h-(\d+)$/,
      ([, d]) => ({ 'max-height': `${Number(d)}PX !important` })
    ],
    [
      /^min-h-(\d+)$/,
      ([, d]) => ({ 'min-height': `${Number(d)}PX !important` })
    ],
    [/^top-(\d+)$/, ([, d]) => ({ top: `${Number(d)}PX !important` })],
    [/^bottom-(\d+)$/, ([, d]) => ({ bottom: `${Number(d)}PX !important` })],
    [/^left-(\d+)$/, ([, d]) => ({ left: `${Number(d)}PX !important` })],
    [/^right-(\d+)$/, ([, d]) => ({ right: `${Number(d)}PX !important` })],
    [
      /limit-(\d+)$/,
      ([, d]) => ({
        overflow: 'hidden',
        'text-overflow': 'ellipsis',
        '-webkit-line-clamp': `${Number(d)}`,
        display: '-webkit-box',
        '-webkit-box-orient': 'vertical'
      })
    ]
  ]
})
