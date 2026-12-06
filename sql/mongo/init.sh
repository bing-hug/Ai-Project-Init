#!/bin/sh
# 按文件名顺序执行 /scripts 下的建库建表脚本；任一脚本失败，容器以非 0 退出。
set -eu

MONGO_URI="${MONGO_URI:-mongodb://mongo:27017/annual_meeting}"

for file in /scripts/*.js; do
    echo "[mongo-init] run $file"
    mongosh "$MONGO_URI" --quiet --file "$file"
done

echo "[mongo-init] done"
