# DESIGN.md — 视觉设计规范

> 与 `AGENTS.md` 配套：AGENTS.md 管工程与流程，本文管视觉与尺寸。
> AI 生成 UI 代码时按本文取值，不得自创颜色、字号、间距。
> 本文是唯一真相源：换设计 = 改本文 §1 → 同步 `uno.config.ts`，流程见 §1 末。

设计源：Coinbase 的「单一品牌色 + 纯白画布 + 三级灰表面 + 大字号低字重 + 等宽数字」。只取它的层级判断，不搬它的营销站结构（深色通栏、全站胶囊、响应式断点都不采用）。

---

## 0. 先明确：本项目有两套色彩来源

| 来源 | 谁在用 | 取值方式 |
| --- | --- | --- |
| Element Plus 主题变量 | EP 组件（按钮、输入框、表格、弹窗） | `var(--el-color-primary)` 等，**不要覆盖** |
| UnoCSS 自定义 token | 自建容器、文字、背景、状态色 | `text-ink` / `bg-theme-color` / `page-bg-color` / `text-success` |

两者色值不同（EP 主色 `#409EFF`，主题色 `#3AB4EC`）。这是现状，不是错误：
**EP 组件内部保持 EP 默认，页面骨架与文案用 UnoCSS 类**。不要为了统一而改写 EP 主题变量。

---

## 1. Design Tokens

### 颜色

| Token | 类名 | 值 | 用法 |
| --- | --- | --- | --- |
| 主题色 | `text-theme-color` / `bg-theme-color` | `#3AB4EC` | 唯一主动作色：主按钮、选中态、强调 |
| 后台墨蓝 | `bg-ink-deep` / `bg-ink-soft` | `#081120` / `#0F1D31` | 后台侧栏与深色主视觉块 |
| 香槟金 | `text-gold` / `bg-gold` | `#E4B363` | 后台深色块上的小面积点缀，不做正文色 |
| 页面底色 | `page-bg-color` | `#F0F3F5` | 手机页页面底 |
| 后台画布 | `bg-admin-canvas` | 冷灰 `#E9F0F7` + 两处极淡光晕 | 仅后台内容区 |
| 次级表面 | `bg-surface-strong` | `#EEF0F3` | 次按钮、标签底、表头 |
| 描边 | `border-hairline` | `#DEE1E6` | 表格行、输入框、卡片分隔 |
| 标题文字 | `text-ink` | `#0A0B0D` | 标题、关键数字 |
| 正文文字 | `main-text-color` | `#6D7479` | 正文、表单标签 |
| 辅助文字 | `text-muted` | `#7C828A` | 时间、场次名、说明 |
| 成功 | `text-success` / `bg-success` | `#05B169` | **只用于签到成功**，不做装饰 |
| 失败 | `text-danger` / `bg-danger` | `#CF202F` | **只用于核销失败 / 已签到**，不做装饰 |
| 禁用 | `bg-disabled` | `#A8B8CC` | 按钮禁用底 |
| EP 主色 | — | `#409EFF` | EP 组件自动，不改 |
| EP 成功/警告/错误/信息 | — | `#67C23A` / `#E6A23C` / `#F56C6C` / `#909399` | EP 组件自动 |

规则：

- 除上表外**禁止在 `.vue` 里写 `#xxxxxx` 字面量**；确需新色值，先加进 `uno.config.ts` 的 `theme.colors`。
- 绿与红是**状态色**，不是品牌色：页面装饰、图标强调一律用主题色，不用绿红。
- 手机页与后台内容卡不做渐变；渐变只允许出现在后台的侧栏、深色主视觉（hero）、主按钮三处，且只用品牌青到深蓝、墨蓝到深墨这两组。

### 后台主题（2026 年会请柬）

- **骨架**：224 宽墨蓝侧栏 + 64 高半透明顶栏 + 冷灰画布；侧栏底部一枚香槟金小圆点作年份标记。
- **侧栏**：`bg-rail-gradient`，选中项为 `bg-white/10` 圆角块 + 左侧 3px 品牌青竖条；未选中 `text-white/60`。不放英文副标题，避免中英挤在一行。
- **页面头**：`page-kicker`（12px / 字距 1.6px / 品牌青）+ 28 号中文标题 + 一行 14 号灰说明，右侧放主操作。
- **概览 hero**：`bg-rail-gradient` + 两道白色 10% 描边圆环 + 底部 6px 进度条；场次名与核销率同一行，文字只用白与白 55%。
- **卡片**：`card-base` = 白底 + `rounded-12` + `border-hairline/60` + `shadow-soft`；统计卡右上角一枚 16 号线性图标（`text-theme-color/60`），数字 28/600 等宽。
- **表格**：`.admin-table`，表头 `#F6F9FC` 底、12px 灰字，行悬停 `#F4FAFE`，最后一行去底边；操作列用 `whitespace-nowrap` 保证一行放下。
- **筛选**：`.admin-seg` 分段胶囊，选中为墨蓝实心、白字，未选白底细描边。
- **主按钮**：`.btn-glow`，品牌青到深蓝渐变，阴影只向下扩散，不发光到四周。
- 这些样式集中在 `src/style.css` 的「后台主题件」段，色值与本节 token 一致；`uno.config.ts` 只提供 token 与骨架规则。

### 字号与行高

UnoCSS 的 `font-(\d+)` 与 `leading-(\d+)` 单位都是 px。**只允许下面 6 档**：

| 用途 | 类名 | 字重 | 场景 |
| --- | --- | --- | --- |
| 超大判定字 | `font-48` + `leading-56` | 600 | 核销页成功/失败整屏只放这一行 |
| 页面主标题 | `font-28` + `leading-36` | 600 | 预约页、打卡页、后台页标题 |
| 区块标题 / 数字 | `font-20` + `leading-28` | 600 | 卡片标题、签到计数、时间 |
| 正文 | `font-16` + `leading-24` | 400 | 表单标签、按钮文字 |
| 辅助 | `font-14` + `leading-22` | 400 | 时间、场次名、次级说明 |
| 说明 | `font-12` + `leading-18` | 400 | 页脚、极次级信息 |

- 不出现 `13px / 15px / 18px / 21px` 这类中间值。
- 数字列（签到数、时间、统计）统一加 `tabular-nums`，避免跳动。
- 中文标题用 600，不用 400——中文在 400 的大字号下会发虚，这是与 Coinbase 原稿的刻意差异。

### 间距

- `-(\d+)` 系列即 px：`p-8` = 8px，`mt-16` = 16px，`gap-12` = 12px。
- 推荐取值：`4 / 8 / 12 / 16 / 24 / 32`，优先 4 的倍数。
- 不写 `p-[13px]` 这类任意值。

### 圆角、阴影

| 用途 | 写法 | 值 |
| --- | --- | --- |
| 卡片 | `rounded-12` | 12px |
| 输入框 / 小按钮 / 图片 | `rounded-4` | 4px |
| 主 CTA / 标签 | `rounded-full` | 999px |
| 卡片阴影 | `shadow-sm` | 轻 |
| 弹窗阴影 | `shadow-md` | 中 |

### 快捷键

| 类 | 等价 |
| --- | --- |
| `card-base` | `bg-white rounded-12 border border-hairline/60 shadow-soft` |
| `text-title` | `text-ink font-28 font-semibold leading-36` |
| `text-meta` | `text-muted font-14 leading-22` |
| `flex-center` / `flex-col-center` | 居中 |

### 落地契约：每个设计值只有一个落点

| 设计值 | 唯一落点 | 生成 / 影响 |
| --- | --- | --- |
| 全部颜色 token | `uno.config.ts` → `theme.colors` | `text-ink`、`bg-success`、`border-hairline`… |
| 页面底色 | `uno.config.ts` → `rules` 的 `page-bg-color` | `page-bg-color` |
| 正文文字 | `uno.config.ts` → `rules` 的 `main-text-color` | `main-text-color` |
| 字号 / 行高 / 间距 / 圆角 / 宽高 | `uno.config.ts` → `rules` 的 `-(\d+)` 系列 | `font-14`、`p-8`、`rounded-4`…，单位 px |
| 字体族 | `src/style.css` → `:root { font-family }` | 全局排版基线 |
| `#app` 布局 | `src/style.css` → `#app` | 只做全屏定位，**不做屏幕旋转** |
| EP 组件色 | 不改，用 EP 默认 | 要改需覆盖 `--el-color-primary`，单独立项 |

三条硬约束：

- 一个 token 只能有一个落点。出现「`theme.colors` 和 `rules` 各写一份同名色」就是缺陷。
- `.vue` 与 `src/style.css` 里不出现 hex 字面量。
- 删 token 时连旧类名一起删，不留兼容别名——别名等于第二个真相源。

### 换设计（重做本文件）的执行流程

1. **先改本文件 §1 的 token 表**——它是唯一真相源，代码跟着文档走。
2. **同步 `uno.config.ts`**：颜色进 `theme.colors`；语义色（`success` / `danger` / `disabled`）同样进 `theme.colors`，只有 `page-bg-color` / `main-text-color` 留在 `rules`。
3. **只有字体变了才动 `src/style.css`** 的 `font-family`；`#app` 属于布局基线，不属于设计变量。
4. **扫残留 hex**（项目根执行，输出必须为空）：
   ```powershell
   Get-ChildItem src -Recurse -Include *.vue | Select-String -Pattern '#[0-9a-fA-F]{3,8}'
   ```
5. **`npm run build` 必须通过**（含 `vue-tsc` 类型检查）。
6. **抽查一个页面**：主题色、页面底色、字号、圆角四项与 §1 表一致。
7. **删掉被替换的旧 token 与旧类名**，不留双份定义。

---

## 2. 尺寸与适配

1. **不锁横屏**：竖屏就是竖屏，不做 90° 旋转、不交换宽高；`index.html` 不声明 `screen-orientation`。同一套页面在横屏设备上就铺满横屏。
2. **设计稿两档**：手机稿 375（转 vw）、后台稿 1920 标注（`src/views/library/`，不转换，按 px 直出）。
3. **手机页 px 构建时自动转 vw**：源码里按 375 稿写 px，不自己换算；后台 `library` 页面整目录排除转换，按真实像素渲染。
4. **后台页面必须放 `src/views/library/`**，该目录在 `vite.config.ts` 里被排除出 px→vw，尺寸即设计值；放错目录会被按 375 稿放大。
5. **需要固定不缩放的尺寸**（1px 边框、海报内定位）：加 `keep-px` 类，或用 `*-pc.vue` 文件名（整文件排除转换，按 px 原样渲染）。
6. **手机页没有响应式断点**：不写 `@media (max-width: 768px)`，宽高由 vw 换算自适应；后台按桌面宽度直接排版。
7. **手机页允许纵向滚动**（预约表单、海报结果页）；一体机页按 `100vh` 构图不滚动，内容超出用内部滚动区。

---

## 3. 布局

- `#app` 已是 `position: fixed; width: 100%; height: 100%`，页面根节点不要再写全屏容器。
- 手机页：单列，左右留白 16，卡片之间 12。
- 一体机页：上下分区（场次名 / 主操作区 / 底部按钮），主操作区垂直居中。
- 后台页：左侧导航 200 + 右侧内容区，内容区最大宽度不设限，表格自适应。
- 刘海屏用 `pt-safe` / `pb-safe` / `p-safe`。
- 三栏类布局用 `flex` + `gap-N`，不用 float、不用绝对定位堆叠。

---

## 4. 动效

| 场景 | 时长 | 缓动 |
| --- | --- | --- |
| 微交互（hover、按下） | 150ms | ease-out |
| 过渡（展开、切换） | 300ms | ease-in-out |
| 复杂动画（页面转场） | 500ms | cubic-bezier(0.4, 0, 0.2, 1) |

优先用 UnoCSS `transition` / `duration-300`；不要为单个元素写大段 keyframes。核销结果页用底色切换 + 缩放淡入，不做翻转、抖动这类花活。

---

## 5. 图标

已安装两套，按场景选，不要混用：

| 来源 | 用法 | 适用 |
| --- | --- | --- |
| `@iconify-json/tabler` | `i-tabler-scan`、`i-tabler-download`、`i-tabler-arrow-left` | 页面内图标、操作按钮、空状态 |
| `@element-plus/icons-vue` | `import { Search } from '@element-plus/icons-vue'`，配 `<el-icon>` | EP 组件内部槽位（输入框前缀、按钮图标） |

尺寸：行内 `font-16`，操作栏 `font-24`，空状态 `font-48`。图标颜色跟随 `text-*` 类，不单独写色。
空状态优先 `el-empty` 默认样式，不自制 SVG 插图。

---

## 6. 组件视觉约束

- **按钮**：优先 `el-button`；主操作用 `type="primary"`，次操作用默认或 `plain`。触屏（一体机、手机）高度不低于 44px；核销页“继续扫”用 `rounded-full`。
- **表格、表单、弹窗**：一律用 EP 组件，不自制同类组件。表头底 `bg-surface-strong`，行间 `border-hairline`，数字列右对齐并加 `tabular-nums`。
- **卡片**：`card-base`（白底 + 8 圆角 + 轻阴影），不描边；需要区分时用 `border-hairline`。
- **状态展示**：成功/失败用整块底色 + 白字（`bg-success` / `bg-danger`），不只改文字颜色。
- **文字层级**：只用 §1 的 6 档字号，不出现中间值。
- **禁止内联 `style="..."`**；动态值用 `:style`，静态值一律用 UnoCSS 类。
- **禁止**渐变、拟物阴影、玻璃拟态、彩色边框光晕。

---

## 7. 自检清单（交付 UI 前）

- [ ] 没有写死 hex 色值（除 token 表）
- [ ] 一个设计值只有一个落点：改色只改 `uno.config.ts`
- [ ] `src/` 下无 hex 字面量（§1 第 4 步的扫描命令输出为空）
- [ ] 字号只用 `font-12/14/16/20/28/48`
- [ ] 间距是 4 的倍数，且用 `p-N` / `m-N` 而非任意值
- [ ] 没有写屏幕旋转、没有假设横屏
- [ ] 1920 设计稿页面在 `src/views/library/` 下
- [ ] 没写响应式断点
- [ ] 图标用 `i-tabler-*` 或 `@element-plus/icons-vue`，没有用未安装的图标集
- [ ] 没写内联 `style`
- [ ] 绿/红只出现在签到状态上，没有当装饰用
