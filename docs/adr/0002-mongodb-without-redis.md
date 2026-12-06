# 数据只落 MongoDB，不引入 Redis

脚手架默认是 MySQL 8.4 + Redis 7.4，但本次会议系统明确要求数据改用 MongoDB、不要 Redis，因此决定：持久层用 Spring Data MongoDB 单实例，库名 `annual_meeting`；`docker-compose.*.yml` 只保留 `mongo:7`（本地映射 27017，生产走容器网络），后端通过 `MONGO_URI` 连接，不引入 Redis。

落地形态：

- 本地：`docker-compose.dev.yml` 的 `annual-meeting-mongo`，卷 `annual-meeting-mongo-data`，默认 `mongodb://localhost:27017/annual_meeting`。
- 生产：`docker-compose.prod.yml` 的 `mongo` 服务 + `MONGO_URI=mongodb://mongo:27017/annual_meeting`，后端 `depends_on` 等 healthcheck 通过。
- 集合与索引由 Spring Data 实体上的 `@Document` / `@CompoundIndex` 定义；当时的 `sql/` 建表脚本已删除，后由 ADR 0014 以 docker 初始化脚本的形式恢复。

由此带来的后果：会话不能靠 Redis 存，管理员登录走无状态 JWT；签到判定、海报任务、视频状态全部以 Mongo 为唯一真相源，不做缓存层，热点读直接打库（本场规模 1000 人、峰值 300/5 分钟，Mongo 单实例够用）；文件与视频本体不存 Mongo，落本地卷。

考虑过的替代方案：沿用 MySQL + MyBatis-Plus（脚手架文章与常识路径），再决定要不要 Redis。被否决，因为需求已明确要求 MongoDB，且活动人员、海报任务这类半结构化数据用文档模型更省事。
