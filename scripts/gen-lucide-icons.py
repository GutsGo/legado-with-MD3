#!/usr/bin/env python3
"""生成 Compose ImageVector 形式的 Lucide 图标包。

数据来源：Lucide 1.81.0（ISC License），本地 SVG 缓存 + sha256 清单。
ISC 与 GPL-3.0 兼容，没有 Remix Icon License v1.0 那类 copyleft 冲突。

与 Material Symbols 生成的差别：
- Lucide 是**描边**绘制（fill=none / stroke-width=2 / 圆角端点），所以输出
  path(stroke = ..., strokeLineWidth = 2f, strokeLineCap/Join = Round)。
- SVG 里除 <path> 外还有 circle / rect / line / ellipse / polyline / polygon，
  生成时统一折算成 PathBuilder 命令。
- Lucide 没有 fill 变体：选中态靠 tint/颜色区分，不再单独生成 Filled 对象。

用法：
  python3 scripts/gen-lucide-icons.py report  --source <lucide-static 解压目录>
  python3 scripts/gen-lucide-icons.py sync    --source <...> [--workdir ...]
  python3 scripts/gen-lucide-icons.py gen     [--workdir ...] [--out ...] [--final]
  python3 scripts/gen-lucide-icons.py catalog [--workdir ...]
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_WORKDIR = ROOT / "vendor/lucide-icons"
DEFAULT_OUT = ROOT / "app/src/main/java/io/legado/app/ui/widget/components/icon/symbols"

# 语义名沿用 AppSymbols（调用点零改动），值 = Lucide 图标名。
SYMBOL_MAP: dict[str, str] = {
    # --- 高频：默认态 ---
    "Delete": "trash-2",
    "Add": "plus",
    "Check": "check",
    "Close": "x",
    "Refresh": "refresh-cw",
    "Edit": "pencil",
    "Save": "save",
    "PlayArrow": "play",
    "Settings": "settings",
    "Download": "download",
    "Search": "search",
    "ArrowBack": "arrow-left",
    "MoreVert": "more-vertical",
    "KeyboardArrowDown": "chevron-down",
    "Info": "info",
    "Book": "book",
    "Stop": "square",
    "ArrowForward": "arrow-right",
    "CloudDownload": "cloud-download",
    "ExpandMore": "chevron-down",
    "SelectAll": "square-check-big",
    "ContentCopy": "copy",
    "FormatListBulleted": "list",
    "Login": "log-in",
    "GridView": "layout-grid",
    "FindReplace": "search",
    "SwapHoriz": "arrow-left-right",
    "Visibility": "eye",
    "VisibilityOff": "eye-off",
    "Shuffle": "shuffle",
    "Person": "user",
    "RecordVoiceOver": "mic",
    "Pause": "pause",
    "VerticalAlignTop": "arrow-up-to-line",
    "ChevronRight": "chevron-right",
    "Restore": "rotate-ccw",
    "Share": "share-2",
    "Translate": "languages",
    "Upload": "upload",
    "Menu": "menu",
    # --- 中频 ---
    "FolderOpen": "folder-open",
    "TextFields": "type",
    "VerticalAlignBottom": "arrow-down-to-line",
    "History": "history",
    "AutoAwesome": "sparkles",
    "DarkMode": "moon",
    "LightMode": "sun",
    "Lock": "lock",
    "DeleteSweep": "eraser",
    "SkipPrevious": "skip-back",
    "SkipNext": "skip-forward",
    "Speed": "gauge",
    "List": "list",
    "FilterList": "list-filter",
    "Group": "users",
    "VolumeUp": "volume-2",
    "LocationOn": "map-pin",
    "DownloadForOffline": "hard-drive-download",
    "Tune": "sliders-horizontal",
    "Image": "image",
    "Timeline": "git-commit-horizontal",
    "Palette": "palette",
    "Folder": "folder",
    "KeyboardArrowRight": "chevron-right",
    "Code": "code",
    "Bookmark": "bookmark",
    "Groups": "users",
    "FormatColorText": "baseline",
    "ContentPaste": "clipboard",
    "OpenInBrowser": "external-link",
    "SpaceBar": "gap-horizontal",
    "BugReport": "bug",
    "MenuOpen": "panel-right-open",
    "Layers": "layers-2",
    "PlaylistAdd": "list-plus",
    "Chat": "message-square",
    "PhoneAndroid": "smartphone",
    "NoteAdd": "file-plus",
    "Sync": "refresh-cw",
    "AlignHorizontalRight": "align-right",
    "SwapVert": "arrow-up-down",
    "Toc": "list-tree",
    "Timer": "timer",
    "Link": "link",
    "Comment": "message-circle",
    "ArrowDropDown": "chevron-down",
    "CreateNewFolder": "folder-plus",
    "MenuBook": "book-open",
    "Extension": "puzzle",
    "BookmarkAdd": "bookmark-plus",
    "Cloud": "cloud",
    "Block": "ban",
    "Bookmarks": "bookmark",
    "Payment": "credit-card",
    "CleanHands": "hand-heart",
    "Replay": "rotate-ccw",
    "FormatSize": "type",
    "Done": "check",
    "Collections": "images",
    "ArrowDropUp": "chevron-up",
    "Label": "tag",
    "AlignHorizontalLeft": "align-left",
    "CleaningServices": "brush-cleaning",
    "ImportExport": "arrow-left-right",
    "SaveAlt": "download",
    "MyLocation": "locate-fixed",
    "FormatUnderlined": "underline",
    "KeyboardArrowUp": "chevron-up",
    "ExpandLess": "chevron-up",
    "PushPin": "pin",
    "Style": "swatch-book",
    "Checklist": "list-checks",
    "PauseCircleOutline": "circle-pause",
    "Update": "refresh-cw",
    "Remove": "minus",
    "Sell": "tag",
    "BrightnessAuto": "sun-dim",
    "CloudSync": "cloud-sync",
    "KeyboardArrowLeft": "chevron-left",
    "ClearAll": "list-x",
    "FastForward": "fast-forward",
    "Build": "wrench",
    "Lightbulb": "lightbulb",
    "AddCircleOutline": "circle-plus",
    "Minimize": "minimize-2",
    "CalendarMonth": "calendar",
    "Clear": "x",
    "MoreHoriz": "more-horizontal",
    "AccessTime": "clock",
    "Description": "file-text",
    "OpenInNew": "external-link",
    "CheckCircle": "circle-check",
    "InsertDriveFile": "file",
    "AlignHorizontalCenter": "align-center",
    "Merge": "git-merge",
    "Sort": "arrow-up-down",
    "SmartToy": "bot",
    "Star": "star",
    "Headphones": "headphones",
    "Leaderboard": "bar-chart-3",
    "CloudUpload": "cloud-upload",
    "Schedule": "clock",
    "LineWeight": "equal",
    "WbTwilight": "cloud-sun",
    "Dataset": "database",
    "FastRewind": "rewind",
    "BrightnessMedium": "sun-medium",
    "DeleteForever": "trash",
    "SettingsBackupRestore": "refresh-ccw-dot",
    "StrikethroughS": "strikethrough",
    "Lan": "network",
    "FolderZip": "folder-archive",
    "FileDownload": "file-down",
    "FormatListNumbered": "list-ordered",
    "Source": "file-code",
    "ViewCarousel": "gallery-horizontal-end",
    "DisplaySettings": "monitor-cog",
    "ShoppingCart": "shopping-cart",
    "AspectRatio": "square-dimensions",
    "DriveFileRenameOutline": "square-pen",
    "Send": "send",
    "Colorize": "pipette",
    "UnfoldMore": "chevrons-up-down",
    "FormatItalic": "italic",
    "HelpOutline": "circle-help",
    "Face": "smile",
    "Ghost": "ghost",
    "Height": "move-vertical",
    "Crop": "crop",
    "Wifi": "wifi",
    "FullscreenExit": "minimize",
    "Title": "heading",
    "Warning": "triangle-alert",
    "FormatColorFill": "paint-bucket",
    "CollectionsBookmark": "square-bookmark",
    "ExitToApp": "log-out",
    "Fullscreen": "maximize",
    "CallSplit": "split",
    "BarChart": "chart-column",
    "EditNote": "notebook-pen",
    "Subscriptions": "list-video",
    "LocationSearching": "locate",
    "AutoMode": "sparkle",
    "TrackChanges": "crosshair",
    "AutoStories": "book-open",
    "CopyAll": "copy-plus",
    "Rule": "pencil-ruler",
    "BorderColor": "paint-bucket",
    "Animation": "clapperboard",
    "Numbers": "hash",
    "Waves": "waves",
    "PlaylistPlay": "list-video",
    "ArrowRight": "arrow-right",
    "Segment": "line-style",
    "Language": "languages",
    "FormatAlignJustify": "align-justify",
    "RadioButtonUnchecked": "circle",
    "RunningWithErrors": "square-x",
    "Storage": "database",
    "FilterAlt": "filter",
    "TableRows": "rows-3",
    "FormatLineSpacing": "margin-vertical",
    "Compress": "shrink",
    "FormatIndentIncrease": "indent-increase",
    "QueueMusic": "list-music",
    "PictureInPictureAlt": "picture-in-picture-2",
    "Web": "globe",
    "GridOn": "grid-3x3",
    "Brightness6": "eclipse",
    "ArrowLeft": "arrow-left",
    "RepeatOne": "repeat-1",
    "ViewHeadline": "rows-3",
    "Autorenew": "refresh-cw",
    "CropSquare": "square",
    "Highlight": "highlighter",
    "Equalizer": "audio-lines",
    "AutoFixHigh": "wand-2",
    "Repeat": "repeat",
    "ViewAgenda": "rows-2",
    "CropFree": "scan",
    "ImageSearch": "scan-search",
    "UploadFile": "file-up",
    "FileOpen": "file",
    # --- 底栏（Lucide 无实心变体，选中态靠 tint）---
    "Home": "house",
    "LibraryBooks": "library",
    "Explore": "compass",
    "RssFeed": "rss",
}

KAPPA = 0.5522847498

HEADER = '''package io.legado.app.ui.widget.components.icon.symbols

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 由 `scripts/gen-lucide-icons.py` 生成，勿手工编辑。
 *
 * 数据来源：Lucide 1.81.0（ISC License），{desc}，24px 网格、2px 描边、圆角端点。
 * SVG 原件与 sha256 清单见 `vendor/lucide-icons`，许可证见同目录 LICENSE。
 * Lucide 没有实心变体，选中态由 tint 与导航栏指示背景区分。
 */
object {obj} {{
'''


def num(attrs: str, key: str, default: float = 0.0) -> float:
    m = re.search(rf'\b{key}="([^"]+)"', attrs)
    return float(m.group(1)) if m else default


def attr(attrs: str, key: str) -> str | None:
    m = re.search(rf'\b{key}="([^"]+)"', attrs)
    return m.group(1) if m else None


def f(v: float) -> str:
    text = f"{v:.5f}".rstrip("0").rstrip(".")
    return (text or "0") + "f"


# ---------------------------------------------------------------- 图元 -> 命令

def circle_cmds(cx: float, cy: float, rx: float, ry: float) -> list[tuple[str, list[float]]]:
    kx, ky = rx * KAPPA, ry * KAPPA
    return [
        ("M", [cx + rx, cy]),
        ("C", [cx + rx, cy + ky, cx + kx, cy + ry, cx, cy + ry]),
        ("C", [cx - kx, cy + ry, cx - rx, cy + ky, cx - rx, cy]),
        ("C", [cx - rx, cy - ky, cx - kx, cy - ry, cx, cy - ry]),
        ("C", [cx + kx, cy - ry, cx + rx, cy - ky, cx + rx, cy]),
        ("Z", []),
    ]


def rect_cmds(x: float, y: float, w: float, h: float, rx: float, ry: float) -> list[tuple[str, list[float]]]:
    if rx <= 0 or ry <= 0:
        return [
            ("M", [x, y]), ("L", [x + w, y]), ("L", [x + w, y + h]),
            ("L", [x, y + h]), ("Z", []),
        ]
    rx = min(rx, w / 2)
    ry = min(ry, h / 2)
    kx, ky = rx * KAPPA, ry * KAPPA
    return [
        ("M", [x + rx, y]),
        ("L", [x + w - rx, y]),
        ("C", [x + w - rx + kx, y, x + w, y + ry - ky, x + w, y + ry]),
        ("L", [x + w, y + h - ry]),
        ("C", [x + w, y + h - ry + ky, x + w - rx + kx, y + h, x + w - rx, y + h]),
        ("L", [x + rx, y + h]),
        ("C", [x + rx - kx, y + h, x, y + h - ry + ky, x, y + h - ry]),
        ("L", [x, y + ry]),
        ("C", [x, y + ry - ky, x + rx - kx, y, x + rx, y]),
        ("Z", []),
    ]


PATH_CMD_RE = re.compile(r"[MmLlHhVvCcSsQqTtAaZz]")
PATH_NUM_RE = re.compile(r"[+-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?")

# 每条命令的参数个数，用于判断 arc 标志位和隐式重复参数的分组位置。
PATH_ARITY = {"m": 2, "l": 2, "t": 2, "h": 1, "v": 1, "c": 6, "s": 4, "q": 4, "a": 7, "z": 0}


def tokenize_path(d: str) -> list[str]:
    """按 SVG 语法切分 path。

    arc 的 large-arc / sweep 是**两个可紧贴数字的单字符标志**（如 `0 012.277`），
    通用数字正则会把 `012.277` 整个吞掉，导致整条路径参数错位、弧线退化成直线。
    这里按命令参数位置单独消费标志位。
    """
    tokens: list[str] = []
    cmd = ""
    index = 0
    i = 0
    n = len(d)
    while i < n:
        ch = d[i]
        if ch in " \t\r\n,":
            i += 1
            continue
        m = PATH_CMD_RE.match(d, i)
        if m:
            cmd = m.group(0)
            index = 0
            tokens.append(cmd)
            i = m.end()
            continue
        arity = PATH_ARITY.get(cmd.lower(), 2)
        if arity == 0:
            raise ValueError(f"命令 {cmd} 不接受参数: {d[i:i + 12]!r}")
        if cmd.lower() == "a" and index in (3, 4) and ch in "01":
            tokens.append(ch)
            index += 1
            i += 1
            if index == arity:
                index = 0
            continue
        m = PATH_NUM_RE.match(d, i)
        if not m:
            raise ValueError(f"无法解析的 path 片段: {d[i:i + 12]!r}")
        tokens.append(m.group(0))
        index += 1
        i = m.end()
        if index == arity:
            index = 0
    return tokens


def parse_svg(d: str) -> list[tuple[str, list[float]]]:
    """path 的 d 属性 -> 绝对坐标命令。"""
    tokens = tokenize_path(d)
    out: list[tuple[str, list[float]]] = []
    cx = cy = sx = sy = pcx = pcy = 0.0
    prev = ""
    command = ""
    args: list[float] = []

    def flush() -> None:
        nonlocal cx, cy, sx, sy, pcx, pcy, prev
        if not command:
            return
        up = command.upper()
        rel = command.islower()
        n = args
        if up == "Z":
            out.append(("Z", []))
            cx, cy = sx, sy
            prev = "Z"
            return
        if up == "M":
            x, y = n[0], n[1]
            if rel:
                x += cx; y += cy
            out.append(("M", [x, y]))
            cx, cy = sx, sy = x, y
            prev = "M"
            for i in range(2, len(n) - 1, 2):
                x, y = n[i], n[i + 1]
                if rel:
                    x += cx; y += cy
                out.append(("L", [x, y]))
                cx, cy = x, y
                prev = "L"
        elif up == "L":
            for i in range(0, len(n) - 1, 2):
                x, y = n[i], n[i + 1]
                if rel:
                    x += cx; y += cy
                out.append(("L", [x, y]))
                cx, cy = x, y
                prev = "L"
        elif up == "H":
            for v in n:
                x = v + (cx if rel else 0)
                out.append(("L", [x, cy]))
                cx = x
                prev = "L"
        elif up == "V":
            for v in n:
                y = v + (cy if rel else 0)
                out.append(("L", [cx, y]))
                cy = y
                prev = "L"
        elif up == "C":
            for i in range(0, len(n) - 5, 6):
                x1, y1, x2, y2, x, y = n[i:i + 6]
                if rel:
                    x1 += cx; y1 += cy; x2 += cx; y2 += cy; x += cx; y += cy
                out.append(("C", [x1, y1, x2, y2, x, y]))
                pcx, pcy = x2, y2
                cx, cy = x, y
                prev = "C"
        elif up == "S":
            for i in range(0, len(n) - 3, 4):
                x2, y2, x, y = n[i:i + 4]
                if rel:
                    x2 += cx; y2 += cy; x += cx; y += cy
                if prev == "C":
                    x1, y1 = 2 * cx - pcx, 2 * cy - pcy
                else:
                    x1, y1 = cx, cy
                out.append(("C", [x1, y1, x2, y2, x, y]))
                pcx, pcy = x2, y2
                cx, cy = x, y
                prev = "C"
        elif up == "Q":
            for i in range(0, len(n) - 3, 4):
                x1, y1, x, y = n[i:i + 4]
                if rel:
                    x1 += cx; y1 += cy; x += cx; y += cy
                out.append(("Q", [x1, y1, x, y]))
                pcx, pcy = x1, y1
                cx, cy = x, y
                prev = "Q"
        elif up == "T":
            for i in range(0, len(n) - 1, 2):
                x, y = n[i], n[i + 1]
                if rel:
                    x += cx; y += cy
                if prev == "Q":
                    x1, y1 = 2 * cx - pcx, 2 * cy - pcy
                else:
                    x1, y1 = cx, cy
                out.append(("Q", [x1, y1, x, y]))
                pcx, pcy = x1, y1
                cx, cy = x, y
                prev = "Q"
        elif up == "A":
            for i in range(0, len(n) - 6, 7):
                rx, ry, rot, large, sweep, x, y = n[i:i + 7]
                if rel:
                    x += cx; y += cy
                out.append(("A", [rx, ry, rot, large, sweep, x, y]))
                cx, cy = x, y
                prev = "A"
        else:
            raise ValueError(f"未知命令 {command}")

    for token in tokens:
        if re.match(r"[A-Za-z]", token):
            if command:
                flush()
            command = token
            args = []
        else:
            args.append(float(token))
    flush()
    return out


def kotlin_cmds(cmds: list[tuple[str, list[float]]]) -> list[str]:
    lines = []
    for kind, nums in cmds:
        if kind == "A":
            rx, ry, rot, large, sweep, x, y = nums
            lines.append(
                f"                arcTo({f(rx)}, {f(ry)}, {f(rot)}, "
                f"isMoreThanHalf = {str(bool(int(large))).lower()}, "
                f"isPositiveArc = {str(bool(int(sweep))).lower()}, "
                f"x1 = {f(x)}, y1 = {f(y)})"
            )
        else:
            fn = {"M": "moveTo", "L": "lineTo", "C": "curveTo", "Q": "quadTo", "Z": "close"}[kind]
            lines.append(f"                {fn}({', '.join(f(v) for v in nums)})" if nums else f"                {fn}()")
    return lines


ELEMENT_RE = re.compile(
    r"<(path|circle|rect|line|ellipse|polyline|polygon)\b([^>]*?)/?>", re.S
)


def shape_cmds(kind: str, attrs: str) -> list[tuple[str, list[float]]]:
    if kind == "path":
        return parse_svg(attr(attrs, "d") or "")
    if kind == "circle":
        r = num(attrs, "r")
        return circle_cmds(num(attrs, "cx"), num(attrs, "cy"), r, r)
    if kind == "ellipse":
        return circle_cmds(num(attrs, "cx"), num(attrs, "cy"), num(attrs, "rx"), num(attrs, "ry"))
    if kind == "line":
        return [("M", [num(attrs, "x1"), num(attrs, "y1")]),
                ("L", [num(attrs, "x2"), num(attrs, "y2")])]
    if kind == "rect":
        rx = num(attrs, "rx", -1)
        ry = num(attrs, "ry", -1)
        if rx < 0:
            rx = ry if ry >= 0 else 0
        if ry < 0:
            ry = rx
        return rect_cmds(num(attrs, "x"), num(attrs, "y"),
                         num(attrs, "width"), num(attrs, "height"), rx, ry)
    if kind in {"polyline", "polygon"}:
        pts = [float(v) for v in re.findall(r"-?\d*\.?\d+", attr(attrs, "points") or "")]
        cmds: list[tuple[str, list[float]]] = []
        for i in range(0, len(pts) - 1, 2):
            cmds.append(("M" if i == 0 else "L", [pts[i], pts[i + 1]]))
        if kind == "polygon" and cmds:
            cmds.append(("Z", []))
        return cmds
    raise ValueError(kind)


def read_shapes(file: Path) -> list[tuple[list[tuple[str, list[float]]], bool]]:
    """返回 [(命令, 是否填充)]。Lucide 绝大多数是描边，少数字形用 fill=currentColor。"""
    text = file.read_text(encoding="utf-8")
    root_fill = (attr(text.split(">")[0], "fill") or "none").lower()
    result = []
    for m in ELEMENT_RE.finditer(text):
        kind, attrs = m.group(1), m.group(2)
        own_fill = (attr(attrs, "fill") or root_fill).lower()
        filled = own_fill not in {"none", ""}
        result.append((shape_cmds(kind, attrs), filled))
    if not result:
        raise ValueError(f"{file} 没有可解析的图形元素")
    return result


# ---------------------------------------------------------------- 输出

def field(name: str) -> str:
    return "_" + re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")


def emit(items: list[tuple[str, str, Path]], target: Path, obj: str, desc: str) -> None:
    target.parent.mkdir(parents=True, exist_ok=True)
    lines = [HEADER.format(obj=obj, desc=desc), ""]
    for key in dict.fromkeys(k for _n, k, _f in items):
        lines.append(f"    private var {field(key)}: ImageVector? = null")
    lines.append("")
    for name, key, file in items:
        fn = field(key)
        lines.append(f"    val {name}: ImageVector")
        lines.append(f"        get() = {fn} ?: ImageVector.Builder(")
        lines.append(f'            name = "{name}",')
        lines.append("            defaultWidth = 24.dp,")
        lines.append("            defaultHeight = 24.dp,")
        lines.append("            viewportWidth = 24f,")
        lines.append("            viewportHeight = 24f,")
        lines.append("        ).apply {")
        for cmds, filled in read_shapes(file):
            if filled:
                lines.append("            path(fill = SolidColor(Color.Black)) {")
            else:
                lines.append("            path(")
                lines.append("                stroke = SolidColor(Color.Black),")
                lines.append("                strokeLineWidth = 2f,")
                lines.append("                strokeLineCap = StrokeCap.Round,")
                lines.append("                strokeLineJoin = StrokeJoin.Round,")
                lines.append("            ) {")
            lines.extend(kotlin_cmds(cmds))
            lines.append("            }")
        lines.append(f"        }}.build().also {{ {fn} = it }}")
        lines.append("")
    target.write_text("\n".join(lines).rstrip() + "\n}\n", encoding="utf-8")


def icon_files(src: Path) -> Path:
    d = src / "icons"
    if not d.is_dir():
        raise SystemExit(f"{d} 不存在；--source 应指向 lucide-static 解压后的目录")
    return d


def find_icon(src: Path, name: str) -> Path | None:
    p = icon_files(src) / f"{name}.svg"
    return p if p.is_file() else None


def pack_path(workdir: Path, name: str) -> Path:
    return workdir / "svg" / f"{name}.svg"


def collect(src: Path) -> tuple[list[tuple[str, str, Path]], list[str]]:
    items, missing = [], []
    for semantic, name in SYMBOL_MAP.items():
        p = find_icon(src, name)
        if p is None:
            missing.append(f"{semantic} -> {name}.svg")
        else:
            items.append((semantic, name, p))
    return items, missing


def cmd_report(src: Path) -> None:
    items, missing = collect(src)
    print(f"映射 {len(SYMBOL_MAP)} 项，命中 {len(items)}，缺失 {len(missing)}")
    for m in missing:
        print("  缺失:", m)
    if missing:
        sys.exit(1)


def cmd_sync(src: Path, workdir: Path) -> None:
    items, missing = collect(src)
    if missing:
        print("有缺失，先修映射：")
        for m in missing:
            print("  ", m)
        sys.exit(1)
    out = workdir / "svg"
    out.mkdir(parents=True, exist_ok=True)
    manifest, keep = {}, set()
    for _sem, name, path in items:
        dst = pack_path(workdir, name)
        text = path.read_text(encoding="utf-8")
        dst.write_text(text, encoding="utf-8")
        manifest[dst.name] = {"sha256": hashlib.sha256(text.encode("utf-8")).hexdigest()}
        keep.add(dst.name)
    for stale in out.glob("*.svg"):
        if stale.name not in keep:
            stale.unlink()
    (workdir / "manifest.json").write_text(
        json.dumps(manifest, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    lic = src / "LICENSE"
    if lic.is_file():
        (workdir / "LICENSE").write_text(lic.read_text(encoding="utf-8"), encoding="utf-8")
    version = "1.81.0"
    pj = src / "package.json"
    if pj.is_file():
        try:
            version = json.loads(pj.read_text(encoding="utf-8")).get("version", version)
        except json.JSONDecodeError:
            pass
    (workdir / "NOTICE").write_text(
        f"Lucide Icons {version}\nhttps://lucide.dev\nISC License (see LICENSE).\n",
        encoding="utf-8")
    print(f"同步 {len(items)} 个 SVG -> {out}（版本 {version}）")


def cmd_gen(workdir: Path, out: Path, final: bool = False) -> None:
    items = []
    for semantic, name in SYMBOL_MAP.items():
        p = pack_path(workdir, name)
        if not p.is_file():
            raise SystemExit(f"缺少 {p}：先运行 sync --source <lucide 目录>")
        items.append((semantic, name, p))
    prefix = "AppSymbols" if final else "AppLucideSymbols"
    emit(items, out / f"{prefix}.kt", prefix, "描边风格")
    print(f"生成 {len(items)} 个图标 -> {out}/{prefix}.kt")


def snake(name: str) -> str:
    name = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "_", name)
    name = re.sub(r"(?<=[A-Za-z])(?=[0-9])", "_", name)
    return name.lower()


def inline(path: Path, box: str, size: int, stroke: bool) -> str:
    if not path.is_file():
        return ""
    text = path.read_text(encoding="utf-8")
    body = re.search(r"<svg[^>]*>(.*)</svg>", text, re.S)
    if not body:
        return ""
    if stroke:
        head = (f'<svg viewBox="{box}" width="{size}" height="{size}" fill="none" '
                'stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">')
    else:
        head = f'<svg viewBox="{box}" width="{size}" height="{size}" fill="currentColor">'
    return f"{head}{body.group(1)}</svg>"


def cmd_catalog(workdir: Path) -> None:
    target = ROOT / "build/generated/lucide/catalog.html"
    target.parent.mkdir(parents=True, exist_ok=True)
    material = ROOT / "vendor/material-symbols/svg"
    rows, tiles = [], []
    for semantic, name in SYMBOL_MAP.items():
        luc = pack_path(workdir, name)
        mat = material / f"{snake(semantic)}.fill0.svg"
        rows.append(
            f"<tr><th>{semantic}</th>"
            f"<td>{inline(mat, '0 -960 960 960', 24, False)}</td>"
            f"<td>{inline(luc, '0 0 24 24', 24, True)}</td>"
            f"<td>{inline(luc, '0 0 24 24', 40, True)}</td>"
            f"<td class='n'>{name}</td></tr>"
        )
        tiles.append(f'<div class="ic">{inline(luc, "0 0 24 24", 24, True)}{semantic}</div>')

    tpl = """<!doctype html><meta charset="utf-8"><title>Lucide 迁移预览</title>
<style>
body{font:14px/1.5 -apple-system,system-ui,sans-serif;margin:26px;color:#1d1b20;background:#fdfcff}
h1{font-size:18px;margin:0 0 4px}p{color:#49454f;margin:0 0 18px;max-width:880px}
.grid{display:flex;gap:26px;flex-wrap:wrap;align-items:flex-start}
table{border-collapse:collapse;font-variant-numeric:tabular-nums}
th{text-align:left;font-weight:600;padding:6px 12px;border-bottom:1px solid #ece6f0}
td{padding:6px 12px;text-align:center;border-bottom:1px solid #f3eff6}
td.n{font-family:ui-monospace,monospace;font-size:11px;color:#79747e;text-align:left}
.card{border:1px solid #e8def8;border-radius:14px;padding:14px;background:#fff}
.card.dark{background:#1c1b1f;border-color:#3a3840;color:#fff}
.card h2{font-size:12px;margin:0 0 10px;letter-spacing:.04em;text-transform:uppercase;color:#79747e}
.card.dark h2{color:#cac4d0}
.row{display:flex;flex-wrap:wrap;gap:12px;max-width:560px}
.ic{text-align:center;font-size:10px;color:#79747e;width:56px}
.ic svg{display:block;margin:0 auto 4px}
</style>
<h1>Lucide 迁移预览（全量 __COUNT__ 项）</h1>
<p>左列是当前 Material Symbols，中列是替换后的 Lucide（24dp 与 40dp）。Lucide 是 2px 描边 + 圆角端点，
没有实心变体；右侧两块是 24dp 实际观感，深浅各一份，可直接判断线条粗细是否合适。</p>
<div class="grid">
<div class="card"><h2>对照表</h2>
<table><tr><th>属性名</th><th>Symbols</th><th>Lucide 24</th><th>Lucide 40</th><th>Lucide 名</th></tr>
__ROWS__
</table></div>
<div class="card"><h2>24dp 浅色</h2><div class="row">__LIGHT__</div></div>
<div class="card dark"><h2>24dp 深色</h2><div class="row">__DARK__</div></div>
</div>
"""
    html = (tpl.replace("__COUNT__", str(len(SYMBOL_MAP)))
            .replace("__ROWS__", "\n".join(rows))
            .replace("__LIGHT__", "\n".join(tiles))
            .replace("__DARK__", "\n".join(tiles)))
    target.write_text(html, encoding="utf-8")
    print(f"预览页: {target}（{len(SYMBOL_MAP)} 项）")


def kebab(name: str) -> str:
    name = re.sub(r"(?<=[a-z0-9])(?=[A-Z])", "-", name)
    name = re.sub(r"(?<=[A-Za-z])(?=[0-9])", "-", name)
    return name.lower()


def usage_counts() -> dict[str, int]:
    """统计每个 AppSymbols 属性在 app 源码里的调用次数，用于排优先级。"""
    from collections import Counter
    import glob
    counter: Counter[str] = Counter()
    for p in glob.glob(str(ROOT / "app/src/main/java/**/*.kt"), recursive=True):
        try:
            text = Path(p).read_text(encoding="utf-8", errors="ignore")
        except OSError:
            continue
        for m in re.finditer(r"(?<![A-Za-z0-9_.])AppSymbols\.([A-Za-z0-9_]+)", text):
            counter[m.group(1)] += 1
    return counter


def suggest(semantic: str, current: str, universe: set[str]) -> list[str]:
    """只按图标名字元重合给备选，宁缺毋滥：没有同词候选就留空，由 catalog 页人工挑。"""
    tokens = set(kebab(semantic).split("-"))
    cands = [
        n for n in universe
        if n != current and tokens & set(n.split("-"))
    ]
    cands.sort(key=lambda n: (-len(tokens & set(n.split("-"))), len(n), n))
    return (cands[:3] + ["", "", ""])[:3]


def cmd_table(src: Path, out: Path) -> None:
    import csv

    universe = {p.stem for p in icon_files(src).glob("*.svg")}
    counts = usage_counts()
    out.parent.mkdir(parents=True, exist_ok=True)
    with out.open("w", encoding="utf-8-sig", newline="") as fh:
        w = csv.writer(fh)
        w.writerow(["#", "属性名", "当前 Lucide 名", "调用次数", "置信度",
                    "备选1", "备选2", "备选3", "修订为", "备注"])
        for i, (semantic, name) in enumerate(SYMBOL_MAP.items(), 1):
            confidence = "同名" if kebab(semantic) == name else "推测"
            alts = suggest(semantic, name, universe)
            w.writerow([i, semantic, name, counts.get(semantic, 0), confidence, *alts, "", ""])
    print(f"映射表: {out}（{len(SYMBOL_MAP)} 行）")


def cmd_apply(table: Path) -> None:
    """读回修订表，把「修订为」列非空的项写回脚本里的 SYMBOL_MAP。"""
    import csv

    changes: dict[str, str] = {}
    with table.open(encoding="utf-8-sig", newline="") as fh:
        for row in csv.DictReader(fh):
            new = (row.get("修订为") or "").strip()
            if new and new != row["当前 Lucide 名"]:
                changes[row["属性名"]] = new
    if not changes:
        print("没有需要改的项（「修订为」列全空）")
        return
    script = Path(__file__).resolve()
    text = script.read_text(encoding="utf-8")
    applied = 0
    for semantic, new_name in changes.items():
        pattern = re.compile(rf'(\n    "{re.escape(semantic)}": ")([^"]+)(",)')
        new_text, n = pattern.subn(rf"\g<1>{new_name}\g<3>", text)
        if n:
            text = new_text
            applied += 1
        else:
            print(f"  未找到映射行：{semantic}")
    script.write_text(text, encoding="utf-8")
    print(f"已回写 {applied} 项到 {script.name}")


HTML_TPL = """<!doctype html><html lang="zh"><meta charset="utf-8">
<title>图标映射修订表</title>
<style>
:root{--line:#e4dfe8;--muted:#6b6472;--accent:#6b4ea8}
*{box-sizing:border-box}
body{margin:0;padding:18px 22px 60px;font:13px/1.5 -apple-system,system-ui,"PingFang SC",sans-serif;color:#1d1b20;background:#fbfaff}
h1{font-size:17px;margin:0 0 4px}
.sub{color:var(--muted);margin:0 0 14px;max-width:900px}
.bar{position:sticky;top:0;z-index:5;display:flex;gap:10px;align-items:center;flex-wrap:wrap;
  padding:10px 0 12px;background:linear-gradient(#fbfaff 70%,rgba(251,250,255,.75));border-bottom:1px solid var(--line)}
input,button{font:inherit}
#q{flex:1 1 260px;max-width:340px;padding:7px 10px;border:1px solid var(--line);border-radius:8px;background:#fff}
button{padding:7px 12px;border:1px solid var(--line);border-radius:8px;background:#fff;cursor:pointer}
button.primary{background:var(--accent);border-color:var(--accent);color:#fff}
.chip{padding:5px 10px;border:1px solid var(--line);border-radius:99px;background:#fff;color:var(--muted);cursor:pointer;user-select:none}
.chip.on{background:#efe8fb;border-color:#c9b6ee;color:#4f378b}
table{border-collapse:collapse;width:100%;margin-top:10px}
th,td{padding:6px 8px;border-bottom:1px solid var(--line);vertical-align:middle;text-align:left}
th{position:sticky;top:56px;background:#f6f2fc;font-size:12px;color:#4f378b;font-weight:600;z-index:4}
td.num{color:var(--muted);font-variant-numeric:tabular-nums;text-align:right;width:44px}
td.name{font-weight:600;white-space:nowrap}
td.icon{width:44px;text-align:center}
td.old{width:44px;text-align:center;color:#8b8593}
td.cur{width:44px;text-align:center}
svg{display:block;margin:0 auto}
td input{width:170px;padding:5px 7px;border:1px solid var(--line);border-radius:6px;font-family:ui-monospace,monospace;font-size:12px}
td input:focus{outline:2px solid #d3c4ef;border-color:#c9b6ee}
td.note input{width:130px;font-family:inherit}
tr.changed{background:#fff9e8}
tr.changed td.name::after{content:" ●";color:#c58b00;font-size:10px}
tr.hide{display:none}
.alt{display:inline-flex;flex-direction:column;align-items:center;width:40px;margin-right:4px;color:var(--muted);font-size:9px}
.alt span{max-width:40px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.bad{outline:2px solid #ffb4ab;outline-offset:-1px;border-radius:4px}
.miss{color:#ba1a1a;font-size:11px}
.cf{display:inline-block;padding:1px 6px;border-radius:99px;font-size:11px;border:1px solid transparent}
.cf.same{background:#e7f6ec;color:#1c6b34;border-color:#bfe3ca}
.cf.guess{background:#fdf0dc;color:#8a5b00;border-color:#f0d9ae}
#done{position:fixed;right:22px;bottom:22px;padding:10px 16px;border-radius:10px;background:#1d1b20;color:#fff;display:none}
</style>
<h1>图标映射修订表</h1>
<p class="sub">改「修订为」这一列即可，输入框带 Lucide 全库自动补全，填了不存在的名字会标红。改动行会变黄。
点右下角「导出修订 CSV」，把文件放回项目根目录（覆盖 <code>icon-map-review.csv</code> 或改名），我就能回写并重新生成。
灰色列是当前 Material Symbols 原件，用于对比观感。</p>

<div class="bar">
  <input id="q" placeholder="搜索属性名 / 当前图标名，例如 trash、align">
  <span class="chip" id="f-guess">只看推测</span>
  <span class="chip" id="f-empty">只看无备选</span>
  <span class="chip" id="f-changed">只看已改</span>
  <span id="cnt" style="color:#6b6472"></span>
  <button class="primary" onclick="exportCsv()">导出修订 CSV</button>
</div>

<table>
<thead><tr>
  <th>#</th><th>属性名</th><th>旧 Symbols</th><th>当前 Lucide</th><th>修订为 ↓</th>
  <th>备选（点一下即填入）</th><th>备注</th><th>调用</th><th>置信度</th>
</tr></thead>
<tbody>
__ROWS__
</tbody>
</table>

<datalist id="names">__NAMES__</datalist>
<div id="done">已导出，检查浏览器下载目录</div>

<script>
const ICONS = __ICONS__;
function svg(name, size){
  const body = ICONS[name];
  if(!body) return '<span class="miss">无</span>';
  return '<svg viewBox="0 0 24 24" width="'+size+'" height="'+size+'" fill="none" stroke="currentColor" '
       + 'stroke-width="2" stroke-linecap="round" stroke-linejoin="round">'+body+'</svg>';
}
function refresh(tr){
  const inp = tr.querySelector('input[data-role=main]');
  const cell = tr.querySelector('.cur');
  const v = inp.value.trim();
  cell.innerHTML = v ? svg(v, 24) : '';
  cell.classList.toggle('bad', !!v && !ICONS[v]);
  tr.classList.toggle('changed', v !== tr.dataset.cur);
  applyFilter(tr);
}
document.querySelectorAll('tr[data-cur]').forEach(tr=>{
  const inp = tr.querySelector('input[data-role=main]');
  inp.addEventListener('input', ()=>refresh(tr));
  tr.querySelectorAll('.alt').forEach(a=>{
    a.addEventListener('click', ()=>{ inp.value = a.dataset.n; refresh(tr); });
  });
  refresh(tr);
});

const state = {guess:false, empty:false, changed:false, q:''};
function applyFilter(tr){
  const q = state.q;
  const match = !q || tr.dataset.name.toLowerCase().includes(q) || tr.dataset.cur.includes(q)
             || (tr.querySelector('input[data-role=main]').value||'').toLowerCase().includes(q);
  const ok = match
    && (!state.guess   || tr.dataset.cf === '推测')
    && (!state.empty   || tr.dataset.empty === '1')
    && (!state.changed || tr.classList.contains('changed'));
  tr.classList.toggle('hide', !ok);
}
function applyAll(){
  document.querySelectorAll('tr[data-cur]').forEach(applyFilter);
  const shown = [...document.querySelectorAll('tr[data-cur]')].filter(t=>!t.classList.contains('hide')).length;
  document.getElementById('cnt').textContent = '显示 ' + shown + ' / __TOTAL__';
}
document.getElementById('q').addEventListener('input', e=>{ state.q = e.target.value.trim().toLowerCase(); applyAll(); });
[['f-guess','guess'],['f-empty','empty'],['f-changed','changed']].forEach(([id,key])=>{
  const el = document.getElementById(id);
  el.addEventListener('click', ()=>{ state[key] = !state[key]; el.classList.toggle('on', state[key]); applyAll(); });
});
applyAll();

function exportCsv(){
  const rows = [['属性名','当前 Lucide 名','修订为','备注']];
  document.querySelectorAll('tr[data-cur]').forEach(tr=>{
    const inp = tr.querySelector('input[data-role=main]');
    const note = tr.querySelector('input[data-role=note]');
    const v = inp.value.trim();
    if(v !== tr.dataset.cur) rows.push([tr.dataset.name, tr.dataset.cur, v, note.value.trim()]);
  });
  if(rows.length === 1){ alert('还没有改动'); return; }
  const csv = rows.map(r=>r.map(c=>'"'+String(c).replace(/"/g,'""')+'"').join(',')).join('\\r\\n');
  const blob = new Blob(['\\ufeff'+csv], {type:'text/csv;charset=utf-8'});
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob);
  a.download = 'icon-map-edited.csv';
  a.click();
  const done = document.getElementById('done');
  done.style.display = 'block';
  setTimeout(()=>done.style.display = 'none', 2600);
}
</script>
"""


def cmd_html(src: Path, out: Path) -> None:
    material = ROOT / "vendor/material-symbols/svg"
    icons: dict[str, str] = {}
    for p in icon_files(src).glob("*.svg"):
        text = p.read_text(encoding="utf-8")
        m = re.search(r"<svg[^>]*>(.*)</svg>", text, re.S)
        if m:
            icons[p.stem] = m.group(1).replace("\n", " ").strip()

    counts = usage_counts()
    universe = set(icons)
    rows = []
    for i, (semantic, name) in enumerate(SYMBOL_MAP.items(), 1):
        cf = "同名" if kebab(semantic) == name else "推测"
        alts = [a for a in suggest(semantic, name, universe) if a]
        old = material / f"{snake(semantic)}.fill0.svg"
        old_svg = ""
        if old.is_file():
            m = re.search(r"<svg[^>]*>(.*)</svg>", old.read_text(encoding="utf-8"), re.S)
            old_svg = (f'<svg viewBox="0 -960 960 960" width="22" height="22" fill="currentColor">'
                       f'{m.group(1)}</svg>') if m else ""
        alt_html = "".join(
            f'<span class="alt" data-n="{a}" title="{a}">{inline(pack_path(ROOT / "vendor/lucide-icons", a), "0 0 24 24", 18, True)}'
            f'<span>{a}</span></span>'
            for a in alts
        ) or '<span style="color:#a9a3b0">—</span>'
        rows.append(
            f'<tr data-name="{semantic}" data-cur="{name}" data-cf="{cf}" data-empty="{0 if alts else 1}">'
            f'<td class="num">{i}</td><td class="name">{semantic}</td>'
            f'<td class="old">{old_svg}</td>'
            f'<td class="cur">{inline(pack_path(ROOT / "vendor/lucide-icons", name), "0 0 24 24", 24, True)}</td>'
            f'<td><input data-role="main" value="{name}" list="names" spellcheck="false"></td>'
            f'<td>{alt_html}</td>'
            f'<td class="note"><input data-role="note" placeholder="原因"></td>'
            f'<td class="num">{counts.get(semantic, 0)}</td>'
            f'<td><span class="cf {"same" if cf == "同名" else "guess"}">{cf}</span></td>'
            f'</tr>'
        )

    names = "".join(f'<option value="{n}">' for n in sorted(icons))
    html = (HTML_TPL.replace("__ROWS__", "\n".join(rows))
            .replace("__NAMES__", names)
            .replace("__ICONS__", json.dumps(icons, ensure_ascii=False))
            .replace("__TOTAL__", str(len(SYMBOL_MAP)))
)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(html, encoding="utf-8")
    print(f"修订页: {out}（{len(SYMBOL_MAP)} 行，{len(icons)} 个可选图标，{out.stat().st_size / 1024:.0f} KB）")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("command", choices=["report", "sync", "gen", "catalog", "table", "apply", "html"])
    ap.add_argument("--table", type=Path, help="apply 时的修订表路径")
    ap.add_argument("--source", type=Path)
    ap.add_argument("--workdir", type=Path, default=DEFAULT_WORKDIR)
    ap.add_argument("--out", type=Path, default=DEFAULT_OUT)
    ap.add_argument("--final", action="store_true")
    a = ap.parse_args()
    if a.command in {"report", "sync", "table"}:
        if not a.source:
            raise SystemExit(f"{a.command} 需要 --source <lucide-static 目录>")
        if a.command == "report":
            cmd_report(a.source)
        elif a.command == "sync":
            cmd_sync(a.source, a.workdir)
        else:
            cmd_table(a.source, a.out)
    elif a.command == "gen":
        cmd_gen(a.workdir, a.out, a.final)
    elif a.command == "apply":
        if not a.table:
            raise SystemExit("apply 需要 --table <修订表 csv>")
        cmd_apply(a.table)
    elif a.command == "html":
        if not a.source:
            raise SystemExit("html 需要 --source <lucide-static 目录>")
        cmd_html(a.source, ROOT / "build/generated/lucide/review.html")
    else:
        cmd_catalog(a.workdir)


if __name__ == "__main__":
    main()
