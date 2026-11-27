---
version: 1
slug: "io-legado-app-ui-main-home-homescreen-kt-bad2e72e"
primary_target: "app/src/main/java/io/legado/app/ui/main/home/HomeScreen.kt"
related_targets: []
---

# Surface brief: 首页仪表盘 (HomeScreen)

## Scope & Mode

Home 分页的仪表盘区块（最近阅读 / 统计 / 最近在读 / 今日目标 / WebDav 备份）。Mode: Operate。

## Audience & Job

重度阅读者打开 App 的第一屏；任务 = 一眼拿到「在读什么、读到哪、今天读了多少」，顺手进入阅读或编辑目标。

## Constraints

- 保留全部现有交互与区块开关（HomeDashboardSection、HomeIntent 不变）。
- Material 3 结构与组件；图标走 AppSymbols（Lucide）；颜色经 LegadoTheme 角色，不写死 hex。
- 不打包、不截图验证；以 Kotlin 编译为准。
- WebDav 备份保留独立卡片，视觉降级。

## Direction contract

THESIS: 首页是一张「今日阅读头版」——书封与排版数字是头版主角，工具退到页脚；拒绝的默认是图标+标题的设置卡阵列。

OWN-WORLD: 纸面中性色调（主题 surface 角色），主色只承担进度线与数字强调；全宽 hairline 规则线做分隔与进度（签名动作：编辑风规则线进度，替代进度环）；大号 tabular 排版数字；无嵌套卡片、无图标缀饰的容器卡。

STORY: 打开即知今天读什么、读到哪、已读多少分钟、离目标多远；读完量与时长作为第二层大数字行；最近在读封面横排承上启下；WebDav 备份在末尾安静可用。

FIRST VIEWPORT: 无容器的头版块——左侧 88dp 书封（16dp 圆角、柔影），右侧书名大字（headline 级）+ 作者 + 章节行；书行下一条细线进度（章内进度）；紧接今日目标行：大数字「已读 / 目标 分钟」+ 全宽 hairline 进度线，行尾编辑入口；统计并入其下的大数字行（竖 hairline 分隔，无卡）；最近在读封面横排；WebDav 淡卡收尾。

FORM: pinned 杂志编辑风（用户从方向问询中锁定：「大号标题+书封做主视觉，弱化卡片边框，靠排版和留白撑质感」）。seed: none (pinned)

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.

## Unresolved decisions

- 无（方向、信息取舍、备份卡处理均已经用户确认）。
