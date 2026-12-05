# 接口收敛到 `/annual-meetings?cmd=&mode=`，不再使用 `/api` 前缀

现有脚手架把 `/api` 前缀钉在三处（前端 axios `baseURL`、Vite 代理、Nginx `location /api/`），README 与 `AGENTS.md` 也把它写成硬性规则。本次会议要求全部接口走单入口分发 `/annual-meetings?cmd=xxx&mode=xxx`，因此决定放弃 `/api` 前缀：后端只有一个分发 Controller 接收 `cmd` + `mode`，内部查表路由到各业务 handler，未命中统一返回 JSON 404。

代价是四处要同步改：`frontend/src/request/index.ts` 的 `baseURL` 置空、`vite.config.ts` 的代理键改成 `/annual-meetings`、`deploy/nginx/default.conf` 增加 `location /annual-meetings`、`README.md` 与两份 `AGENTS.md` 的前缀说明。四者任一漏改都会 404，且 `AGENTS.md` 目前仍写着 `/api` 是硬性规则——落地时必须同步改文档，否则下一个人会“修正”回来。

考虑过的替代方案：保留 `/api` 前缀，写成 `/api/annual-meetings?cmd=&mode=`。改动最小、与脚手架契约一致，但会形成“前缀套前缀”的别扭路径，被否决。
