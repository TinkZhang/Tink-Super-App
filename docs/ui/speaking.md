# 口语跟读 (Speaking) · 全端侧美式英语韵律熄屏跟读模块

**Design status** `approved` (Option A · Material Icons · 右上角纯图标设置按钮 · 默认美式男声 · 20 场景 1,000 句全量内置)

HTML prototype: [docs/ui/drafts/speaking/index.html](drafts/speaking/index.html)

## Product Summary

将全端侧英语口语韵律（Prosody）熄屏跟读训练模块集成至 `Tink-Super-App`，采用 **Material You (Material 3)** 动态配色（`TinkPrimary #008777`）与标准 **Material Icons**，全量离线内置 **20 大生活场景 · 1,000 句地道日常美式男声（`Andrew` / `Brian`）语音与预烘焙韵律指纹**，全程 0 后端请求、0 流量消耗。

### Approved Design Revisions
- **全页面统一使用 Material Icons**：不使用 Emoji 图标，所有顶栏、底栏、场景分类与操作按钮均采用标准 Material 图标（`Icons.Filled.*` / `Icons.AutoMirrored.Filled.*`）。
- **右上角纯图标设置按钮**：顶栏右侧仅显示 `Icons.Filled.Tune` 纯图标按钮（无文字标签），点击弹出过关分数线（`75 / 80 / 85 / 90` 分）与纠音短提示开关面板。
- **默认美式男声发音**：全部 1,000 条场景示范短句及 9 条短促纠音提示音频均采用自然美式男声（`Andrew (US Male)` / `Brian (US Male)`）。

### Navigation & Layout
- **顶层抽屉入口**：新增 `口语跟读` 导航项（`ScreenSpeaking`，按拼音排序置于 `Connect` 与 `LeetKeeper` 之间），顶层保留抽屉菜单按钮。
- **模块内底部 `NavigationBar`**：`跟读训练`、`场景语料`、`待复习本` 三个标签页；点击任一场景推入二级详情页（`ScreenSpeakingScenario(packId)`，顶栏切换为返回箭头），支持跨 1,000 句全文检索与按场景记忆续练位置。
- **熄屏前台服务**：`SpeakingHandsFreeService`（`mediaPlayback|microphone`）配合 `MediaSession`，支持锁屏连续收音判停、过关自动读下一句及耳机按键跳句/重听。
