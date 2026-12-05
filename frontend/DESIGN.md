# DESIGN.md — 视觉设计规范

> 与 `AGENTS.md` 配套：AGENTS.md 管工程与流程，本文管视觉与尺寸。
> AI 生成 UI 代码时按本文取值，不得自创颜色、字号、间距。
> 本文是唯一真相源：换设计 = 改本文 §1 → 同步 `uno.config.ts`，流程见 §1 末。

设计源：「鎏金·现代年会风」——米白暖灰底 + 深酒红主色 + 小面积香槟金点缀，
细线白卡、轻阴影、克制留白；不搬传统纹样、龙凤灯笼、3D 金属球与大颗粒光斑。

---

## 0. 两套色彩来源

| 来源 | 谁在用 | 取值方式 |
| --- | --- | --- |
| Element Plus 主题变量 | EP 组件（按钮、输入框、表格、弹窗、消息、标签、分页） | `--el-color-primary` 等，在 `src/style.css` 按本表覆盖为浅色取值 |
| UnoCSS 自定义 token | 自建容器、文字、背景、状态色 | `text-ink` / `bg-theme-color` / `page-bg-color` / `text-muted` |

全站为浅色主题：EP 主色跟随 `theme-color` 深红，EP 表面/文字/描边变量在
`src/style.css` 统一改成浅色取值；页面骨架与文案用 UnoCSS 类。

---

## 1. Design Tokens

### 颜色

| Token | 类名 | 值 | 用法 |
| --- | --- | --- | --- |
| 主色深红 | `text-theme-color` / `bg-theme-color` | `#9F2236` | 主按钮、链接、kicker、分段选中、开关、状态强调 |
| 香槟金 | `text-gold` / `bg-gold` | `#D6B36A` | **仅小面积点缀**：侧栏竖条、hero 光线/数字/进度条、一体机强调、成功圆环 |
| 页面底色 | `page-bg-color` | `#FAF7F2` | 后台/手机米白暖灰底 |
| 白卡 | `bg-card` | `#FFFFFF` | 内容卡片底 |
| 米灰表面 | `bg-surface` | `#F1ECE3` | 次按钮、标签底、表头、占位块 |
| 米灰描边 | `border-line` / `bg-line` | `#E7DFD2` | 卡片、输入框、表格分隔 |
| 标题文字 | `text-ink` | `#231F20` | 标题、关键数字、正文主层 |
| 辅助文字 | `text-muted` | `#8A7F76` | 时间、场次名、说明 |
| 酒红深 | `bg-wine` | `#3A151C` | hero/品牌区/手机头图深底 |
| 酒红近黑 | `bg-wine-dark` | `#241012` | 侧栏、kiosk 底 |
| 成功 | `text-success` / `bg-success` | `#9F2236` | **只用于已签到**，深红浅底，不做装饰 |
| 失败 | `text-danger` / `bg-danger` | `#C0394A` | **只用于核销失败**；结果屏圆环朱红 `#E06A6A` |
| 禁用 | `bg-disabled` | `rgba(35,31,32,0.25)` | 按钮禁用底 |

规则：

- 除上表外**禁止在 `.vue` 里写 `#xxxxxx` 字面量**；确需新色值，先加进 `uno.config.ts` 的 `theme.colors`。
- Canvas / JS 渲染必需的色值（二维码、离屏绘制）统一引用 `src/utils/theme.ts` 导出的常量，不在 `.vue` 内写 hex。
- 成功/失败是**状态色**，不是品牌色：页面装饰、图标强调一律用深红或香槟金，不用成功/失败色。
- 香槟金**只做小面积点缀**，不做正文色、不做大面积实心底；除 kiosk 主按钮与分享按钮外。
- 白卡 = 白底 + 1px 米灰线 + 轻阴影 + 12~16px 圆角；无渐变卡片、无网格、粒子、大光斑。

### 后台主题（鎏金·现代年会风）

- **骨架**：240px 酒红近黑 `#241012` 侧栏 + 米白 `#FAF7F2` 内容区；内容区不放装饰光斑。
- **侧栏**：金色线条方块 logo + 白字「年会后台管理」；6 个菜单与 ADMIN 门控不变。
  选中项为白 8% 底 + 左侧 3px 香槟金竖条；未选中米白 60% 字。不放英文副标题。
- **顶栏**：面包屑 + admin 用户胶囊。
- **页面头**：`page-kicker`（12px / 字距 1.6px / 深红）+ 28 号深褐黑标题 + 一行 14 号暖灰说明，右侧放主操作。
- **概览 / AI 服务 hero**：深酒红 `#3A151C` 底 + 克制香槟金光线与几何弧线；
  右侧超大香槟金核销率数字 + 香槟金进度条。
- **卡片**：`card-base` = `bg-card` + `rounded-12` + `border-line` + 轻阴影；
  统计卡右上角一枚 16 号线性图标（`text-theme-color/60`），数字 28/600 等宽。
- **表格**：`.admin-table`，表头 `bg-surface` 底、12px 暖灰字，行悬停 `bg-surface`，最后一行去底边；操作列 `whitespace-nowrap`。
- **筛选**：`.admin-seg` 分段胶囊，选中为深红实心、米白字，未选玻璃底细描边。
- **主按钮**：深红实心 `#9F2236` 米白字，无渐变、无四周发光。

### 手机端（booking / checkin）

- 页面底 `#FAF7F2`；顶部深酒红 `#3A151C → #9F2236` 渐变头图，配克制金线。
- 卡片：米白底 16px 圆角 + 轻阴影；预约姓名/届别均为普通输入框，届别不是下拉。
- 二维码页：白卡 + 金细框二维码 + 姓名届别 + 预约时间 +「下载图片」，沿用现有数据与下载/触屏逻辑。
- 核销取景框角线与扫描线用香槟金。

### 签到结果

- **成功**：全屏 `#2B1015 → #491821` 渐变 + 香槟金细线圆环对勾 + 米白标题 + 米白底「继续扫码」。
- **失败**：深酒红底 + 朱红 `#E06A6A` 细线圆环叉号与标题。
- 其余文案与 7 态映射保持现状；classic 与三个变体一致换肤；按钮文案统一「继续扫码」。

### 一体机（kiosk 四步）

- 底：`#241012 → #3A151C` 渐变 + 极淡金色光线。
- 步骤条当前步香槟金；拍照主按钮香槟金实心深红字，次按钮细线玻璃；
  生成中进度 / loading 香槟金；结果分享按钮香槟金实心，重拍 / 模板细线。
- 复用 `useKioskPhoto` / `useKioskCamera` / `useKioskPoster` 与四个 Stage，不改状态机、摄像头、二维码 origin 和资源释放。

### 登录页

- 米白底，中央 880px 白卡左右两栏；左栏深酒红渐变品牌区（重逢在莞邑 / ANNUAL 2026 / 东莞·2026 年 12 月），
  右栏账号密码表单 + 深红登录按钮。保留现有登录逻辑。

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

- 不出现 `13px / 15px / 18px / 21px` 这类中间值；kiosk 既有 `clamp()` 大字可保留。
- 数字列（签到数、时间、统计）统一加 `tabular-nums`，避免跳动。
- 中文标题用 600，不用 400——中文在 400 的大字号下会发虚。

### 间距

- `-(\d+)` 系列即 px：`p-8` = 8px，`mt-16` = 16px，`gap-12` = 12px。
- 推荐取值：`4 / 8 / 12 / 16 / 24 / 32`，优先 4 的倍数。
- 不写 `p-[13px]` 这类任意值。

### 圆角、阴影

| 用途 | 写法 | 值 |
| --- | --- | --- |
| 卡片 | `rounded-12` / `rounded-16` | 12 / 16px |
| 输入框 / 小按钮 / 图片 | `rounded-4` | 4px |
| 主 CTA / 标签 | `rounded-full` | 999px |
| 卡片阴影 | `shadow-sm` | 轻阴影 |
| 弹窗阴影 | `shadow-md` | 中 |

### 快捷键

| 类 | 等价 |
| --- | --- |
| `card-base` | `bg-card border border-line rounded-12 shadow-sm` |
| `text-title` | `text-ink font-28 font-semibold leading-36` |
| `text-meta` | `text-muted font-14 leading-22` |
| `flex-center` / `flex-col-center` | 居中 |

### 落地契约：每个设计值只有一个落点

| 设计值 | 唯一落点 | 生成 / 影响 |
| --- | --- | --- |
| 全部颜色 token | `uno.config.ts` → `theme.colors` | `text-ink`、`bg-success`、`border-line`… |
| 页面底色 | `uno.config.ts` → `rules` 的 `page-bg-color` | `page-bg-color` |
| 正文文字 | `uno.config.ts` → `rules` 的 `main-text-color` | `main-text-color` |
| Canvas/JS 必需色 | `src/utils/theme.ts` 常量 | 二维码、离屏绘制 |
| 字号 / 行高 / 间距 / 圆角 / 宽高 | `uno.config.ts` → `rules` 的 `-(\d+)` 系列 | `font-14`、`p-8`、`rounded-4`…，单位 px |
| 字体族 | `src/style.css` → `:root { font-family }` | 全局排版基线 |
| `#app` 布局 | `src/style.css` → `#app` | 只做全屏定位，**不做屏幕旋转** |
| EP 组件浅色变量 | `src/style.css` | 主色、表面、文字、描边 |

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
- 后台页：左侧导航 240 + 右侧内容区，内容区最大宽度不设限，表格自适应。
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

- **按钮**：优先 `el-button`；主操作深红实心米白字，次操作为细线描边或默认。触屏（一体机、手机）高度不低于 44px；核销页「继续扫码」用 `rounded-full`。
- **表格、表单、弹窗**：一律用 EP 组件，不自制同类组件。表头底 `bg-surface`，行间 `border-line`，数字列右对齐并加 `tabular-nums`。
- **卡片**：`card-base`（白底 + 12 圆角 + `border-line` 细描边 + 轻阴影）。
- **状态展示**：成功 = 香槟金细线圆环 + 对勾（深酒红底）；失败 = 朱红细线圆环 + 叉号；均为细线 + 符号，**不整块亮底**。
- **文字层级**：只用 §1 的 6 档字号，不出现中间值。
- **禁止内联 `style="..."`**；动态值用 `:style`，静态值一律用 UnoCSS 类。
- **禁止**拟物重阴影、网格纹理、粒子、大光斑、彩色边框光晕、传统纹样与节庆符号堆砌。

---

## 7. 自检清单（交付 UI 前）

- [ ] 没有写死 hex 色值（除 token 表与 `src/utils/theme.ts` 常量）
- [ ] 一个设计值只有一个落点：改色只改 `uno.config.ts`
- [ ] `src/` 下 `.vue` 无 hex 字面量（§1 第 4 步的扫描命令输出为空）
- [ ] 字号只用 `font-12/14/16/20/28/48`（kiosk `clamp` 大字除外）
- [ ] 间距是 4 的倍数，且用 `p-N` / `m-N` 而非任意值
- [ ] 没有写屏幕旋转、没有假设横屏
- [ ] 1920 设计稿页面在 `src/views/library/` 下
- [ ] 没写响应式断点
- [ ] 图标用 `i-tabler-*` 或 `@element-plus/icons-vue`，没有用未安装的图标集
- [ ] 没写内联 `style`
- [ ] 红/金只出现在品牌与状态上，没有当装饰滥用
