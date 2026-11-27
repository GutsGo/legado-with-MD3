#!/usr/bin/env python3
"""生成 Compose ImageVector 形式的 Material Symbols 图标包。

数据来源：Google Material Symbols（Apache-2.0）静态 SVG，
https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/<name>/<variant>/24px.svg

流程与仓库 vendor/oxygenx 的取向一致：SVG 先缓存到 vendor/material-symbols/svg，
并写入 sha256 清单；后续生成只读本地文件，不再联网。

用法：
  python3 scripts/gen-material-symbols.py sync     # 日常出入口：fetch + gen + verify（新增图标就跑这个）
  python3 scripts/gen-material-symbols.py fetch    # 只下载/补齐缺失的 SVG（联网）
  python3 scripts/gen-material-symbols.py refresh  # 重下全部 SVG，更新到 Google 最新图形（联网）
  python3 scripts/gen-material-symbols.py gen      # 只生成 Kotlin（离线，改完代码重跑）
  python3 scripts/gen-material-symbols.py verify   # 校验本地 SVG 与 sha256 清单一致
  python3 scripts/gen-material-symbols.py catalog  # 生成 build/generated 下的图标速查页
"""
from __future__ import annotations

import hashlib
import json
import re
import sys
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APP_SRC = ROOT / "app/src/main"
VENDOR = ROOT / "vendor/material-symbols"
SVG_DIR = VENDOR / "svg"
MANIFEST = VENDOR / "manifest.json"
OUT_DIR = APP_SRC / "java/io/legado/app/ui/widget/components/icon/symbols"

BASE_URL = "https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/{name}/{variant}/24px.svg"

# 经典 Material Icons 名在 Symbols 里改过名的少数几例。
ALIASES = {
    "Save": "save",
}

CACHE_TIMEOUT = 20


def camel_to_snake(name: str) -> str:
    name = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name)
    name = re.sub(r"(?<=[A-Za-z])(?=[0-9])", "_", name)
    return name.lower()


def collect_usage() -> dict[str, set[str]]:
    """扫描 app 源码里对 AppSymbols / AppSymbolsFilled 的引用。

    生成集只跟随实际引用，避免把整套 Symbol 编进 APK；前缀负向断言保证
    不会误抓 MiuixIcons / CouiIcons 这类其它引擎的图标。
    """
    usage: dict[str, set[str]] = {}
    patterns = {
        "out": re.compile(r"(?<![A-Za-z0-9_.])AppSymbols\.([A-Za-z0-9_]+)"),
        "filled": re.compile(r"(?<![A-Za-z0-9_.])AppSymbolsFilled\.([A-Za-z0-9_]+)"),
    }
    for kt in APP_SRC.rglob("*.kt"):
        text = kt.read_text(encoding="utf-8", errors="ignore")
        if "AppSymbols" not in text:
            continue
        for style, pattern in patterns.items():
            for match in pattern.finditer(text):
                usage.setdefault(match.group(1), set()).add(style)
    return usage


# 统一取 Outlined（FILL=0），只为需要“选中态”的底栏图标额外生成 Filled（FILL=1）。
FILLED_SYMBOLS = {"home", "library_books", "explore", "rss_feed", "person"}


def fill_policy(styles: set[str]) -> dict[str, str]:
    """默认全部 Outlined；只有显式使用 Filled 出口时才要 Filled。"""
    return {"out": "fill0", "filled": "fill1"}


def wanted_variants(usage: dict[str, set[str]]) -> dict[tuple[str, str], str]:
    """{(symbol_name, variant): 图标名}，同一 symbol 多个变体时取首次出现。"""
    wanted: dict[tuple[str, str], str] = {}
    for icon, styles in sorted(usage.items()):
        symbol = ALIASES.get(icon, camel_to_snake(icon))
        policy = fill_policy(styles)
        for style in sorted(styles):
            wanted.setdefault((symbol, policy[style]), icon)
        if symbol in FILLED_SYMBOLS:
            wanted.setdefault((symbol, "fill1"), icon)
    return wanted


def svg_path(symbol: str, variant: str) -> Path:
    return SVG_DIR / f"{symbol}.{variant}.svg"


def fetch(wanted: dict[tuple[str, str], str], force: bool = False) -> None:
    SVG_DIR.mkdir(parents=True, exist_ok=True)
    manifest: dict[str, str] = {}

    missing: list[tuple[str, str]] = []

    def download(item: tuple[tuple[str, str], str]) -> None:
        (symbol, variant), _icon = item
        target = svg_path(symbol, variant)
        if target.is_file() and not force:
            return
        url = BASE_URL.format(name=symbol, variant="default" if variant == "fill0" else "fill1")
        try:
            with urllib.request.urlopen(url, timeout=CACHE_TIMEOUT) as response:
                target.write_bytes(response.read())
        except urllib.error.HTTPError as error:
            if error.code == 404:
                missing.append(item[0])
                return
            raise

    with ThreadPoolExecutor(max_workers=8) as pool:
        list(pool.map(download, wanted.items()))

    # 只保留当前引用到的 SVG，避免历史遗留文件混进清单
    allowed = {f"{symbol}.{variant}.svg" for symbol, variant in wanted}
    for stale in SVG_DIR.glob("*.svg"):
        if stale.name not in allowed:
            stale.unlink()

    for (symbol, variant) in sorted(wanted):
        file = svg_path(symbol, variant)
        if file.is_file():
            manifest[file.name] = hashlib.sha256(file.read_bytes()).hexdigest()
    MANIFEST.write_text(json.dumps(manifest, indent=2, sort_keys=True) + "\n", encoding="utf-8")

    print(f"SVG 目录: {SVG_DIR}（{len(list(SVG_DIR.glob('*.svg')))} 个文件）")
    if missing:
        print(f"缺失 {len(missing)} 个：Symbols 里多半是另一个名字。")
        print("  处理方式：在脚本 ALIASES 里加 {ComposeName: symbols_name}，或直接改用官方名字后重跑。")
        for symbol in missing:
            print(f"  - {symbol}")
        sys.exit(1)


def verify() -> None:
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
    bad = []
    for name, digest in sorted(manifest.items()):
        file = SVG_DIR / name
        if not file.is_file():
            bad.append(f"{name} 缺失")
        elif hashlib.sha256(file.read_bytes()).hexdigest() != digest:
            bad.append(f"{name} 校验失败")
    if bad:
        print("\n".join(bad))
        sys.exit(1)
    print(f"全部 {len(manifest)} 个 SVG 校验通过")


# ---------------------------------------------------------------- SVG 解析

NUMBER = re.compile(r"-?\d*\.?\d+(?:e-?\d+)?")

CMD_ARGS = {
    "M": 2, "m": 2, "L": 2, "l": 2, "H": 1, "h": 1, "V": 1, "v": 1,
    "C": 6, "c": 6, "S": 4, "s": 4, "Q": 4, "q": 4, "T": 2, "t": 2,
    "A": 7, "a": 7, "Z": 0, "z": 0,
}


def parse_svg(d: str) -> list[tuple[str, list[float]]]:
    """把 SVG path 数据展开成 (命令, 参数列表) 序列，统一为绝对值命令。"""
    tokens = re.findall(r"[MmLlHhVvCcSsQqTtAaZz]|-?\d*\.?\d+(?:e-?\d+)?", d)
    out: list[tuple[str, list[float]]] = []
    index = 0
    command = ""
    cur_x = cur_y = 0.0
    start_x = start_y = 0.0
    prev_ctrl_x = prev_ctrl_y = 0.0
    prev_kind = ""
    while index < len(tokens):
        token = tokens[index]
        if token.isalpha():
            command = token
            index += 1
            if command in "Zz":
                out.append(("Z", []))
                cur_x, cur_y = start_x, start_y
                prev_kind = "Z"
                continue
        elif not command:
            raise ValueError(f"路径缺少命令: {d[:40]}")

        upper = command.upper()
        relative = command.islower()
        argc = CMD_ARGS[command]
        end = index + argc
        nums = [float(tokens[i]) for i in range(index, end)]
        index = end

        if upper == "M":
            x, y = nums
            if relative:
                x += cur_x
                y += cur_y
            out.append(("M", [x, y]))
            cur_x, cur_y = x, y
            start_x, start_y = x, y
            # 后续隐式坐标按 L 处理
            command = "l" if relative else "L"
            prev_kind = "M"
        elif upper == "L":
            x, y = nums
            if relative:
                x += cur_x
                y += cur_y
            out.append(("L", [x, y]))
            cur_x, cur_y = x, y
            prev_kind = "L"
        elif upper == "H":
            x = nums[0] + (cur_x if relative else 0)
            out.append(("L", [x, cur_y]))
            cur_x = x
            prev_kind = "L"
        elif upper == "V":
            y = nums[0] + (cur_y if relative else 0)
            out.append(("L", [cur_x, y]))
            cur_y = y
            prev_kind = "L"
        elif upper == "C":
            x1, y1, x2, y2, x, y = nums
            if relative:
                x1 += cur_x; y1 += cur_y
                x2 += cur_x; y2 += cur_y
                x += cur_x; y += cur_y
            out.append(("C", [x1, y1, x2, y2, x, y]))
            prev_ctrl_x, prev_ctrl_y = x2, y2
            cur_x, cur_y = x, y
            prev_kind = "C"
        elif upper == "S":
            x2, y2, x, y = nums
            if relative:
                x2 += cur_x; y2 += cur_y
                x += cur_x; y += cur_y
            if prev_kind == "C":
                x1 = 2 * cur_x - prev_ctrl_x
                y1 = 2 * cur_y - prev_ctrl_y
            else:
                x1, y1 = cur_x, cur_y
            out.append(("C", [x1, y1, x2, y2, x, y]))
            prev_ctrl_x, prev_ctrl_y = x2, y2
            cur_x, cur_y = x, y
            prev_kind = "C"
        elif upper == "Q":
            x1, y1, x, y = nums
            if relative:
                x1 += cur_x; y1 += cur_y
                x += cur_x; y += cur_y
            out.append(("Q", [x1, y1, x, y]))
            prev_ctrl_x, prev_ctrl_y = x1, y1
            cur_x, cur_y = x, y
            prev_kind = "Q"
        elif upper == "T":
            x, y = nums
            if relative:
                x += cur_x; y += cur_y
            if prev_kind == "Q":
                x1 = 2 * cur_x - prev_ctrl_x
                y1 = 2 * cur_y - prev_ctrl_y
            else:
                x1, y1 = cur_x, cur_y
            out.append(("Q", [x1, y1, x, y]))
            prev_ctrl_x, prev_ctrl_y = x1, y1
            cur_x, cur_y = x, y
            prev_kind = "Q"
        elif upper == "A":
            rx, ry, rot, large, sweep, x, y = nums
            if relative:
                x += cur_x; y += cur_y
            out.append(("A", [rx, ry, rot, large, sweep, x, y]))
            cur_x, cur_y = x, y
            prev_kind = "A"
        else:
            raise ValueError(f"未知命令 {command}")
    return out


def fmt(value: float) -> str:
    return f"{value:g}f"


def kotlin_path(commands: list[tuple[str, list[float]]]) -> list[str]:
    """把绝对命令翻译成 ImageVector PathBuilder DSL 行。"""
    lines: list[str] = []
    for kind, nums in commands:
        shifted = list(nums)
        # viewBox 为 "0 -960 960 960"，把 y 平移到 0..960
        for i in range(1, len(shifted), 2):
            if kind == "A":
                # A 命令参数位置：rx, ry, rot, large, sweep, x, y
                if i == 5:
                    shifted[5] = shifted[5] + 960
            else:
                shifted[i] = shifted[i] + 960
        if kind == "A":
            rx, ry, rot, large, sweep, x, y = shifted
            lines.append(
                "                arcTo("
                f"{fmt(rx)}, {fmt(ry)}, {fmt(rot)}, "
                f"isMoreThanHalf = {str(bool(int(large))).lower()}, "
                f"isPositiveArc = {str(bool(int(sweep))).lower()}, "
                f"x1 = {fmt(x)}, y1 = {fmt(y)})"
            )
        else:
            args = ", ".join(fmt(v) for v in shifted)
            fn = {"M": "moveTo", "L": "lineTo", "C": "curveTo", "Q": "quadTo", "Z": "close"}[kind]
            lines.append(f"                {fn}({args})" if args else f"                {fn}()")
    return lines


def read_svg_paths(file: Path) -> list[tuple[str, bool]]:
    """返回 [(path d, 是否 evenOdd)]。"""
    text = file.read_text(encoding="utf-8")
    result = []
    for tag in re.findall(r"<path\b[^>]*>", text):
        d_match = re.search(r'\bd="([^"]+)"', tag)
        if not d_match:
            continue
        even_odd = 'fill-rule="evenodd"' in tag
        result.append((d_match.group(1), even_odd))
    if not result:
        raise ValueError(f"{file} 未找到 path 元素")
    return result


def gen() -> None:
    usage = collect_usage()
    wanted = wanted_variants(usage)
    outlined: list[tuple[str, str]] = []
    filled: list[tuple[str, str]] = []
    for (symbol, variant), icon in sorted(wanted.items()):
        file = svg_path(symbol, variant)
        if not file.is_file():
            raise SystemExit(
                f"缺少 {file.name}：先运行 python3 scripts/gen-material-symbols.py sync；"
                "若仍缺失说明该名字在 Symbols 里不在，需要补 ALIASES 映射"
            )
        (outlined if variant == "fill0" else filled).append((symbol, icon))

    emit(outlined, OUT_DIR / "AppSymbols.kt", "AppSymbols", "Outlined 风格，FILL=0")
    emit(filled, OUT_DIR / "AppSymbolsFilled.kt", "AppSymbolsFilled", "Filled 风格，FILL=1")
    print(f"生成 {len(outlined)} 个 outlined、{len(filled)} 个 filled 图标")


HEADER = '''package io.legado.app.ui.widget.components.icon.symbols

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 由 `scripts/gen-material-symbols.py` 生成，勿手工编辑。
 *
 * 数据来源：Google Material Symbols（Apache-2.0），{desc}，
 * 24px / 400 字重，viewBox 0 -960 960 960 已平移到 0..960。
 * SVG 原件与 sha256 清单见 `vendor/material-symbols`。
 */
object {obj} {{
'''


def emit(items: list[tuple[str, str]], target: Path, obj: str, desc: str) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    variant = "fill0" if obj == "AppSymbols" else "fill1"
    lines = [HEADER.format(obj=obj, desc=desc), ""]
    for symbol, _icon in items:
        lines.append(f"    private var _{symbol}: ImageVector? = null")
    lines.append("")
    for symbol, icon in items:
        paths = read_svg_paths(svg_path(symbol, variant))
        lines.append(f"    val {icon}: ImageVector")
        lines.append(f"        get() = _{symbol} ?: ImageVector.Builder(")
        lines.append(f'            name = "{icon}",')
        lines.append("            defaultWidth = 24.dp,")
        lines.append("            defaultHeight = 24.dp,")
        lines.append("            viewportWidth = 960f,")
        lines.append("            viewportHeight = 960f,")
        lines.append("        ).apply {")
        for d, even_odd in paths:
            fill_type = "PathFillType.EvenOdd" if even_odd else "PathFillType.NonZero"
            lines.append(f"            path(fill = SolidColor(Color.Black), pathFillType = {fill_type}) {{")
            lines.extend(kotlin_path(parse_svg(d)))
            lines.append("            }")
        lines.append(f"        }}.build().also {{ _{symbol} = it }}")
        lines.append("")
    target.write_text("\n".join(lines).rstrip() + "\n}\n", encoding="utf-8")


CATALOG = ROOT / "build/generated/material-symbols/catalog.html"


def catalog() -> None:
    """生成图标速查页：真实 SVG 预览 + Compose 属性名 + Symbols 名，放进 build/generated。"""
    wanted = wanted_variants(collect_usage())
    CATALOG.parent.mkdir(parents=True, exist_ok=True)
    cards = []
    for (symbol, variant), icon in sorted(wanted.items(), key=lambda item: item[1].lower()):
        text = svg_path(symbol, variant).read_text(encoding="utf-8")
        inner = re.search(r"<svg[^>]*>(.*)</svg>", text, re.S)
        if not inner:
            continue
        body = inner.group(1).replace('fill-rule="evenodd"', 'fill-rule="evenodd"')
        cards.append(
            '<figure><svg viewBox="0 -960 960 960" width="44" height="44" fill="currentColor">'
            f"{body}</svg><figcaption><b>{icon}</b><span>{symbol} · {variant}</span></figcaption></figure>"
        )
    template = """<!doctype html><meta charset="utf-8"><title>AppSymbols 速查</title>
<style>
body{font:14px/1.5 -apple-system,system-ui,sans-serif;margin:24px;color:#1d1b20;background:#fef7ff}
h1{font-size:18px;margin:0 0 4px}p{color:#49454f;margin:0 0 20px}
.grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(104px,1fr));gap:12px}
figure{margin:0;border:1px solid #e8def8;border-radius:12px;padding:12px;text-align:center;background:#fff}
figcaption{margin-top:8px;display:flex;flex-direction:column;gap:2px;word-break:break-word}
figcaption b{font-weight:600;font-size:12px}figcaption span{color:#79747e;font-size:11px}
</style>
<h1>AppSymbols 速查</h1>
<p>共 __COUNT__ 个图标，按 Compose 属性名排序，渲染的是 vendor 里的 Google Symbols 原件。</p>
<div class="grid">__CARDS__</div>
"""
    CATALOG.write_text(
        template.replace("__COUNT__", str(len(cards))).replace("__CARDS__", "\n".join(cards)),
        encoding="utf-8",
    )
    print(f"速查页: {CATALOG}（{len(cards)} 个图标）")


def main() -> None:
    command = sys.argv[1] if len(sys.argv) > 1 else "gen"
    wanted = wanted_variants(collect_usage())
    if command == "sync":
        fetch(wanted)
        gen()
        verify()
    elif command == "refresh":
        fetch(wanted, force=True)
        gen()
        verify()
    elif command == "fetch":
        fetch(wanted)
    elif command == "verify":
        verify()
    elif command == "gen":
        gen()
    elif command == "catalog":
        catalog()
    else:
        raise SystemExit(f"未知命令 {command}")


if __name__ == "__main__":
    main()
