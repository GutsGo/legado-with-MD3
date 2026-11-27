# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Users

重度网文/书籍阅读者：用书源在线看书、管理书架、追踪阅读进度与时长。使用场景覆盖手机与平板，长时间连续阅读，对阅读器核心体验（翻页、净化、书源规则）敏感。仓库维护者即用户本人（个人开源项目），反馈回路直接。

## Product Purpose

Legado with MD3 是开源阅读器「阅读 (Legado)」的 Material Design 3 重构分支：多书源聚合阅读、本地 TXT/EPUB、漫画与有声书增强、详尽的阅读记录统计。成功意味着在保持 Legado 全部书源生态能力的同时，提供更现代、流畅、一致的阅读体验。

## Positioning

相对官方 Legado 的差异机制：Material Design 3 视觉重构 + 预测性返回/共享元素动画 + 漫画阅读、有声书、发现页体验增强；正从传统 View 渐进迁移到 Jetpack Compose（feature-first 结构，长期目标 KMP/CMP）。

## Operating Context

- 首页由「书架 / 发现 / 我的」等主分页组成，首页（Home）分页内含仪表盘区块 + 书源模块 Feed（HorizontalPager 按书源分组切换）。
- 仪表盘区块（最近阅读、阅读统计、最近在读、今日目标、WebDav 备份）可由用户逐项开关（HomeDashboardSection）。
- UI 图标统一走 `AppSymbols`（Lucide 生成物，2px 描边，无实心变体）；组件底座为 GlassCard / AppScaffold / AppText 等。
- 用户验证方式：直接编译 Kotlin，不做打包/真机截图。

## Capabilities and Constraints

- 模块：`:app`、`:modules:book`、`:modules:rhino`；新 UI 用 Compose + M3 + Navigation 3 + Koin。
- 三套 Compose 引擎（Miuix / COUI / Mochi / Oxygen 分支）共享组件底座，颜色/圆角/边框受用户全局设置覆盖（overrideBaseCardCornerRadius、overrideBaseCardBorder、containerOpacity）。
- minSdk 26，JDK 21；核心验证命令见 AGENTS.md。
- 已确认的首页改版方向（2026-11-27）：杂志编辑风视觉世界；阅读优先的信息层级（最近阅读 + 今日目标为主视觉，统计数字并入）；WebDav 备份保留独立卡片但视觉降级。

## Brand Commitments

- 名称 "Legado with MD3"，Material Design 3 风格基因，完全开源无广告。
- 图标语言绑定 Lucide 风格（AppSymbols），不引入 androidx.compose.material.icons 新调用（首页现有 Icons.Default 调用应迁到 AppSymbols）。

## Evidence on Hand

- README.md、AGENTS.md、docs/dev/（feature-first-structure.md、feature-catalog.md、kmp-cmp-modernization.md）。
- 首页实现：app/src/main/java/io/legado/app/ui/main/home/HomeScreen.kt；书源模块 Feed：ui/main/homepage/。

## Product Principles

- 阅读优先：一切首页层级服务于「今天读什么、读了多少」，工具功能不抢主视觉。
- 渐进迁移：改造遵守 feature-first 与既有组件底座，不借机重构无关代码。
- 自定义不破坏：仪表盘区块开关、主题覆盖设置必须继续生效。

## Accessibility & Inclusion

- 交互控件需稳定、可本地化的无障碍名称；装饰性进度图形不暴露裸进度语义（沿用既有合并语义做法）。
