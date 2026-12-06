/*
 * annual_meeting 库与集合（表）初始化。
 *
 * 执行方式：
 *   1. docker compose 的 mongo-init 一次性容器（推荐）：每次 up 跑一次；
 *   2. 手动：mongosh "mongodb://localhost:27017/annual_meeting" --quiet --file 01_schema.js。
 *
 * 幂等规则：
 *   - 集合已存在：跳过，不删除、不重建；
 *   - 同名同键索引已存在：跳过；
 *   - 同名索引已存在但键不同：只告警不中断，交给人工确认。
 *
 * 只建结构，不写业务数据：管理员由 AdminSeeder 创建，打卡素材由 KioskAssetSeeder 预置。
 */

const DB_NAME = 'annual_meeting';

// 集合（表）清单，与 backend/service/.../<feature>/*Doc.java 上的 @Document 一一对应
const COLLECTIONS = [
    { name: 'event', comment: '场次' },
    { name: 'booking', comment: '预约记录' },
    { name: 'admin_user', comment: '后台账号' },
    { name: 'poster', comment: '原图 / 个人成品 / 大合照' },
    { name: 'settings', comment: '全局配置（单文档 _id=global）' },
    { name: 'kiosk_asset', comment: '打卡服装 / 背景素材' }
];

// 索引清单：名字与 Spring Data 的 @Indexed / @CompoundIndex 保持一致，避免出现重复索引
const INDEXES = [
    { collection: 'booking', name: 'event_created', keys: { eventId: 1, createdAt: -1 } },
    { collection: 'booking', name: 'event_signed', keys: { eventId: 1, signed: 1 } },
    { collection: 'booking', name: 'event_openid_unique', keys: { eventId: 1, openid: 1 }, unique: true },
    // AdminUserDoc 的 @Indexed 没有显式 name，Mongo 默认名即 username_1
    { collection: 'admin_user', name: 'username_1', keys: { username: 1 }, unique: true },
    { collection: 'poster', name: 'event_kind_created', keys: { eventId: 1, kind: 1, createdAt: -1 } },
    { collection: 'poster', name: 'event_openids_kind_created', keys: { eventId: 1, openids: 1, kind: 1, createdAt: -1 } },
    { collection: 'kiosk_asset', name: 'kind_enabled_sort', keys: { kind: 1, enabled: 1, sort: 1 } }
];

// 这些错误码说明目标已存在，按「不做处理」跳过；其他错误继续抛出，避免掩盖真实故障
const COLLECTION_EXISTS = 48;
const IGNORABLE_INDEX_CODES = [85, 86, 11000];

const dbh = db.getSiblingDB(DB_NAME);
const existingCollections = dbh.getCollectionNames();
let created = 0;
let skipped = 0;

function log(message) {
    print('[sql] ' + message);
}

log('目标库：' + DB_NAME);

// 1. 建集合：MongoDB 没有 CREATE DATABASE，第一个集合创建后库即存在
COLLECTIONS.forEach(function (item) {
    if (existingCollections.indexOf(item.name) >= 0) {
        skipped += 1;
        log('跳过集合 ' + DB_NAME + '.' + item.name + '（已存在）');
        return;
    }
    try {
        dbh.createCollection(item.name);
        created += 1;
        log('创建集合 ' + DB_NAME + '.' + item.name + '（' + item.comment + '）');
    } catch (err) {
        if (err.code === COLLECTION_EXISTS) {
            skipped += 1;
            log('跳过集合 ' + DB_NAME + '.' + item.name + '（已存在）');
            return;
        }
        throw err;
    }
});

// 2. 建索引
function sameKeys(existingKey, wantedKey) {
    const existingFields = Object.keys(existingKey);
    const wantedFields = Object.keys(wantedKey);
    if (existingFields.length !== wantedFields.length) {
        return false;
    }
    return wantedFields.every(function (field) {
        return Object.prototype.hasOwnProperty.call(existingKey, field)
            && Number(existingKey[field]) === Number(wantedKey[field]);
    });
}

INDEXES.forEach(function (def) {
    const coll = dbh.getCollection(def.collection);
    const existing = coll.getIndexes().filter(function (idx) {
        return idx.name === def.name;
    })[0];
    if (existing) {
        skipped += 1;
        if (sameKeys(existing.key, def.keys)) {
            log('跳过索引 ' + def.collection + '.' + def.name + '（已存在）');
        } else {
            log('警告：索引 ' + def.collection + '.' + def.name + ' 已存在但键不一致，未改动，请人工确认');
        }
        return;
    }
    const options = { name: def.name };
    if (def.unique) {
        options.unique = true;
    }
    try {
        coll.createIndex(def.keys, options);
        created += 1;
        log('创建索引 ' + def.collection + '.' + def.name);
    } catch (err) {
        if (IGNORABLE_INDEX_CODES.indexOf(err.code) >= 0) {
            skipped += 1;
            log('跳过索引 ' + def.collection + '.' + def.name + '（' + (err.codeName || err.code) + '）');
            return;
        }
        throw err;
    }
});

log('完成：新建 ' + created + ' 项，跳过 ' + skipped + ' 项');
