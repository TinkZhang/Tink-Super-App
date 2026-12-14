# Health (健康) · Expanded Weight, Exercise & Diet Module

**Design status** `approved` (v2 · minimal icon-driven layout)

HTML prototype: [docs/ui/drafts/health/index.html](drafts/health/index.html)

## Product Summary

Expands the existing **体重 (Weight)** module into a personal-use **健康 (Health)** module using Google's **Material You (Material 3)** design system and the app's dynamic color theme (`TinkPrimary` teal fallback). Designed with minimal explanatory copy and high icon/number clarity.

### Navigation Structure
- Drawer destination updates from **体重** to **健康**.
- Inside `健康`, a Material 3 `NavigationBar` switches between 4 views:
  1. **总览** — 3 icon+number KPI tiles (`体重` / `力量次数` / `自律天数` with status dots), tonal today's circuit card (pose icons + rep ranges + one-tap `完成打卡`), compact single-row diet fail toggle (`破戒` / `撤销`), and 2026 exercise contribution graph.
  2. **运动** — Compact weekday `FilterChip` selector (`一`–`日`, default Mon/Wed/Fri), segmented 3-phase control (`适应期` / `进阶期` / `强化期`), 3 custom pose-icon circuit tiles (`深蹲` / `俯卧撑` / `平板`), icon rest badges (`⏱` / `🔄`), numbered round toggles (`1`–`4`), one-tap `完成打卡`, top-bar `ⓘ` bottom sheet for progression criteria, and full **GitHub Contribution Graph** (cell date pill shown on tap).
  3. **饮食** — Expressive clean-streak number + 30-day rate pill, one-tap `今日破戒` (`error` / `errorContainer` with Undo snackbar), 4 icon quick-tags (`饮料` / `油炸` / `甜品` / `夜宵`), and clean-vs-fail contribution heatmap.
  4. **体重** — Preserves the existing vertical-rail weight adjuster, `本月`/`全部` trend chart, and history screen.

### Staged Bodyweight Circuit Plan
| 阶段 | 每日轮数 | 深蹲 | 俯卧撑 | 平板支撑 | 休息节奏 |
| --- | --- | --- | --- | --- | --- |
| 第 1–4 周（适应期） | 3 轮 | 12–15 次 | 8–10 次（可降阶） | 20–30 秒 | 动作间休 30 秒，轮间休 90 秒 |
| 第 5–12 周（进阶期） | 3–4 轮 | 15–20 次 | 10–15 次（标准版） | 40–45 秒 | 动作间休 20 秒，轮间休 60–90 秒 |
| 3 个月后（强化期） | 4 轮 | 20–25 次 | 15–20 次 | 60 秒 | 动作间休 15–20 秒，轮间休 60 秒 |

- **进阶判断标准** (in top-bar `ⓘ` sheet): 用标准动作轻松完成当前阶段上限次数，且第二天无明显肌肉酸痛时，可进入下一阶段。
