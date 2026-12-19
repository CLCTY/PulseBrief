# PulseBrief — M3E × One UI 9 每日 AI 新闻与文章推荐

一款融合 **Material 3 Expressive (M3E)** 与 **Samsung One UI 9** 设计语言的 Android 原生每日新闻/文章推荐应用。纯本地客户端架构，零后端依赖，支持 **DeepSeek API** 与 **Gemini API（含 Google Search Grounding 实时联网搜索）** 双模型协同策展。

## 核心特性

- **M3E × One UI 9 融合设计**
  - 参考三星 One UI 9 的**大标题可折叠顶栏**：展开时居中大标题 + 充裕留白将卡片推入单手拇指热区，上滑时平滑过渡为左对齐紧凑顶栏并具备弹簧吸附回弹。
  - **One UI 9 分组圆角卡片**：独立圆角卡片、彩色圆形图标徽标、缩进细分割线与宽大易拖动的滑块。
  - **Material 3 Expressive**：基于 `MaterialExpressiveTheme` 与 `MotionScheme.expressive()` 弹簧物理动效、底部悬浮药丸导航栏、Hero 头条大卡与形态变形筛选胶囊。
- **双模型协同推荐引擎**
  - **RSS 订阅源并发抓取**（预置少数派、爱范儿、36氪、阮一峰日志、Hacker News、The Verge、TechCrunch AI、MIT Tech Review，支持自定义增删与开关）+ **Gemini Google Search Grounding** 实时发现热点。
  - **DeepSeek / Gemini 结构化策展**：结合用户兴趣与屏蔽词生成「今日简报（Now Brief）」、中文标题、推荐理由与精选排序；支持自动降级及无 Key 时的 RSS 直连模式。
- **沉浸式阅读器与 AI 伴读**
  - 默认智能提取纯净正文排版，一键切换原网页 WebView。
  - 底部悬浮 **AI 伴读胶囊**：随时切换 DeepSeek / Gemini，支持三句话总结、核心观点拆解、双语翻译与自由追问。
  - 轻点任意段落保存摘录与批注，支持字号/行距/护眼纸张主题自定义。
- **隐私与本地调度**
  - API Key 通过 Android Keystore AES-GCM 加密存储。
  - 内置 `WorkManager` 每日定时自动生成与通知推送。

## 获取安装包

本项目已配置 GitHub Actions 自动构建，每次推送至 `main` 分支都会自动产出 Debug / Release APK，可在仓库的 **Actions** 页面下载 `PulseBrief-debug-apk`。

## 本地构建

```bash
./gradlew assembleDebug
```
