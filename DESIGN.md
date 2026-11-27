---
name: Legado with MD3
description: Material Design 3 重构的开源阅读器；组件底座动态取色，首页仪表盘采用「今日头版」编辑排版世界
typography:
  display:
    fontFamily: "跟随用户设置（Miuix TextStyles 映射 M3 角色）"
    fontSize: "32sp"
    fontWeight: 400
  headline:
    fontFamily: "同上"
    fontSize: "24sp"
    fontWeight: 400
  title:
    fontFamily: "同上"
    fontSize: "18sp"
    fontWeight: 500
  body:
    fontFamily: "同上"
    fontSize: "16sp"
    fontWeight: 400
  label:
    fontFamily: "同上"
    fontSize: "13sp"
    fontWeight: 400
rounded:
  compact: "12dp"
  cover: "16dp"
  card: "16dp"
spacing:
  xs: "6dp"
  sm: "10dp"
  md: "16dp"
  lg: "24dp"
---

# Design System: Legado with MD3

## Overview

**Creative North Star: "今日阅读头版"**

整体是 Material Design 3 的阅读器：结构与控件走 M3 标准，品牌表达经由主题化（动态取色、字体可由用户整体替换、圆角/边框可被全局设置覆盖）。首页仪表盘在此底座上叠加编辑排版语言：书封与排版数字是主角，卡内用细规则线做分隔与进度，不用图标缀饰，工具功能收在最淡的卡片里。颜色一律经 `LegadoTheme.colorScheme` 角色解析，禁止写死 hex；图标统一 `AppSymbols`（Lucide 生成物，2px 描边，无实心变体）。

**Key Characteristics:**
- 卡片化的编辑排版块 + 大号排版数字（headline 级加粗）
- 卡内全宽细规则线（2dp）承担分隔与进度（签名动作）
- 单层卡片，禁止卡片套卡片
- 动态取色：主色只承担进度、强调与选中，不铺底
- 顶栏左侧展示今日日期而非页名（标题可由页面覆盖）

## Colors

调色板是动态 Material 角色而不是固定色值：Miuix / COUI / Mochi / Oxygen 四套引擎 + 用户主题覆盖（含夜间、Dynamic Color、卡片透明度 `containerOpacity`）。记录的是角色用法而非色值。

### Primary
- **主题主色**（`colorScheme.primary`）：仅承担进度填充、强调数字/百分比、选中态。不允许大面积铺底。

### Neutral
- **surface 系**（`surface` / `surfaceContainer` / `outlineVariant`）：页面底、容器底、分隔线（竖分隔用 `outlineVariant`）。
- **onSurfaceVariant**：辅助文字（作者、章节、标签、单位）。

### Named Rules
**The One Voice Rule.** 主色在首屏占比极小：只出现在规则线进度、百分比文本和 tonal 按钮上，其余一律中性。

## Typography

**Display/Body Font:** 跟随用户在应用内设置的正文字体（`Typography.kt` 将 Miuix TextStyles 映射为 M3 角色，行高按比例继承），系统字体为兜底。

**Character:** 排版数字是仪表盘的声音：大号（24sp headlineMedium）+ Bold 承载「已读/目标」「累计数据」，说明信息用 label 级 11–13sp 灰阶，形成强对比层级。

### Hierarchy
- **Headline** (headlineMedium 24sp Bold / headlineMediumEmphasized 24sp Medium): 头版书名、今日目标大数字、统计大数字。数字与单位按首基线对齐（`alignBy(FirstBaseline)`），不做 Bottom 近似。
- **Title** (titleMediumEmphasized 16sp / titleSmallEmphasized 14sp): 卡片标题（如 WebDav 卡降级后为 titleSmall 级）。
- **Body** (bodyMedium 16sp / bodySmall 12sp): 作者、章节行。
- **Label** (labelMedium 13sp / labelLarge 14sp): 数字上方图注、区块小标题（The Label-Above Rule）。

### Named Rules
**The Label-Above Rule.** 统计卡内所有标签统一放数值上方（用户指定）：「累计阅读」「阅读时长」「今日阅读目标」「最近 7 天阅读」皆为 labelMedium 灰阶，置于数字行之上。

## Layout

首页仪表盘为单列纵向流，顺序固定：继续阅读头版卡 → 最近阅读记录封面流 → 统计卡（大数字行 + 今日目标 + 最近 7 天迷你柱状图，同一张卡内）→ WebDav 备份卡（默认关闭）。16dp 水平边距，卡片间 12dp，卡内 10–14dp；卡片均为 12dp 圆角 GlassCard；卡内分隔线统一 0.5dp 发丝线。

## Elevation & Depth

以平面分层为主：页面底色与容器底色的 tonal 差异承担层级，容器透明度受用户设置控制。阴影只允许两处：书封（`shadow(6dp, 16dp 圆角)` 柔影，营造「放在桌上」的实体感）与引擎自身的顶栏玻璃效果。装饰性发光、彩色光晕一律不做。

## Shapes

- 首页卡片统一 12dp 圆角（传入 `cornerRadius = 12.dp`；其他卡片默认 16dp，Miuix `CardDefaults.CornerRadius`，受「覆盖卡片圆角」设置控制，Mochi 引擎换连续曲率）。
- 紧凑方卡/菜单裁剪 12dp（`CompactCardCornerRadius`）。
- 书封 12dp 圆角（柔影同形），最近在读小封面 8dp 圆角，不加描边或投影（试过发丝描边+轻投影，用户判定丑并移除）。
- 分隔与进度统一 2dp 直角细线，无圆帽。

## Components

### GlassCard / NormalCard
- **Corner Style:** 16dp（可被全局覆盖）
- **Background:** `surfaceContainer` × 全局容器透明度（GlassCard）或不透明（NormalCard）
- **Shadow Strategy:** 0dp；层级靠 tonal
- **Internal Padding:** 12–16dp；降级工具卡 10–14dp

### HairlineRule（签名组件）
- **Style:** Canvas 规则线；默认 0.5dp 发丝线（卡内分隔、目标进度）；`thickness ≥ 2dp` 时自动转为圆头进度（顶部卡章内进度 4dp）
- **State:** 进度入场用 `animateFloatAsState`；0.5dp 纯装饰不暴露进度条语义（进度由伴随文本表达），4dp 章内进度是可读数据条

### 统计卡（一张容器，内含 ReadStats / 今日目标 / 周图）
- **Layout:** 12dp 圆角 GlassCard，内边距 14dp × 10dp，区块间距 10dp；数字统一 `headlineMedium`（24sp Bold），紧凑优先
- **Order:** 累计数字行 → 0.5dp 规则线 → 今日目标（自带进度线，充当分隔，不再叠线）→ 最近 7 天柱图

### Editorial Stats Row
- **Style:** 无容器；大数字（24sp Bold）+ 单位小字首基线对齐（`alignBy(FirstBaseline)`），label 在数字上方（labelMedium）；两槽间 0.5dp `outlineVariant` 竖线（水平 padding 12dp、高 32dp）
- **State:** 整槽可点（Role.Button）

### Weekly Reading Chart（统计卡内签名组件）
- **Style:** 7 根迷你柱（高 56dp 区、无 Y 轴），>0 用 primary、0 用 surfaceVariant，顶部 3dp 圆角；柱下星期窄标签（labelSmall，locale 化）；上方 labelMedium 图注「最近 7 天阅读」
- **State:** 柱高入场 animateFloatAsState；纯装饰，不暴露进度语义；由「首页组件」开关（`weekly_reading`）控制显隐

### 今日头版（TodayFrontPage，卡内）
- **Style:** 12dp 圆角 GlassCard，内边距 14dp；88dp 书封（12dp 圆角 + 6dp 柔影）+ 书名 headlineMediumEmphasized（≤2 行）+ 作者/章节行 + 章内进度条（4dp 圆头）；右下百分比用 primary 强调
- **Interaction:** 卡内书块点击进入阅读（有 bookUrl 时）；今日目标行尾文字按钮「设定目标」（无图标）

### 顶栏
- **Title:** 页面可覆盖默认页名——首页传今日日期（本地化模式 `home_app_bar_date_pattern`，zh："M月d日 EEEE"），其余页面保持页名
- **Actions:** 合并为单个 MoreVert 菜单（模块管理、首页组件、书源分组切换）

## Do's and Don'ts

### Do:
- **Do** 颜色全部经 `LegadoTheme.colorScheme` 角色取用；图标全部 `AppSymbols`/`AppIcons`（Lucide，2px 描边）。
- **Do** 分隔与进度优先用 2dp 细规则线；数据用「大数字 + 下方图注」。
- **Do** 新 Compose 屏遵守 UDF/MVI 与既有组件底座（AppScaffold、AppText、GlassCard）。

### Don't:
- **Don't** 卡片套卡片；同一屏不要出现「图标 + 标题」的工具卡阵列。
- **Don't** 新增 `androidx.compose.material.icons` 调用；Lucide 无实心变体，不为强调引入 fill。
- **Don't** 写死色值或给文本用纯灰（辅助文字从角色取 `onSurfaceVariant`）；不做发光进度条、进度环等装饰化数据图形。
