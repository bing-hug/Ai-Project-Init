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
    spacing: Object.fromEntries(Array.from({ length: 1001 }, (_, i) => [String(i), i + 'PX'])),
    colors: {
      // 品牌色：唯一主动作色，承担所有主按钮与强调
      'theme-color': '#3AB4EC',
      // 后台主题：深墨蓝侧栏 + 香槟金点缀
      'ink-deep': '#081120',
      'ink-soft': '#0F1D31',
      gold: '#E4B363',
      // 表面层级：白卡 → 页面底 → 次级面
      'surface-strong': '#EEF0F3',
      'surface-mist': '#F5F9FC',
      // 描边：表格行、输入框、卡片分隔
      hairline: '#DEE1E6',
      // 文字层级：标题 → 正文 → 辅助
      ink: '#0A0B0D',
      muted: '#7C828A',
      // 语义色：只表示签到状态，不做装饰
      success: '#05B169',
      danger: '#CF202F',
      // 禁用态
      disabled: '#A8B8CC'
    }
  },
  shortcuts: [
    {
      'flex-center': 'flex items-center justify-center'
    },
    {
      'flex-col-center': 'flex flex-col items-center justify-center'
    },
    // 卡片：白底 + 圆角 + 细描边 + 分层阴影，浮在灰蓝画布上
    {
      'card-base': 'bg-white rounded-12 border border-hairline/60 shadow-soft'
    },
    // 标题：最深文字 + 28 + 半粗
    {
      'text-title': 'text-ink font-28 font-semibold leading-36'
    },
    // 辅助信息：浅文字 + 14
    {
      'text-meta': 'text-muted font-14 leading-22'
    }
  ],
  rules: [
    // 后台画布：冷灰底 + 两处极淡的品牌光晕，替代整屏纯白
    [
      'bg-admin-canvas',
      {
        background:
          'radial-gradient(1200PX 560PX at 88% -12%, rgba(58,180,236,0.14) 0%, rgba(58,180,236,0) 68%), radial-gradient(900PX 460PX at -6% 104%, rgba(228,179,99,0.12) 0%, rgba(228,179,99,0) 66%), #E9F0F7'
      }
    ],
    [
      'bg-rail-gradient',
      {
        background: 'linear-gradient(180deg, #081120 0%, #101F35 62%, #0B1728 100%)'
      }
    ],
    [
      'bg-brand-gradient',
      {
        background: 'linear-gradient(135deg, #3AB4EC 0%, #2C7BE5 100%)'
      }
    ],
    [
      'shadow-soft',
      {
        'box-shadow': '0 1PX 2PX rgba(8,17,32,0.05), 0 16PX 36PX -26PX rgba(8,17,32,0.45)'
      }
    ],
    [
      'shadow-lift',
      {
        'box-shadow': '0 2PX 4PX rgba(8,17,32,0.06), 0 28PX 60PX -32PX rgba(8,17,32,0.5)'
      }
    ],
    [
      'page-kicker',
      {
        'font-size': '12PX',
        'line-height': '16PX',
        'letter-spacing': '1.6PX',
        'font-weight': '600',
        color: '#3AB4EC'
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
        'background-color': '#F0F3F5'
      }
    ],
    [
      'main-text-color',
      {
        color: '#6D7479'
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
    [/^pl-(\d+)$/, ([, d]) => ({ 'padding-left': `${Number(d)}PX !important` })],
    [/^pr-(\d+)$/, ([, d]) => ({ 'padding-right': `${Number(d)}PX !important` })],
    [/^mt-(\d+)$/, ([, d]) => ({ 'margin-top': `${Number(d)}PX !important` })],
    [/^mb-(\d+)$/, ([, d]) => ({ 'margin-bottom': `${Number(d)}PX !important` })],
    [/^ml-(\d+)$/, ([, d]) => ({ 'margin-left': `${Number(d)}PX !important` })],
    [/^mr-(\d+)$/, ([, d]) => ({ 'margin-right': `${Number(d)}PX !important` })],
    [/^w-(\d+)$/, ([, d]) => ({ width: `${Number(d)}PX !important` })],
    [/^h-(\d+)$/, ([, d]) => ({ height: `${Number(d)}PX !important` })],
    [/^leading-(\d+)$/, ([, d]) => ({ 'line-height': `${Number(d)}PX !important` })],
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
    [/^rounded-(\d+)$/, ([, d]) => ({ 'border-radius': `${Number(d)}PX !important` })],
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
    [/^max-w-(\d+)$/, ([, d]) => ({ 'max-width': `${Number(d)}PX !important` })],
    [/^min-w-(\d+)$/, ([, d]) => ({ 'min-width': `${Number(d)}PX !important` })],
    [/^max-h-(\d+)$/, ([, d]) => ({ 'max-height': `${Number(d)}PX !important` })],
    [/^min-h-(\d+)$/, ([, d]) => ({ 'min-height': `${Number(d)}PX !important` })],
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
