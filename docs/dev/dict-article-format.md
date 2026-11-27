# 词典规则的结构化输出（Dictionary article JSON）

词典规则（`DictRule.showRule`）仍然只返回字符串。两种输出都被支持：

- 返回 HTML：走既有 `HtmlContent` 渲染，行为与之前完全一致（所有历史规则不受影响）。
- 返回结构化 JSON：以 `{` 开头且 `sections` 非空时，`DictViewModel` 解析为 `DictArticle`，
  `DictSheet` 使用 `DictArticleContent` 渲染，提供音标/发音按钮、标签、可折叠分区与词性 chip。

解析器：`app/src/main/java/io/legado/app/ui/dict/DictArticle.kt`，
渲染器：`app/src/main/java/io/legado/app/ui/dict/DictArticleContent.kt`。
解析失败一律回退到 HTML，不会把原始 JSON 文本展示给用户。

## 结构

```json
{
  "word": "design",
  "audio": "https://dict.youdao.com/dictvoice?audio=design&type=2",
  "phonetics": [{"region": "英", "value": "dɪˈzaɪn"}, {"region": "美", "value": "dɪˈzaɪn"}],
  "forms": "复数 designs；过去式 designed",
  "tags": ["CET4", "考研"],
  "sections": [
    {
      "key": "defs",
      "title": "释义",
      "collapsed": false,
      "items": [
        {"kind": "def", "pos": "n.", "text": "设计；方案"},
        {"kind": "def", "lead": "1 [u][c]", "text": "设计；布局", "translation": "the general arrangement"}
      ]
    },
    {"key": "phrs", "title": "词组", "collapsed": false,
     "items": [{"kind": "pair", "term": "design method", "text": "设计方法"}]},
    {"key": "sentences", "title": "双语例句", "collapsed": false,
     "items": [{"kind": "sentence", "text": "They design things.", "translation": "他们设计东西。"}]},
    {"key": "etym", "title": "词源", "collapsed": true,
     "items": [{"kind": "prose", "text": "From Latin designo."}]}
  ]
}
```

## 字段约定

- `word`、`audio`、`forms` 可省略；`audio` 必须是 `http(s)` 开头，否则忽略。
- `phonetics[].value` 不带斜杠，渲染器自行加 `/…/`；`region` 可空。
- `tags` 用于标签 chip，最多显示到横向滚动。
- `sections[].collapsed` 决定默认折叠；展开状态是纯 UI 状态，不写入数据库。
- `items[].kind` 是唯一必需的类型判别字段：
  - `def`：`pos` 变成词性 chip，`lead` 以弱色前缀渲染，`translation` 渲染为第二行灰色英文原释义；
  - `pair`：`term` 加粗，`text` 弱色；
  - `sentence`：`text` 正文，`translation` 灰色译文；
  - `prose`：灰色斜体段落。
- 文本必须是纯文本：渲染器不解析 HTML 标签。规则脚本负责去标签、压缩空白。
- 空 section、空 options、未知 `kind` 会被跳过；全部为空时整页回退为「无结果」。

## 兼容性

- 旧版客户端（无 `DictArticleContent`）会把 JSON 原样当成 HTML 显示，因此结构化规则只应
  交付给已包含本渲染器的构建。
- 规则名（`name`，主键）保持不变时重复导入走 `OnConflictStrategy.REPLACE`，无需先删除。

## 现有实现

- `dictRules-builtin.json`：汉典 + 海词 + 有道 + 必应四条结构化规则，等同于内置资产内容，
  用于已有词库的安装包手动导入。
- `dictRules-youdao-bing.json`：海词 + 有道 + 必应三条的旧交付版本（保留备查）。
- `dictRules-youdao-bing-html.json`：有道 + 必应的 HTML 版本，可在旧构建上使用。
- `app/src/main/assets/defaultData/dictRules.json` 四条内置规则都输出结构化 JSON；
  内置版本号（`DICT_RULE_VERSION`）已上调，老安装包升级后会按名称 REPLACE 重新导入。

汉典（zdic.net）分区映射：基本解释（`#jbjs`，释义 + 「例：」）、详细解释（`#xxjs`，
词性 chip + 读音前缀 + 书证）、国语辞典（`#gyjs`，编号 + 近义/例如）、康熙字典与说文解字
（`prose`，默认折叠）、音韵方言（`pair`）、近反义词（`pair`）。词语页与单字页结构不同，
脚本按 `data-section` 自动切换标题，读音/注音去重后写入 `phonetics`，繁体写入 `forms`。

## 页面缓存

`DictViewModel` 每个分区（tab）各持一个任务；`selectRule` 只在页面未加载时发起请求，
已加载（结构化或 HTML）的页面来回切换不会重复请求。搜索任务按页索引区分，切 tab 不会
取消另一个 tab 正在进行的请求；同一个词重新打开面板且所有页面已加载时直接复用。

## 安全与兜底

规则是可导入的不可信输入，结构化通道按以下边界处理，任何一条不满足都退回 HTML，不影响页面可用性：

- 只处理 `{` 开头且带非空 `sections` 的 JSON；HTML/纯文本/非法 JSON 直接走旧渲染。
- 原始字符串超过 512 KB 不解析；单个字段文本截断到 4000 字符；最多 24 个分区、每分区 60 条。
- 空的 section / item、缺 `title`、未知 `kind` 全部跳过；全部为空视为无结果。
- 文本按纯文本渲染，不解析 HTML 标签，因此规则内容不能注入视图结构或脚本。
- `audio` 只接受 `http://`、`https://`：`file://`、`content://`、`javascript:` 一律丢弃，避免规则把播放器变成读本地文件的入口。
- 解析在 `Dispatchers.IO` 上进行，并被 `runCatching` 包裹：解析器自身异常不会变成页面正文。
- 发音播放器每个组合只保留一个实例，播放结束、出错、组合销毁都会释放；旧实例的回调按实例释放，不会误杀新一次播放。
- 分区展开状态用「下标 + key」作键，规则写出重复 key 时也不会串状态。

### 未覆盖的风险

- 规则 `@js:` 由应用内 Rhino 执行，与其它书源规则同权限，不属于本渲染器的保护范围；只应导入可信来源的规则。
- 结构化通道防注入，但 HTML 回退通道仍按既有 `HtmlContent` 能力渲染（有限标签、无脚本）。
- Release 构建的开源混淆/加固策略是全工程既有策略，本功能未额外添加反调试或完整性校验。
