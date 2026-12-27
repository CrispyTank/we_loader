#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.0.2"
TAG="v${VERSION}"
JAR="dist/we-loader-${VERSION}.jar"
DIST_ZIP="dist/WE-Loader-${VERSION}-dist.zip"

[ -f ACCESS.local.env ] || { echo "FAIL: 缺少 ACCESS.local.env"; exit 1; }
set -a
# shellcheck disable=SC1091
. ./ACCESS.local.env
set +a
[ -n "${GITHUB_TOKEN:-}" ] || { echo "FAIL: GITHUB_TOKEN 未设置"; exit 1; }

for f in "$JAR" "$DIST_ZIP"; do
  [ -f "$f" ] || { echo "FAIL: 缺少可运行件 $f"; exit 1; }
done

API="https://api.github.com"
AUTH=(-H "Authorization: Bearer ${GITHUB_TOKEN}" -H "Accept: application/vnd.github+json")

echo "==> 检查 Release ${TAG}"
EXISTING=$(curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/tags/$TAG" || true)
RELEASE_ID=$(echo "$EXISTING" | python3 -c "import sys,json;
try:
  d=json.load(sys.stdin); print(d.get('id',''))
except Exception:
  print('')")

BODY="WE Loader ${VERSION}（补丁版）修复 PCL2 把本地库条目当远程 maven 下载导致的 404。

## 本批变更
- 加载器 jar 预置到分发包 \`libraries/io/weloader/we-loader/${VERSION}/\` 本地镜像，PCL2 本地命中即跳过下载；libraries 条目不再携带远程 URL。
- agent 参数改用 PCL2 识别的占位符 \`\${libraries_directory}\` / \`\${pure_directory}\`（旧版 \`\${version_directory}\` 未被识别会原样保留）。
- mainClass 沿用原版 \`net.minecraft.client.main.Main\`，加载器经 \`-javaagent\` 在 premain 阶段挂载，MC Main 随后继续运行。
- 补门禁/单测：artifact.path 指向的 jar 存在于本地镜像、无远程 URL、占位符合法、主 jar 清单 Premain/Agent-Class 齐全。

## 安装方式
解压 \`WE-Loader-${VERSION}-dist.zip\`，把其中的 \`versions/\` 与 \`libraries/\` 两个目录一并覆盖到启动器游戏根目录（.minecraft），前置 1.20.1 原版资产与 JDK 17；详见 wiki 包与 README。"

if [ -z "$RELEASE_ID" ]; then
  echo "==> 创建 Release ${TAG}"
  PAYLOAD=$(python3 -c "import json,sys;
print(json.dumps({'tag_name':'$TAG','name':'WE Loader $VERSION','body':'''$BODY''','target_commitish':'main','draft':False,'prerelease':False}))")
  RESP=$(curl -s "${AUTH[@]}" -X POST "$API/repos/$REPO/releases" -d "$PAYLOAD")
  RELEASE_ID=$(echo "$RESP" | python3 -c "import sys,json; print(json.load(sys.stdin).get('id',''))")
  [ -n "$RELEASE_ID" ] || { echo "FAIL: 创建 Release 失败: $RESP"; exit 1; }
else
  echo "==> Release ${TAG} 已存在 (id=$RELEASE_ID)，追加/覆盖资产"
fi

upload_asset() {
  local file="$1"
  local name
  name="$(basename "$file")"
  local size
  size="$(stat -c%s "$file")"
  echo "==> 上传资产 $name (${size} bytes)"
  # 若同名资产已存在则先删除
  ASSET_ID=$(curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/$RELEASE_ID/assets" \
    | python3 -c "import sys,json;
name='$name'
for a in json.load(sys.stdin):
  if a['name']==name: print(a['id']); break")
  if [ -n "${ASSET_ID:-}" ]; then
    curl -s "${AUTH[@]}" -X DELETE "$API/repos/$REPO/releases/assets/$ASSET_ID" >/dev/null
  fi
  curl -s "${AUTH[@]}" -X POST \
    -H "Content-Type: application/octet-stream" \
    --data-binary "@$file" \
    "https://uploads.github.com/repos/$REPO/releases/$RELEASE_ID/assets?name=$name" \
    | python3 -c "import sys,json; d=json.load(sys.stdin); print('   asset:', d.get('name'), d.get('size'), 'bytes')"
}

upload_asset "$JAR"
upload_asset "$DIST_ZIP"

echo "==> Release URL:"
curl -s "${AUTH[@]}" "$API/repos/$REPO/releases/$RELEASE_ID" \
  | python3 -c "import sys,json; print(json.load(sys.stdin).get('html_url',''))"
