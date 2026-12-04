# 年会签到与打卡系统 · 设计说明

范围：校友年会现场的**自助预约 → 扫码核销**、**AI 个人海报 + 本地心形大合照**，加一个只给管理员用的后台。

**本期不含视频**（上传、播放、大屏页面全部移除）。

本文件只描述设计与契约，**不含代码**。术语以根目录 `GLOSSARY.md` 为准，决策背景见 `docs/adr/`。

---

## 1. 已定决策速查

| 决策 | 结论 | 出处 |
| --- | --- | --- |
| 接口入口 | 单入口 `/xuankeApi?cmd=&mode=`，废除 `/api` 前缀 | ADR-0001 |
| 数据 | MongoDB 单实例；不引 Redis，登录走无状态 JWT | ADR-0002 |
| 设计基准 | 全站 375 稿；竖屏页用 UnoCSS；后台页 `-pc` 不转 vw | ADR-0005 |
| 名单来源 | **校友自助预约**，后台不再导入或打印签到码 | ADR-0008 |
| 预约字段 | 只有**姓名 + 届别**，不收集手机号等资料 | 本轮 |
| 人员标识 | 每条预约一个随机 id，重复预约允许、不拦 | ADR-0008 |
| 核销授权 | 核销链接只带 `eventId`，**不设 token**；活动结束后不可核销 | ADR-0011 |
| 海报 | 原图整图 AI 风格化，成品直接铺满画面，**不叠模板框、不写底部文案** | ADR-0009 |
| 海报交付 | 一次请求直接出成品；页面可下载、可扫码带走 | ADR-0009 |
| 大合照 | 本场全部个人成品海报本地拼成**一张心形照片墙**，不二次调用 AI、不分批 | ADR-0012 |
| 视频 | **本期不做**，ADR-0003 / 0004 随之废止 | 本轮 |
| 上传限制 | 本期不做（限流/大小/格式后补） | 技术债 |

---

## 2. 技术栈与新增依赖

后端沿用脚手架：Spring Boot 3.5.16 / Java 21 / Maven 多模块（`contract` + `service`）。持久层本次首次接入。

**后端新增依赖**：

| 依赖 | 用途 | 理由 |
| --- | --- | --- |
| `spring-boot-starter-data-mongodb` | 持久层 | 需求指定 MongoDB |
| `io.jsonwebtoken:jjwt-api / impl / jackson` | JWT | 无 Redis，会话必须无状态 |
| `org.apache.poi:poi-ooxml` | 导出预约名单 XLSX | 后台要导出 |
| `com.google.zxing:core` + `javase` | 生成预约二维码 PNG | 后台要打印易拉宝/海报 |
| `at.favre.lib:bcrypt` | 密码哈希 | 不引 Spring Security |

**前端新增依赖**：

| 依赖 | 用途 |
| --- | --- |
| `qrcode` | 预约成功后生成签到二维码，dataURL 直接落本地 |
| `@zxing/browser` | 核销页摄像头扫码 |

> 视频相关依赖（JavaCV / ffmpeg）**不再引入**。

---

## 3. 分发入口与响应约定

```
POST /xuankeApi?cmd=booking&mode=create      （JSON，预约提交）
GET  /xuankeApi?cmd=event&mode=detail&eventId=<id>
POST /xuankeApi?cmd=signin&mode=scan         （JSON，核销）
POST /xuankeApi?cmd=poster&mode=create       （multipart，一次出成品）
```

- `cmd` = 业务域（`system/auth/event/booking/signin/poster/file`），`mode` = 动作，camelCase。
- 读用 GET，写用 POST；`cmd`/`mode` 永远在 query，不进 body、不进路径。
- 响应固定 `{"result":0|-1,"code":0|400|401|403|404|500,"msg":"...","data":{}}`。
- **二进制例外**：`cmd=file&mode=image`、`booking&mode=export`（XLSX）、`event&mode=bookingQr`（PNG）。
- 未知 `cmd`/`mode` → 404 统一 JSON；后台接口缺 token → 401；`MANAGER` 调管理员管理 → 403。
- 海报与大合照接口是**同步长请求**，前端 axios timeout 与 nginx `proxy_read_timeout` 都放到 180s。

---

## 4. 接口清单

### 4.1 system / auth

| cmd | mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- | --- |
| system | health | GET | 免 | 健康检查 |
| auth | login | POST | 免 | `{username,password}` → `{token, role, username, expiresAt}` |
| auth | me | GET | 登录 | 当前登录人 |
| auth | changePassword | POST | 登录 | `{oldPassword,newPassword}` |
| auth | logout | POST | 登录 | 无状态，仅记日志 |

### 4.2 event（场次）

| mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| list | GET | 登录 | 全部场次 + 预约数/签到数 |
| detail | GET | 免 | `?eventId=` → `{id,name,startAt,endAt,themeText,logoUrl,bookingEnabled,status}`；预约页与核销页共用 |
| create | POST | 登录 | `{name,startAt,endAt,themeText,logoUrl?,bookingEnabled}` |
| update | POST | 登录 | 同上；**已结束的场次拒绝改时间（400）** |
| bookingQr | GET | 登录 | `?eventId=` 返回预约页二维码 PNG（内容为 `#/booking?eventId=xxx`） |

> 核销链接不需要接口：后台场次列表直接给出 `#/checkin?eventId=xxx` 供复制，页面自己拿 `eventId` 调 `event.detail`。

### 4.3 booking（预约）

| mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| create | POST | 免 | `{eventId,name,gradYear}` → `{bookingId, code, eventName, name}`；`code` 即签到码明文 |
| list | GET | 登录 | `?eventId=` 分页 + 按姓名搜 + 筛已签/未签/全部；**顺带返回** `{total,signed,unsigned}`，后台概览直接用它 |
| detail | GET | 登录 | `?bookingId=` 单条详情 |
| remove | POST | 登录 | `{bookingId}` 删除异常预约 |
| export | GET | 登录 | `?eventId=` 导出 XLSX（姓名、届别、是否已签、签到时间、预约时间） |

> 没有 `count` 查重接口：预约只收姓名与届别，没有可查重的强标识。同名同届重复预约一律放行。

### 4.4 signin（核销）

| mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| scan | POST | 免 | `{code, eventId}` → 见 §6.2；`eventId` 来自核销页链接 |

### 4.5 poster（打卡与海报）

| mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| templateList | GET | 免 | 启用的模板列表 `[{id,name,styleKey,thumbUrl}]` |
| create | POST | 免 | **一次请求出成品**：multipart（`eventId` + `templateId` + `file`）→ `{posterId,posterUrl}` |
| groupCreate | POST | 登录 | `{eventId}` 用本场全部个人成品海报生成**一张心形大合照** → `{groupId,url,count}`，后台手动触发 |
| list | GET | 登录 | `?eventId=&kind=POSTER|GROUP` 成品列表；每条附 `aiInput`（prompt / image / styleKey / template），供后台复制到外部生图工具 |
| delete | POST | 登录 | 删成品或原图（含磁盘文件） |
| templateSave | POST | 登录 | 新增/编辑模板：名称、风格、提示词、底图、叠层位置、启用 |
| configGet / configSave | GET/POST | 登录 | AI 供应商、模型、API Key |

### 4.6 file

| mode | 方法 | 鉴权 | 说明 |
| --- | --- | --- | --- |
| image | GET | 免 | `?id=<publicId>` 返回图片字节，长缓存 |

---

## 5. 页面与设备

| 页面 | 路由 | 设备 | 设计基准 | 鉴权 |
| --- | --- | --- | --- | --- |
| 预约页 | `#/booking?eventId=` | 校友自己的手机 | 375 稿 + UnoCSS | 免 |
| 我的预约码 | `#/booking/qr` | 同上 | 同上 | 免（本地数据） |
| 核销页 | `#/checkin?eventId=` | 核销人员手机 | 同上 | 免 |
| 打卡机 | `#/kiosk/photo?eventId=` | 竖屏一体机 1080×1920 | 同上 | 免 |
| 后台登录 | `#/admin/login` | PC 1920×1080 | 1920 稿，px 不转 | 免 |
| 概览 | `#/admin` | PC | 同上 | 登录 |
| 场次管理 | `#/admin/events` | PC | 同上 | 登录（下载预约二维码、复制核销链接） |
| 预约名单 | `#/admin/bookings?eventId=` | PC | 同上 | 登录（导出/删除/详情） |
| 海报管理 | `#/admin/posters?eventId=` | PC | 同上 | 登录（列表/删除/模板/生成大合照） |
| 系统设置 | `#/admin/settings` | PC | 同上 | 登录 |
| 管理员管理 | `#/admin/admins` | PC | 同上 | 仅 `ADMIN` |

**没有的页面**：大屏播放页、设备场次选择页、两入口菜单页、人员库、场次人员导入页、核销链接管理页。

---

## 6. 关键流程

### 6.1 校友预约 → 拿码

```
后台建场次 → 下载预约二维码（内容是 #/booking?eventId=xxx）→ 印在易拉宝/海报/群里发
→ 校友扫码进预约页 → 只填「姓名 + 届别」→ 提交
→ 服务端建 booking（随机 _id）→ 返回签到码 <bookingId>.<eventId>.<sig>
→ 页面用 qrcode 生成二维码，显示 + 提供下载
→ 本地 localStorage 记 booked[eventId] = {bookingId, code, name, createdAt}
→ 再次打开同场次预约页：命中本地记录直接显示二维码，不再填表
```

- 本地命中判断的键是 `eventId`，换场次就重新填。
- **没有「重新预约」入口**：已预约就只展示二维码，不给重填的机会。
- 预约不代表已签到：签到状态在核销时才改变。

### 6.2 核销判定（六态 + 无效码 + 无效链接）

签到码：`<bookingId>.<eventId>.<sig>`，`sig = base64url(HMAC-SHA256(secret, bookingId+"|"+eventId))[0:16]`。

| 顺序 | 条件 | 结果 | 页面表现 |
| --- | --- | --- | --- |
| 1 | `eventId` 查不到场次 | `LINK_INVALID` | “核销链接无效” |
| 2 | 解析不出两段 id，或验签失败 | `INVALID_CODE` | “未知二维码” |
| 3 | 码内 `eventId` 查不到场次 | `INVALID_CODE` | “未知二维码” |
| 4 | 码内 `eventId` ≠ 链接 `eventId` | `WRONG_EVENT` | “非本场签到码”，附码所属场次名 |
| 5 | `now < startAt` | `NOT_STARTED` | “活动未开始”，显示场次名与开始时间 |
| 6 | `now ≥ endAt` | `ENDED` | “活动已结束” |
| 7 | `bookingId` 查不到 | `NOT_FOUND` | “查无预约记录” |
| 8 | `updateOne({_id,signed:false}, signed:true, signedAt)` 成功 | `SIGNED` | 姓名 + 届别 + 签到时间 + 场次名 |
| 9 | 第 8 步 `modifiedCount=0` | `ALREADY_SIGNED` | 姓名 + 首次签到时间 + 场次名 |

- 第 8、9 步靠条件更新判重，两台核销机同时扫同一张码只成功一次。
- 核销页打开时若 `event.detail` 已是 `ENDED`，**整页直接显示“活动已结束”**，不进扫码态；服务端同样拒。

### 6.3 个人海报（一次请求）

```
打卡机（#/kiosk/photo?eventId=xxx）拍照/选图 → 选风格卡片 → POST poster&mode=create
 （multipart: eventId + templateId + file）
→ 服务端：存原图 → 按模板风格调 AI 做整图风格化（保留构图，不抠图）
           → 叠加年会底图、logo、主题文案 → 落盘
→ 同一个响应返回 {posterId, posterUrl} → 页面直接显示成品
```

- 不再有 `photoUpload / status / save` 三步，也不建任务表；前端只发一个请求、只等一个响应。
- **无降级、无保底**：AI 失败就是失败，页面提示“生成失败，请重试”，重试即重发同一个请求。
- 不抠图、不重绘构图：AI 只按风格改写整张图，人物、背景、位置都保留。
- 模板决定三样东西：风格提示词、底图/边框、叠层位置。
- 成品直接在页面上 `a[download]` 下载；同时给保存二维码，供手机扫码带走。
- **已结束即关闭打卡**：`now ≥ endAt` 时服务端 `poster&mode=create` 返回 400「活动已结束，打卡已关闭」，打卡机整页显示「活动已结束」，不再开摄像头；未开始不拦，方便提前试机。

### 6.4 大合照（后台手动触发）

```
后台海报管理 → 点「生成大合照」→ POST poster&mode=groupCreate {eventId}
→ 取本场全部个人成品海报（kind=POSTER，按 createdAt 排序，有多少取多少）
→ 本地按人数自适应行数，把所有海报排成心形照片墙
→ 每张海报原样放入 3:4 格子，不裁剪画面；新海报本身无框无字，旧海报保留原样
→ 合照底部不再叠标题/人数
→ 落盘，返回一张成品 url → 后台大合照页大图预览
```

- **用成品海报，不用原图**：个人海报已经完成风格化，直接拼图可以保留每个人最终拿到的版本。
- **不二次调用 AI**：把心形底图再交给模型会重绘所有人的脸，破坏个人海报；大合照只做本地排版。
- **不分批**：本场有多少张成品海报就全部排进同一张心形图，只出**一张**。
- 人数少时约 5 行：顶部两片心形瓣、中间展开、底部收尖；人数多时增加行数，单格同步缩小。
- 属**事后动作**，建议活动结束后再点，别在高峰跑；可以重复触发，结果都保留，不满意的删掉重跑。

### 6.5 场次时间

- 状态由时间推导：`now < startAt` 未开始；`startAt ≤ now < endAt` 进行中；`now ≥ endAt` 已结束。
- 已结束的场次起止时间一起锁死，只能改文案与标识。
- 场次不提供删除（预约、海报都在里面）。

---

## 7. 数据模型（MongoDB）

库 `aiproject_init`，集合 snake_case；文件落 `uploads/{photo|poster|template}/`，文件名用 24 位 base32 随机 `publicId`。

| 集合 | 作用 | 关键字段 | 索引 |
| --- | --- | --- | --- |
| `event` | 场次 | `name,startAt,endAt,themeText,logoUrl,bookingEnabled,createdAt` | `{startAt:-1}` |
| `booking` | 一条预约 = 一个校友在某场 | `eventId,name,gradYear,signed,signedAt,createdAt` | `{eventId:1,createdAt:-1}`；`{eventId:1,signed:1}` |
| `poster_template` | 海报模板 | `name,styleKey,prompt,backgroundPath,thumbPath,overlay{x,y,w,h},textStyle,enabled,sort` | `{enabled:1,sort:1}` |
| `poster` | 原图 / 成品 / 大合照 | `eventId,kind(POSTER\|GROUP),publicId,photoPath,resultPath,templateId,createdAt` | `{eventId:1,kind:1,createdAt:-1}`；`{eventId:1,createdAt:-1}` |
| `admin_user` | 后台账号 | `username,passwordHash,role,createdAt,lastLoginAt` | `{username:1}` unique |
| `settings` | 全局配置（单文档） | `aiConfig{provider,model,apiKey}` | 无 |

- `booking` 只有姓名与届别，**没有手机号可查重**；重复预约就是多条记录，靠随机 `_id` 保证独立。
- 没有 `checkin_token` 集合（核销只认链接里的 `eventId`）。
- 没有 `poster_job` 集合（海报是同步一次请求）。

---

## 8. 并发与校验点

基线：单场 1000 人、核销机 2 台、高峰 5 分钟 300 人。

| 点 | 要求 | 手段 |
| --- | --- | --- |
| 预约提交 | 不被重复点击建两条 | 提交按钮置灰 + 服务端按 `{eventId,name,gradYear,createdAt 近 10 秒}` 幂等去重 |
| 核销反馈 | P95 ≤ 300ms | 按 `booking._id` 主键命中，一次判定 + 一次更新 |
| 重复核销 | 绝不出两条签到 | `updateOne({signed:false})` 条件更新 |
| 扫码频次 | 单机不空转 | 解码 200ms 节流；扫码枪走键盘事件 |
| 海报长请求 | 不被网关切断 | axios timeout 180s + nginx `proxy_read_timeout 180s` |
| 时间窗 | 只有一个真相 | 全部由服务端 `now` 与 `startAt/endAt` 现算 |

---

## 9. 本期不做

视频（上传/播放/大屏）、现场补录、名单导入与打印发码、报名审核、会务包发放核销、短信/邮件通知、上传限流与内容审核、图片压缩、多语言、离线兜底、场次与预约的批量删除。

## 10. 已知风险与技术债

1. **预约无门槛**：谁拿到预约码都能填，假名、一人多约都拦不住；没有手机号，事后也联系不上本人。
2. **核销链接裸奔**：链接只含 `eventId`，转发给谁都能核销；没有任何停用手段，只能靠活动结束后自动失效。
3. **公开页面无上传限制**：打卡上传不限频、不限大小、不限格式，也没有队列保护，长请求会占满线程。
4. **AI 无兜底**：风格化失败就没有图，现场只能让用户重试；高峰期 AI 供应商限流会直接表现为“生成失败”。
5. **公开图片地址**：靠随机 `publicId`，不是权限。
6. **大合照是一张巨图**：几百人拼进一张心形图，单格可能不到 100px，细节会糊；底图总像素与输出体积需控制在 1600px 宽、长边约 1900px、JPEG 90 内。
7. **`/api` → `/xuankeApi` 改造面**：`request/index.ts` 的 `baseURL`、`vite.config.ts` 代理、`deploy/nginx/default.conf`、`README.md`、两份 `AGENTS.md`，六处必须同批改。

---

## 11. 实现默认值

1. 预约成功页：签到卡图片内嵌场次名 + 二维码 + 姓名 + 届别 + 时间，手机上长按保存到相册（桌面可下载），没有「重新预约」。
2. 核销结果页大字显示，成功绿、失败红，2 秒后自动回扫描态（人工可点“继续扫”）。
3. 后台概览：预约数、已核销、未核销、海报数，全部取自 `booking&mode=list` 的汇总字段。
4. 预约二维码：A4 竖版，含场次名、时间、二维码、一句引导语。
5. 预约表单只有两项：姓名必填、届别必填（如“2015 届”）。
6. 大合照不分批：本场全部成品海报排进一张心形图，行数按人数自适应，只出一张，可重复触发。
