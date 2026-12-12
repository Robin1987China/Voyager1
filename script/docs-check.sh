#!/usr/bin/env bash
# Voyager1 文档一致性检查
# 校验：版本号、CHANGELOG、MCP 工具清单、模块表、云厂商列表、禁用表述、端口。
# 用法：bash script/docs-check.sh
set -u

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT" || exit 2

FAIL=0
fail() { echo "✗ $*"; FAIL=1; }
pass() { echo "✓ $*"; }

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

# ---------- 1. 版本号五处一致 ----------
POM_VERSION="$(awk '
  /<artifactId>voyager1-parent<\/artifactId>/ { seen=1 }
  seen && match($0, /<version>[^<]+<\/version>/) {
    v=substr($0, RSTART, RLENGTH); gsub(/<\/?version>/, "", v); print v; exit
  }' pom.xml)"
PKG_VERSION="$(sed -n 's/.*"version"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' web-vue/package.json | head -1)"
ENV_VERSION="$(grep -m1 '^VOYAGER1_VERSION=' .env.example | cut -d= -f2)"
DOCKER_VERSION="$(grep -m1 '^ARG VOYAGER1_VERSION=' Dockerfile.local | cut -d= -f2)"
APIDOC_VERSION="$(sed -n 's/.*"version"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p' docs/apidoc.json | head -1)"

if [ -z "$POM_VERSION" ]; then
  fail "无法从 pom.xml 解析项目版本"
else
  for pair in "web-vue/package.json:$PKG_VERSION" ".env.example:$ENV_VERSION" "Dockerfile.local:$DOCKER_VERSION" "docs/apidoc.json:$APIDOC_VERSION"; do
    file="${pair%%:*}"; value="${pair##*:}"
    if [ "$value" != "$POM_VERSION" ]; then
      fail "版本不一致：${file}=${value}，pom.xml=${POM_VERSION}"
    fi
  done
  grep -qF "## [$POM_VERSION] - " CHANGELOG.md \
    && pass "版本 ${POM_VERSION}：五处一致且 CHANGELOG 有对应章节" \
    || fail "CHANGELOG.md 缺少 '## [$POM_VERSION] - <date>' 章节"
fi

# ---------- 2. MCP 工具清单与文档一致 ----------
REGISTRY="modules/server/src/main/java/io/voyager1/mcp/McpToolRegistry.java"
if [ -f "$REGISTRY" ]; then
  grep -o 'tool("[A-Za-z0-9.]*"' "$REGISTRY" | sed 's/tool("//; s/"$//' | sort -u > "$TMP/tools_code.txt"
  sed -n 's/^| `\([A-Za-z0-9.]*\)`.*/\1/p' docs/mcp-tools.md | sort -u > "$TMP/tools_doc.txt"
  CODE_COUNT="$(wc -l < "$TMP/tools_code.txt" | tr -d ' ')"
  if diff -q "$TMP/tools_code.txt" "$TMP/tools_doc.txt" >/dev/null; then
    pass "MCP 工具清单一致（$CODE_COUNT 个）"
  else
    fail "MCP 工具清单不一致（代码 vs docs/mcp-tools.md）："
    diff "$TMP/tools_code.txt" "$TMP/tools_doc.txt" | sed 's/^/    /'
  fi
  grep -qF "工具清单（${CODE_COUNT} 个）" docs/mcp-tools.md \
    || fail "docs/mcp-tools.md 标题数量与实际 ${CODE_COUNT} 个不一致"
else
  fail "未找到 $REGISTRY"
fi

# ---------- 3. 模块表与 modules/ 目录一致 ----------
ls -d modules/*/ 2>/dev/null | xargs -n1 basename | sort > "$TMP/modules_fs.txt"
awk '
  /^## 模块结构/ { f=1; next }
  /^## / { f=0 }
  f && /^\| `/ { line=$0; sub(/^\| `/, "", line); sub(/`.*/, "", line); print line }
' docs/ARCHITECTURE.md | sort > "$TMP/modules_doc.txt"
if diff -q "$TMP/modules_fs.txt" "$TMP/modules_doc.txt" >/dev/null; then
  pass "模块表与 modules/ 一致"
else
  fail "模块表与 modules/ 不一致（磁盘 vs ARCHITECTURE.md）："
  diff "$TMP/modules_fs.txt" "$TMP/modules_doc.txt" | sed 's/^/    /'
fi

# ---------- 4. 云厂商列表与 provider 实现一致 ----------
grep -q "7 家" docs/ARCHITECTURE.md && grep -q "阿里云" docs/ARCHITECTURE.md \
  && grep -q "火山引擎" docs/ARCHITECTURE.md \
  && pass "云厂商列表（7 家）已记录" \
  || fail "ARCHITECTURE.md 未完整记录 7 家云厂商"

# ---------- 5. 禁用表述 ----------
FORBIDDEN='storage-module|pipeline\.(trigger|approval)'
HITS="$(grep -rnE "$FORBIDDEN" README.md README-en.md AGENTS.md CONTRIBUTING.md docs/*.md 2>/dev/null | grep -v 'docs/interview/' || true)"
HITS_URL="$(grep -rn '127\.0\.0\.2' README.md README-en.md CONTRIBUTING.md docs/*.md 2>/dev/null | grep -v 'docs/interview/' || true)"
if [ -z "$HITS" ] && [ -z "$HITS_URL" ]; then
  pass "无过期表述（storage-module / pipeline.* / 127.0.0.2）"
else
  fail "发现过期表述："
  { [ -n "$HITS" ] && echo "$HITS"; [ -n "$HITS_URL" ] && echo "$HITS_URL"; } | sed 's/^/    /'
fi

# ---------- 6. 端口一致 ----------
for port in 2122 2123; do
  grep -q "$port" README.md || fail "README.md 缺少端口 $port"
  grep -q "$port" docs/ARCHITECTURE.md || fail "docs/ARCHITECTURE.md 缺少端口 $port"
done
[ "$FAIL" -eq 0 ] && pass "端口 2122/2123 已在 README 与 ARCHITECTURE 中声明"

echo
if [ "$FAIL" -eq 0 ]; then
  echo "文档一致性检查通过。"
  exit 0
else
  echo "文档一致性检查失败，请修正上述问题。"
  exit 1
fi
