# 01: 单入口与测试基座

**What to build:** 系统只有一个接口入口 `/xuankeApi?cmd=<业务域>&mode=<动作>`，所有请求在这里被分发，统一返回 `{result,code,msg,data}` 信封；同时把测试接缝建起来——测试能起真实 Spring 上下文、连 Docker 里的 MongoDB、并用可控时钟跑通第一条用例。这是后续每片的共同地基。

**Blocked by:** None（可立即开始）

**Status:** ready-for-agent

- [ ] 前后端联调时请求走 `/xuankeApi?cmd=&mode=`，项目里不再出现 `/api` 前缀（前端请求基地址、Vite 代理、Nginx 配置、README、后端与前端两份规范文件同批改完）
- [ ] 未知 `cmd` 或 `mode` 返回 404 信封，成功响应 `result=0`
- [ ] `cmd` 与 `mode` 固定在 query，不进路径、不进 body；读 GET、写 POST
- [ ] 一条用例能通过 HTTP 打进来、落一条数据到 Docker MongoDB、再断言返回信封
- [ ] 服务端当前时间从可注入时钟获取，测试能固定“现在”
- [ ] 二进制响应（图片）与 JSON 信封能并存，互不污染
