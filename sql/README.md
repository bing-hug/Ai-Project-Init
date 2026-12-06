# sql/

MongoDB 的库与集合（表）定义。docker compose 起库后由一次性容器执行：库/表不存在就创建，已存在就跳过，不覆盖、不删除。

> 目录名沿用 `sql`，内容是 mongosh 的 JS 脚本，不是 SQL DDL —— 本项目的持久层是 MongoDB（见 `docs/adr/0002-mongodb-without-redis.md`）。

## 目录

```
sql/
  mongo/
    init.sh         容器入口：按文件名顺序执行同目录下的 *.js
    01_schema.js    建库 annual_meeting + 6 个集合 + 索引（幂等）
  README.md
```

新增脚本继续用数字前缀（如 `02_xxx.js`），`docker-compose.*.yml` 的 `mongo-init` 服务按文件名顺序执行 `sql/mongo` 下的脚本。

## 执行规则

| 场景 | 行为 |
| --- | --- |
| `docker compose ... up -d`（新数据卷） | 自动建库、建集合、建索引 |
| `docker compose ... up -d`（数据卷已有库表） | 脚本逐项判断，已存在即跳过，不覆盖、不删除 |
| 数据卷存在但缺某个集合/索引 | 只补缺失的部分 |
| 同名索引已存在但键不同 | 打印警告并跳过，等人工确认，不影响启动 |
| 后端启动 | `docker-compose.prod.yml` 里 backend 等 `mongo-init` 成功后再启动 |

> `mongo-init` 是独立服务，`up -d` 不要只写 `mongo`，否则它不会启动；按 README 里的 `docker compose -f docker-compose.dev.yml up -d` 即可。

MongoDB 没有 `CREATE DATABASE`，脚本通过 `createCollection` 建库；集合就是 Mongo 的「表」，字段不固定，所以加字段不用改脚本，加集合/索引才改。

## 集合（表）清单

| 集合 | 说明 | 索引（与后端注解一致） |
| --- | --- | --- |
| `event` | 场次 | 无 |
| `booking` | 预约记录 | `event_created`、`event_signed`、`event_openid_unique`（唯一） |
| `admin_user` | 后台账号 | `username_1`（唯一，Mongo 默认命名） |
| `poster` | 原图 / 个人成品 / 大合照 | `event_kind_created`、`event_openids_kind_created`（个人海报） |
| `settings` | 全局配置（单文档 `_id=global`） | 无 |
| `kiosk_asset` | 打卡服装 / 背景素材 | `kind_enabled_sort` |

## 手动执行（数据卷已存在但缺集合时）

```powershell
# 先复制进容器，容器创建时还没挂载 sql 目录也能用
docker compose -f docker-compose.dev.yml cp sql/mongo/01_schema.js mongo:/tmp/01_schema.js
docker compose -f docker-compose.dev.yml exec -T mongo mongosh annual_meeting --quiet --file /tmp/01_schema.js
```

生产环境把 `-f docker-compose.dev.yml` 换成 `-f docker-compose.prod.yml`。

验证：

```powershell
# 集合
docker compose -f docker-compose.dev.yml exec -T mongo mongosh annual_meeting --quiet --eval "db.getCollectionNames().sort()"
# 索引
docker compose -f docker-compose.dev.yml exec -T mongo mongosh annual_meeting --quiet --eval "db.booking.getIndexes()"
```

## 重置（仅本地，会删数据）

```powershell
docker compose -f docker-compose.dev.yml down -v
```

`-v` 删除 MongoDB 数据卷（`<项目名>_annual-meeting-mongo-data`），下次 `up` 时脚本从头建库建表。

## 维护约定

- 集合名、索引名以 `backend/service/src/main/java/com/annualmeeting/service/<feature>/*Doc.java` 上的 `@Document` / `@Indexed` / `@CompoundIndex` 为准。
- 新增集合或索引时两处同步改：实体注解 + `01_schema.js`；索引名必须完全一致，否则会出现重复索引。
- 这里只放结构和索引，不放业务种子数据（管理员、预置素材由后端 Seeder 负责）。
- 脚本必须保持幂等，任何时候重复执行都不能删除或修改已有数据。
