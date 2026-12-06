# 用 `sql/` 初始化脚本在 docker 启动时建库建表

## 背景

ADR 0002 决定集合与索引完全由 Spring Data 实体定义、启动时创建，因此删除了 `sql/` 建表脚本。实际落地后发现三个问题：

- 后端没有开启 `spring.data.mongodb.auto-index-creation`（Boot 3.x 默认关闭），`@Indexed` / `@CompoundIndex` 并不会自动落到库里；
- 新环境起库后，集合要等第一次写入才出现，索引缺失会让 `booking` 的场次列表与唯一性校验失去保障；
- 手工 `mongosh` 建索引容易漏，换机器还要重复做一遍。

## 决策

1. 恢复仓库根 `sql/`，只放 MongoDB 的库表定义脚本：`sql/mongo/01_schema.js`。
2. 两份 compose 增加一次性服务 `mongo-init`：等 `mongo` healthcheck 通过后，用 `mongosh --file` 执行脚本；`docker-compose.prod.yml` 的 backend 改为等 `mongo-init` 成功后再启动。
3. 脚本幂等：集合存在就跳过；同名同键索引存在就跳过；同名但键不同的索引只告警、不中断。
4. 脚本只建结构和索引，不写业务种子数据；管理员与打卡素材仍由后端 Seeder 负责。

## 后果

- 每次 `docker compose up` 都执行一次，库/表/索引齐全；已存在时输出全是「跳过」，不改动任何数据。
- 集合与索引有两处定义（实体注解 + `sql` 脚本），新增时必须同步；索引名以注解为准，避免重复索引。
- `mongo-init` 是短命容器，`docker compose ps -a` 里显示 exited(0) 属正常。
- 脚本是 mongosh 的 JS，不是 SQL；目录名沿用 `sql` 只是历史习惯，不代表引入关系型数据库。

## 备选方案

- 打开 `spring.data.mongodb.auto-index-creation`：只能补索引，集合仍要等首次写入才出现，且每次启动都扫一遍实体，被否决。
- 把脚本挂到 `/docker-entrypoint-initdb.d`：Mongo 官方镜像只在数据目录为空时执行，已有数据卷但缺集合时不会补，与需求「已存在才跳过」不一致，被否决。
- 单独的迁移框架（如 mongock）：为一个库、6 个集合引入新依赖和版本表，收益不足，被否决。
