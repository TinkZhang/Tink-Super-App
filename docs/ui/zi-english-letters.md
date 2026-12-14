# 识字 · 英语字母 A-Z 学习与导弹游戏

**Design status** `approved`

HTML prototype: [docs/ui/drafts/zi-english-letters/index.html](drafts/zi-english-letters/index.html)

## Product Summary

- Adds a local-only **「英语字母 A-Z」** function inside the existing **识字** module (no backend or `api-contract` changes).
- Stores per-letter A–Z progress (`read`, `write`, `weak/needs review`) and game progression locally via `SharedPreferences`.
- **Entry & Hub**:
  - Adds a tonal **「英语字母 A-Z」** entry card on `ZiScreen` right below **「汉字掉落测试」**.
  - Opens an English Letters Hub showing local progress (`会读 X/26`, `会写 X/26`, `待巩固`), the 3 mode cards, and a tappable 26-letter A–Z status grid.
- **Mode 1 · 读字母 (Read)**:
  - Randomly shows a single cased letter by default (`随机单字`, randomly uppercase or lowercase), with chips to switch to `大小写 Aa`, `仅大写`, or `仅小写`.
  - Recognizes the child's voice offline and celebrates correct hits while updating local progress.
  - Includes a speaker button to play standard English pronunciation via on-device `TextToSpeech`.
- **Mode 2 · 写字母 (Write)**:
  - Speaks a random letter via on-device English `TextToSpeech` (with replay and an optional faint trace hint toggle).
  - Provides an English **四线三格 (4-line, 3-space)** handwriting canvas recognized on-device via ML Kit Digital Ink (`EN_US`).
  - Defaults to `不限大小写` (accepts either uppercase or lowercase), with chips to switch to `写大写 A-Z` or `写小写 a-z`.
- **Mode 3 · 字母导弹游戏 (Game Mode)**:
  - Fullscreen portrait 8-bit pixel-art space defense game matching **「汉字掉落测试」**, with local Solar System/space defense waves, speed selector, and case mode (`大写` / `小写` / `混合`).
  - **Strict letter-only offline voice recognition**: downloads an on-device Sherpa-ONNX English streaming Zipformer INT8 model (`sherpa-onnx-streaming-zipformer-en-20M-2023-02-17`) with `modified_beam_search` letter hotwords, noise/energy gating, and strict single-letter utterance matching (rejecting non-letter chatter and sentences).
  - **Missile animation**: on a correct letter voice match, locks onto the falling letter tile, aims the bottom defense turret, fires an animated pixel homing missile with flame trail, and detonates the target in pixel fireworks with combo score and 8-bit sound effects.
  - Missed letters are saved locally to the weak/review list.
