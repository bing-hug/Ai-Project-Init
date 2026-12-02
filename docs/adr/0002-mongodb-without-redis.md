# 数据只落 MongoDB，不引入 Redis

脚手架默认是 MySQL 8.4 + Redis 7.4（`docker-compose.*.yml`、`application-local.yml` 的数据源与缓存配置），但当前后端尚未接入任何持久层，配置本身是空转的。本次会议系统明确要求数据改用 MongoDB、不要 Redis，因此决定：持久层用 Spring Data MongoDB 单实例，`docker-compose` 删掉 mysql 与 redis 两个服务，`application-local.yml` 换成 `spring.data.mongodb.uri`。

由此带来的后果：会话不能靠 Redis 存，管理员登录走无状态 JWT；签到判定、海报任务、视频状态全部以 Mongo 为唯一真相源，不做缓存层，热点读直接打库（本场规模 1000 人、峰值 300/5 分钟，Mongo 单实例够用）；文件与视频本体不存 Mongo，落本地卷。

考虑过的替代方案：沿用 MySQL + MyBatis-Plus（脚手架文章与常识路径），再决定要不要 Redis。被否决，因为需求已明确要求 MongoDB，且活动人员、海报任务这类半结构化数据用文档模型更省事。
