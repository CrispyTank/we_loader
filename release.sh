#!/usr/bin/env bash
# 发布脚本：用 ACCESS.local.env 的 GITHUB_TOKEN 经 GitHub REST API 创建 Release 并挂可运行件。
# 离线构建不依赖本步骤；wiki/source 包留在 dist/，不挂 Release。
# 用法：./release.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

REPO="CrispyTank/we_loader"
VERSION="2.5.1-beta.2"
TAG="v${VERSION}"
PRERELEASE=true
PRERELEASE_PY=True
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

BODY="WE Loader ${VERSION}（预发布 prerelease）：修复日志接线（目录/版本），打通 intermediary→obf 类名解析。

## 本批变更
- 日志接线修复：游戏目录优先 JVM 系统属性（\`weloader.gameDir\`/\`gameDir\`/\`minecraft.gameDirectory\`/\`minecraft.gameDir\`），其次 agent/main 参数 \`--gameDir\` 覆盖接缝，回退 user.dir；装配阶段 \`CompatRegistry.setPaths\` 拿到真实 gameDir 后重接日志接收器，不再写到工作目录。日志文件名版本取自加载器 jar Manifest \`Implementation-Version\`，回退 \`weloader.version\` 属性，不再出现 dev。四级 DEBUG/INFO/WARN/ERROR 全部落盘；文件失败降级仅控制台并留痕，不打断启动。
- 映射解析落地：新增 \`MappingsLoader\`/\`MappingRegistry\`，本地优先装载 intermediary tiny v2（离线不联网，取不到登记空模型安全降级留痕）；模组类加载父委派在未命中且类名为 intermediary 形态（\`class_\\d+\`）时翻译成 obf 内部名再从父加载器加载；入口类名走同一翻译入口。字段/方法翻译门面已暴露，字节码内联引用与反射成员名翻译属后续 C 类缺口。

## 残余与边界
- 无头 1.20.1 真实 MC JVM 内到达标题屏，WE 按钮/图标正常挂载；5 个第三方模组仍未功能生效：\`create\` 缺 forge 依赖隔离；\`mezz_config\`/\`jei\`/\`sodium\` 在反射 eagerly 解析方法/构造器 intermediary 形参类型时仍抛 NoClassDefFoundError（该翻译触点与字节码级重写属后续 C 类缺口）；\`iris\` 仅可选 ModMenu 入口加载，渲染通道未接线。真机注入、渲染、世界机制及字节码级重写仍待实机复核。intermediary→named→obf 三向联接的 named↔obf 段本轮未实现。
- 本 Release 为预发布（prerelease），不建议用于生产存档；wiki/source 包留在 dist/，不挂 Release。

## 安装方式
解压 WE-Loader-${VERSION}-dist.zip，把其中的 versions/ 与 libraries/ 两个目录一并覆盖到启动器游戏根目录（.minecraft），前置 1.20.1 原版资产与 JDK 17；详见 wiki 包与 README。"

# 说明：本 Release 只挂可运行主 jar 与 dist 分发包；wiki/source 压缩包留在 dist/，不挂 Release。

export VERSION TAG BODY PRERELEASE_PY

if [ -z "$RELEASE_ID" ]; then
  echo "==> 创建 Release ${TAG}"
  PAYLOAD=$(python3 -c "import os,json;
print(json.dumps({'tag_name':os.environ['TAG'],'name':'WE Loader '+os.environ['VERSION'],'body':os.environ['BODY'],'target_commitish':'main','draft':False,'prerelease':os.environ['PRERELEASE_PY']=='True'}))")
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
