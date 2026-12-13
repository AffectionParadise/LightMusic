// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/letterpress/stage.mjs
// 活字 Letterpress：从 Aria 的 LetterpressVisualizer.js + letterpress.css 提取的
// 独立 Folium 歌词样式。原实现 Copyright (c) Aria contributors, AGPL-3.0。
// 这里只保留舞台、纸页、字盘与排版逻辑，外接 Folia 的歌词/时钟。

import {LetterpressVisualizer} from './letterpress-bundle.mjs';

const CSS = "/* ============================================================\n   letterpress.css — 「活字 Letterpress」歌词视觉\n   设计规范见 docs/歌词模式视觉规范.md「活字」一节。\n   结构：深底 → 色纸（非对称矩形，段落情绪定色）→ 巨物压印 + 版心大字\n   ============================================================ */\n\n/* —— 容器显隐（镜像 view-tunnel 的规则） —— */\n.player-container.view-letterpress,\n.preview-player.view-letterpress {\n    position: relative;\n    overflow: hidden;\n    padding: 0 !important;\n    width: 100%;\n    height: 100%;\n}\n\n/* ★ 2026-10-05：必须同时藏掉**整列播放器**（.player-controls-wrapper）。\n   原先只藏了歌词区，靠舞台的不透明底 (#0e0e10) 把播放列盖住；一旦 MV 在播，\n   mv.css 的「舞台级深底透明化」规则（body.mv-bg-on .visualizer-stage-letterpress）\n   会把那个底变成 transparent（目的正是露出 MV），于是被底盖住的封面 / 歌曲信息 /\n   控制区当场穿帮露出来 —— 用户报的「活字放 MV 时底下有默认模式的左侧播放器」。\n   pv / tempera / dimension / tunnel 全都是显式 display:none 整列（见 pv.css:18-21、\n   pv-tunnel.css:22-23、viewmode.css:881-888），本模式改为与它们同构：\n   非 MV 场景零视觉变化（那列本来就被不透明底遮着），MV 场景不再穿帮。\n   ⚠ 用 display:none 而不是 visibility/opacity —— 后两者仍占 340~420px 的 flex 宽度。 */\n.player-container.view-letterpress .player-controls-wrapper,\n.player-container.view-letterpress .lyrics-area-wrapper,\n.preview-player.view-letterpress .cover-area,\n.preview-player.view-letterpress .preview-cover-area,\n.preview-player.view-letterpress .lyrics-container,\n.preview-player.view-letterpress .preview-lyrics-container,\n.preview-player.view-letterpress .scroll-container,\n.preview-player.view-letterpress .preview-lyrics-scroll,\n.preview-player.view-letterpress .preview-wireframes {\n    display: none !important;\n}\n\n.player-container.view-letterpress .top-action-buttons {\n    z-index: 30;\n}\n\n\n/* ============================================================\n   v3 版式：A/B 双纸交叉淡入 + 反字字盘 + 逐行 hero 巨物\n   字体/字号跟随全局设置：--vis-font-family（模式档）→ --app-font-family（全局）\n   ============================================================ */\n.visualizer-stage-letterpress {\n    position: absolute;\n    inset: 0;\n    overflow: hidden;\n    background: #0e0e10;\n    perspective: 1400px;\n    /* ★ !important 必须保留（同 neon.css）：210-color-multilang 注入的\n       `.player-container *` (0-1-1) 会压过本规则并使活字字体档失效，\n       且其 var(--app-font-family) 无 fallback、缺失时断链到默认衬线 */\n    font-family: var(--vis-font-family, var(--app-font-family, \"PingFang SC\", \"Microsoft YaHei\", sans-serif)) !important;\n    /* 字号：优先模式档的 px 值（设置面板可调），否则按视口宽自适应 */\n    /* ★ 基准 4.6vw（v3 尺寸，用户确认合适）；外观面板乘数（0.5~2.0x）经\n       --lp-font-scale 作用其上。 */\n    --lp-main-size: calc(clamp(26px, 4.6vw, 92px) * var(--lp-font-scale, 1));\n    /* fitBody 缩放 .lp-paper 的 font-size，主/译/巨物以 em 跟随（翻译不再独立于主字号） */\n}\n/* 舞台的暗底加一层印刷台质感（细密网点，极低对比） */\n.visualizer-stage-letterpress::before {\n    content: '';\n    position: absolute;\n    inset: 0;\n    background-image: radial-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px);\n    background-size: 4px 4px;\n    pointer-events: none;\n}\n\n/* —— 纸页（A/B 两张，交叉淡入；is-active 的那张在上） —— */\n.lp-paper {\n    position: absolute;\n    font-size: var(--lp-main-size);\n    display: flex;\n    flex-direction: column;\n    justify-content: center;\n    padding: 4% 5%;\n    box-sizing: border-box;\n    border-radius: 3px;\n    overflow: hidden;   /* 巨物/翻译不出纸页边界 */\n    box-shadow: 0 30px 80px rgba(0, 0, 0, 0.55);\n    opacity: 0;\n    transform: translateY(2.2%) scale(0.985);\n    transition: opacity 0.55s ease, transform 0.7s cubic-bezier(0.22, 1, 0.36, 1),\n                left 0.7s cubic-bezier(0.22, 1, 0.36, 1), top 0.7s cubic-bezier(0.22, 1, 0.36, 1),\n                width 0.7s cubic-bezier(0.22, 1, 0.36, 1), height 0.7s cubic-bezier(0.22, 1, 0.36, 1),\n                background-color 0.9s ease;\n    pointer-events: none;\n    z-index: 1;\n}\n.lp-paper.is-active {\n    opacity: 1;\n    transform: none;\n    z-index: 2;\n}\n/* 纸张纤维压纹 */\n.lp-paper::before {\n    content: '';\n    position: absolute;\n    inset: 0;\n    background:\n        repeating-linear-gradient(0deg, rgba(0, 0, 0, 0.022) 0 1px, transparent 1px 3px),\n        repeating-linear-gradient(90deg, rgba(0, 0, 0, 0.016) 0 1px, transparent 1px 4px);\n    pointer-events: none;\n}\n\n/* 三档纸色 × 多款变体（段序轮换）：米白/浅金/暖白 × 灰青/灰绿/灰蓝/灰紫 × 炭黑/黛紫/墨绿\n   ★ 亮纸角落「钤印」：一枚小方章（accent 色），活字印品的落款语言 */\n.lp-paper-bright   { background: #f2ead8; --lp-ink: #26241f; --lp-ink-dim: rgba(38, 36, 31, 0.55); --lp-accent: #c2452d; }\n.lp-paper-bright2  { background: #efe4cc; --lp-ink: #2b2620; --lp-ink-dim: rgba(43, 38, 32, 0.55); --lp-accent: #b8860b; }\n.lp-paper-bright3  { background: #f6efe6; --lp-ink: #33302a; --lp-ink-dim: rgba(51, 48, 42, 0.55); --lp-accent: #b0533a; }\n.lp-paper-neutral  { background: #57646a; --lp-ink: #f2f4f2; --lp-ink-dim: rgba(242, 244, 242, 0.5); --lp-accent: #ffd166; }\n.lp-paper-neutral2 { background: #5a6b5f; --lp-ink: #f2f4f0; --lp-ink-dim: rgba(242, 244, 240, 0.5); --lp-accent: #f0d98c; }\n.lp-paper-neutral3 { background: #4f5f70; --lp-ink: #eef2f6; --lp-ink-dim: rgba(238, 242, 246, 0.5); --lp-accent: #8ecaff; }\n.lp-paper-neutral4 { background: #5f5a6b; --lp-ink: #f2f0f4; --lp-ink-dim: rgba(242, 240, 244, 0.5); --lp-accent: #ffb3c8; }\n.lp-paper-dark     { background: #23252d; --lp-ink: #f2f4f2; --lp-ink-dim: rgba(242, 244, 242, 0.5); --lp-accent: #8ecaff; }\n.lp-paper-dark2    { background: #2a2430; --lp-ink: #f0ecf4; --lp-ink-dim: rgba(240, 236, 244, 0.5); --lp-accent: #c9a0ff; }\n.lp-paper-dark3    { background: #1f2a2b; --lp-ink: #ecf4f2; --lp-ink-dim: rgba(236, 244, 242, 0.5); --lp-accent: #7fd4c0; }\n\n/* —— 30 款版式（段序确定性轮换）：非对称 / 大留白 / 电影宽幅 / 角落构图 / 斜置 ——\n   斜置用独立 rotate 属性，不与入场 transform 冲突；底部最深 94%，控制栏 z-index 更高 —— */\n.lp-layout-duo { left: 8%; top: 14%; width: 84%; height: 58%; text-align: center; }\n.lp-layout-poster { left: 10%; top: 12%; width: 56%; height: 60%; text-align: left; }\n.lp-layout-note { left: 30%; top: 22%; width: 62%; height: 40%; text-align: right; }\n.lp-layout-banner { left: 6%; top: 30%; width: 88%; height: 32%; text-align: center; }\n.lp-layout-banner-high { left: 8%; top: 10%; width: 84%; height: 30%; text-align: center; }\n.lp-layout-banner-low { left: 8%; top: 44%; width: 84%; height: 30%; text-align: center; }\n.lp-layout-ribbon { left: 14%; top: 40%; width: 72%; height: 26%; text-align: center; }\n.lp-layout-strip { left: 4%; top: 46%; width: 92%; height: 26%; text-align: center; }\n.lp-layout-poster-wide { left: 6%; top: 14%; width: 66%; height: 60%; text-align: left; }\n.lp-layout-poster-right { left: 34%; top: 12%; width: 56%; height: 60%; text-align: right; }\n.lp-layout-canvas { left: 8%; top: 12%; width: 84%; height: 58%; text-align: center; }\n.lp-layout-note-left { left: 8%; top: 22%; width: 62%; height: 40%; text-align: left; }\n.lp-layout-card { left: 22%; top: 30%; width: 56%; height: 44%; text-align: center; }\n.lp-layout-ticket { left: 14%; top: 34%; width: 72%; height: 36%; text-align: center; }\n.lp-layout-pillar-left { left: 8%; top: 14%; width: 40%; height: 58%; text-align: left; }\n.lp-layout-pillar-right { left: 52%; top: 14%; width: 40%; height: 58%; text-align: right; }\n.lp-layout-pillar-center { left: 30%; top: 14%; width: 40%; height: 58%; text-align: center; }\n.lp-layout-cinema-scope { left: 5%; top: 34%; width: 90%; height: 32%; text-align: center; }\n.lp-layout-cinema-upper { left: 5%; top: 16%; width: 90%; height: 32%; text-align: center; }\n.lp-layout-cinema-lower { left: 5%; top: 42%; width: 90%; height: 30%; text-align: center; }\n.lp-layout-tilt-l { left: 10%; top: 20%; width: 76%; height: 52%; text-align: left; rotate: -1.6deg; }\n.lp-layout-tilt-r { left: 14%; top: 22%; width: 76%; height: 52%; text-align: right; rotate: 1.6deg; }\n.lp-layout-tilt-poster { left: 12%; top: 14%; width: 54%; height: 56%; text-align: left; rotate: 1.2deg; }\n.lp-layout-corner-tl { left: 5%; top: 6%; width: 52%; height: 46%; text-align: left; }\n.lp-layout-corner-tr { left: 43%; top: 6%; width: 52%; height: 46%; text-align: right; }\n.lp-layout-corner-bl { left: 5%; top: 40%; width: 52%; height: 34%; text-align: left; }\n.lp-layout-corner-br { left: 43%; top: 40%; width: 52%; height: 34%; text-align: right; }\n.lp-layout-offset-band { left: 16%; top: 36%; width: 68%; height: 28%; text-align: left; }\n.lp-layout-half-l { left: 4%; top: 22%; width: 46%; height: 50%; text-align: left; }\n.lp-layout-half-r { left: 50%; top: 22%; width: 46%; height: 50%; text-align: right; }\n\n/* —— 墨滚：每页开始时横向扫过一遍 —— */\n.lp-roller {\n    position: absolute;\n    left: 0; top: 0; bottom: 0;\n    width: 16%;\n    background: linear-gradient(90deg, transparent,\n        color-mix(in srgb, var(--lp-ink) 14%, transparent),\n        color-mix(in srgb, var(--lp-ink) 24%, transparent),\n        color-mix(in srgb, var(--lp-ink) 14%, transparent), transparent);\n    opacity: 0;\n    pointer-events: none;\n}\n.lp-roller.lp-inking { animation: lp-ink-sweep 0.55s ease-in-out; }\n@keyframes lp-ink-sweep {\n    from { opacity: 0; transform: translateX(-40%); }\n    35%  { opacity: 1; }\n    to   { opacity: 0; transform: translateX(580%); }\n}\n\n/* —— 巨物：本行 hero 词的超大压印字（逐行更换） —— */\n.lp-giant {\n    position: absolute;\n    font-weight: 900;\n    line-height: 1;\n    letter-spacing: 0.02em;\n    color: var(--lp-ink);\n    opacity: 0.14;\n    white-space: nowrap;\n    user-select: none;\n    pointer-events: none;\n    font-size: 2.2em;\n}\n.lp-giant-ch {\n    display: inline-block;\n    transition: opacity 0.45s ease, color 0.45s ease, transform 0.45s cubic-bezier(0.2, 0.9, 0.3, 1.3);\n}\n/* ★ 巨物落印：整块大字字模重压进纸（大→正、虚→实），行首一次性触发 */\n.lp-giant.lp-giant-press { animation: lp-giant-press-in 0.62s cubic-bezier(0.2, 0.9, 0.25, 1.15); }\n@keyframes lp-giant-press-in {\n    from { opacity: 0;    transform: scale(1.5);  filter: blur(10px); }\n    60%  { opacity: 0.2;  filter: blur(2px); }\n    to   { opacity: 0.14; transform: scale(1);   filter: blur(0); }\n}\n.lp-giant-ch.lp-giant-sung { opacity: 1; }\n.lp-giant-tl { top: 3%;    left: 4%; }\n.lp-giant-tr { top: 3%;    right: 4%; }\n.lp-giant-ml { top: 28%;   left: 4%; }\n.lp-giant-mr { top: 28%;   right: 4%; }\n.lp-giant-bl { bottom: 3%; left: 5%; }\n.lp-giant-br { bottom: 3%; right: 5%; }\n\n/* —— 版心：主歌词（逐字压印）+ 翻译 —— */\n.lp-body { position: relative; z-index: 1; }\n.lp-main {\n    font-weight: 900;\n    font-size: 1em;\n    line-height: 1.24;\n    letter-spacing: 0.02em;\n    color: var(--lp-ink);\n    white-space: normal;\n    word-break: keep-all;\n    overflow: visible;\n}\n/* 未唱的字不显示（无预览、无空框——用户反馈框不好看） */\n.lp-char {\n    display: inline-block;\n    position: relative;   /* 钢印墨晕 ::after 的定位基准 */\n    white-space: pre;\n    color: transparent;\n    opacity: 0;\n    transform: translateY(0.22em) scale(1.28);\n    transition: opacity 0.2s ease, transform 0.38s cubic-bezier(0.2, 0.9, 0.3, 1.2),\n                color 0.18s ease, text-shadow 0.5s ease;\n}\n/* ★ 钢印按压：墨影**沿笔画形状**分布——text-shadow 是跟着字形走的，\n   笔画中心墨最实（小 blur 高 alpha），按压瞬间 blur 变大 = 墨向笔画边缘\n   渐渐消散。不是套一个椭圆光斑（用户明确否定）。 */\n.lp-char.lp-active {\n    opacity: 1;\n    color: var(--lp-ink);\n    transform: translateY(0) scale(1.1);\n    animation: lp-press-ink 0.6s ease-out;\n}\n@keyframes lp-press-ink {\n    from {\n        text-shadow:\n            0 1px 0 rgba(0, 0, 0, 0.45),\n            0 0 3px  color-mix(in srgb, var(--lp-ink) 95%, transparent),\n            0 0 9px  color-mix(in srgb, var(--lp-accent) 85%, transparent);\n    }\n    to {\n        text-shadow:\n            0 1px 0 rgba(0, 0, 0, 0.24),\n            0 0 2px  color-mix(in srgb, var(--lp-ink) 30%, transparent),\n            0 0 20px color-mix(in srgb, var(--lp-accent) 0%, transparent);\n    }\n}\n/* 落定后的字：压痕还在（emboss），墨晕已消散，墨量带手压不均的微差 */\n.lp-char.lp-sung {\n    opacity: var(--char-ink, 1);\n    color: var(--lp-ink);\n    transform: none;\n    rotate: var(--char-tilt, 0deg);\n    text-shadow: 0 1px 0 rgba(0, 0, 0, 0.24), 0 -1px 0 rgba(255, 255, 255, 0.26);\n}\n.lp-char.lp-sung.lp-active { color: var(--lp-accent); }\n.lp-char.lp-sung.lp-emotion { color: var(--lp-accent); }\n.lp-char.lp-emotion.lp-active { color: var(--lp-accent); }\n.lp-trans {\n    margin-top: 0.6em;\n    font-size: 0.36em;\n    font-weight: 700;\n    letter-spacing: 0.06em;\n    color: var(--lp-ink-dim);\n}\n\n/* —— 底部控制栏：与其他视觉模式一致 —— */\n.player-container.view-letterpress .bottom-control-bar {\n    display: flex !important;\n    position: absolute !important;\n    bottom: 20px !important;\n    left: 50% !important;\n    transform: translateX(-50%) !important;\n    z-index: 90 !important;\n}\n\n/* —— 模式选择弹窗的预览卡：活字铅印工作台 × 宣纸压印 —— */\n.view-mode-preview-letterpress {\n    position: relative;\n    background:\n        repeating-linear-gradient(0deg, rgba(255,255,255,0.03) 0 1px, transparent 1px 14px),\n        repeating-linear-gradient(90deg, rgba(255,255,255,0.03) 0 1px, transparent 1px 14px),\n        radial-gradient(circle at 50% 45%, #1d1c19 0%, #0d0d0f 100%);\n    overflow: hidden;\n    display: flex;\n    align-items: center;\n    justify-content: center;\n}\n\n.vm-lp-paper {\n    position: relative;\n    width: 82%;\n    height: 76%;\n    background: linear-gradient(155deg, #f6efe0 0%, #eadec6 100%);\n    padding: 11px 14px;\n    box-sizing: border-box;\n    border-radius: 2px;\n    box-shadow:\n        0 10px 24px rgba(0, 0, 0, 0.55),\n        inset 0 0 0 1px rgba(60, 48, 30, 0.16);\n    display: flex;\n    flex-direction: column;\n    justify-content: space-between;\n    overflow: hidden;\n}\n\n.vm-lp-top {\n    display: flex;\n    align-items: center;\n    justify-content: space-between;\n    position: relative;\n    z-index: 2;\n}\n\n.vm-lp-issue {\n    font: 700 7px/1 ui-monospace, Consolas, monospace;\n    letter-spacing: 0.18em;\n    color: rgba(42, 36, 28, 0.58);\n}\n\n.vm-lp-seal {\n    font-size: 8px;\n    font-weight: 800;\n    color: #c24229;\n    border: 1px solid #c24229;\n    padding: 1px 3px;\n    line-height: 1.1;\n    border-radius: 1px;\n}\n\n.vm-lp-giant {\n    position: absolute;\n    right: 6px;\n    bottom: -6px;\n    font-size: 62px;\n    font-weight: 900;\n    font-family: \"Noto Serif SC\", \"Songti SC\", Georgia, serif;\n    color: rgba(38, 34, 28, 0.09);\n    line-height: 1;\n    pointer-events: none;\n}\n\n.vm-lp-line {\n    position: relative;\n    z-index: 2;\n    font-family: \"Noto Serif SC\", \"Songti SC\", Georgia, serif;\n    font-weight: 900;\n    font-size: 19px;\n    letter-spacing: 0.08em;\n    line-height: 1.15;\n    white-space: nowrap;\n}\n\n.vm-lp-line .sung {\n    color: #bd3c24;\n    text-shadow: 0 1px 0 rgba(255, 255, 255, 0.7);\n}\n\n.vm-lp-line .dry {\n    color: rgba(38, 34, 28, 0.42);\n}\n\n.vm-lp-rule {\n    height: 1px;\n    width: 100%;\n    background: linear-gradient(90deg, rgba(38, 34, 28, 0.35), rgba(38, 34, 28, 0.08));\n}\n\n.vm-lp-trans {\n    font-size: 8px;\n    font-style: italic;\n    letter-spacing: 0.06em;\n    color: rgba(38, 34, 28, 0.56);\n    position: relative;\n    z-index: 2;\n}\n\n/* —— 外观面板的字体下拉框 ——\n   ★ 2026-09-20：删除旧的实底黑底覆盖（用户反馈样式与其他下拉明显不一样），\n   完全回归 modals.css 的标准 .setting-dropdown 半透明毛玻璃样式 */\n/* 外观面板内所有下拉文字跟随全局字体设置 */\n#lyricStyleControls .setting-dropdown-trigger,\n#lyricStyleControls .setting-dropdown-menu,\n#lyricStyleControls .setting-dropdown-item {\n    font-family: var(--app-font-family, inherit);\n}\n\n/* —— 纸面装饰（按变体克制点缀）—— */\n/* 亮纸：钤印改由 .lp-seal（带字的朱文方章）承担，原小方块下线 */\n/* 暗纸：内衬细线框 */\n.lp-paper-dark::after,\n.lp-paper-dark2::after,\n.lp-paper-dark3::after {\n    content: '';\n    position: absolute;\n    inset: 10px;\n    border: 1px solid color-mix(in srgb, var(--lp-ink) 14%, transparent);\n    pointer-events: none;\n}\n\n/* ============================================================\n   v4 增补元素（2026-11-18，用户反馈「活字比较单调」）\n   字盘 / 套准十字 / 页码 / 色标条 / 钤印 / 墨点 / 译文引线\n   ============================================================ */\n\n/* —— 字盘：舞台底层，反字铅字排满，唱到的字被「拣出」—— */\n.lp-case {\n    position: absolute;\n    inset: -2px;\n    display: grid;\n    grid-auto-rows: var(--lp-case-cell, 40px);\n    overflow: hidden;\n    contain: strict;\n    pointer-events: none;\n    z-index: 0;\n    /* 四周亮、中间被纸遮——再加一圈暗角，避免字盘抢眼 */\n    -webkit-mask-image: radial-gradient(ellipse 75% 70% at 50% 46%, rgba(0,0,0,0.35), #000 85%);\n            mask-image: radial-gradient(ellipse 75% 70% at 50% 46%, rgba(0,0,0,0.35), #000 85%);\n}\n.lp-sort {\n    display: flex;\n    align-items: center;\n    justify-content: center;\n    font-size: calc(var(--lp-case-cell, 40px) * 0.52);\n    font-weight: 900;\n    line-height: 1;\n    color: #34343a;\n    background: linear-gradient(160deg, #1b1b1f 0%, #141417 100%);\n    border-right: 1px solid #0a0a0b;\n    border-bottom: 1px solid #0a0a0b;\n    box-shadow: inset 1px 1px 0 rgba(255,255,255,0.035);\n    text-shadow: 0 -1px 0 rgba(255,255,255,0.06), 0 1px 1px rgba(0,0,0,0.8);\n    transform: scaleX(-1);          /* 铅字是反字 */\n    overflow: hidden;\n    white-space: nowrap;\n}\n.lp-sort.lp-picked { animation: lp-sort-pick 1.6s ease-out; }\n@keyframes lp-sort-pick {\n    0%   { color: #ffe2a8; background: #3a2f1f; text-shadow: 0 0 10px rgba(255,190,90,0.9); transform: scaleX(-1) translateY(-14%); }\n    25%  { color: #e8b866; transform: scaleX(-1) translateY(0); }\n    100% { color: #34343a; background: linear-gradient(160deg, #1b1b1f 0%, #141417 100%); text-shadow: 0 1px 1px rgba(0,0,0,0.8); }\n}\n\n/* —— 套准十字：纸页四角的印刷对位标 —— */\n.lp-marks { position: absolute; inset: 0; pointer-events: none; }\n.lp-reg {\n    position: absolute;\n    width: 16px; height: 16px;\n    opacity: 0.38;\n    background:\n        linear-gradient(var(--lp-ink), var(--lp-ink)) center / 1px 100% no-repeat,\n        linear-gradient(var(--lp-ink), var(--lp-ink)) center / 100% 1px no-repeat;\n    border-radius: 50%;\n    box-shadow: inset 0 0 0 1px color-mix(in srgb, var(--lp-ink) 70%, transparent);\n    background-clip: padding-box;\n}\n.lp-reg::after {\n    content: '';\n    position: absolute;\n    inset: 4px;\n    border-radius: 50%;\n    border: 1px solid var(--lp-ink);\n}\n.lp-reg-tl { left: 10px; top: 10px; }\n.lp-reg-tr { right: 10px; top: 10px; }\n.lp-reg-bl { left: 10px; bottom: 10px; }\n.lp-reg-br { right: 10px; bottom: 10px; }\n\n/* —— 页码 + 段落标签：左上角小号等宽字 —— */\n.lp-folio {\n    position: absolute;\n    left: 36px; top: 12px;\n    display: flex;\n    gap: 10px;\n    align-items: baseline;\n    font: 700 11px/1 ui-monospace, \"Cascadia Mono\", Consolas, monospace !important;\n    letter-spacing: 0.18em;\n    color: var(--lp-ink-dim);\n    pointer-events: none;\n}\n.lp-folio-no { color: var(--lp-accent); }\n.lp-folio-kind::before { content: '— '; opacity: 0.6; }\n\n/* —— 色标条：右上角 CMYK 校色块 —— */\n.lp-colorbar {\n    position: absolute;\n    right: 36px; top: 14px;\n    display: flex;\n    gap: 2px;\n    opacity: 0.55;\n    pointer-events: none;\n}\n.lp-colorbar i { width: 9px; height: 9px; display: block; }\n.lp-colorbar i:nth-child(1) { background: #00a0c6; }\n.lp-colorbar i:nth-child(2) { background: #d6247a; }\n.lp-colorbar i:nth-child(3) { background: #f2d230; }\n.lp-colorbar i:nth-child(4) { background: var(--lp-ink); }\n\n/* —— 钤印：右下角朱文方章，字取本页 hero 首字 —— */\n.lp-seal {\n    position: absolute;\n    right: 4.5%; bottom: 7%;\n    width: 1.05em; height: 1.05em;\n    font-size: 0.62em;\n    display: flex;\n    align-items: center;\n    justify-content: center;\n    font-weight: 900;\n    line-height: 1;\n    color: var(--lp-accent);\n    border: 0.08em solid var(--lp-accent);\n    border-radius: 0.1em;\n    rotate: -6deg;\n    opacity: 0.78;\n    mix-blend-mode: multiply;\n    pointer-events: none;\n    z-index: 2;\n}\n.lp-paper[data-ink=\"light\"] .lp-seal { mix-blend-mode: normal; opacity: 0.7; }\n.lp-seal:empty { display: none; }\n.lp-paper.is-active .lp-seal { animation: lp-seal-stamp 0.5s 0.35s cubic-bezier(0.2, 0.9, 0.3, 1.3) both; }\n@keyframes lp-seal-stamp {\n    from { opacity: 0; transform: scale(1.8); }\n    to   { opacity: 0.78; transform: scale(1); }\n}\n\n/* —— 墨点：漏墨飞白 —— */\n.lp-specks { position: absolute; inset: 0; pointer-events: none; }\n.lp-specks i {\n    position: absolute;\n    display: block;\n    border-radius: 48% 52% 40% 60%;\n    background: var(--lp-ink);\n}\n\n/* —— 译文引线：一小段强调色铅条 —— */\n.lp-trans:not(:empty)::before {\n    content: '';\n    display: inline-block;\n    width: 1.8em;\n    height: 0.14em;\n    margin-right: 0.6em;\n    vertical-align: middle;\n    background: var(--lp-accent);\n    opacity: 0.85;\n}\n\n/* —— 纸页投影加一层纸边厚度（叠纸感）—— */\n.lp-paper.is-active {\n    box-shadow: 0 30px 80px rgba(0, 0, 0, 0.55), 6px 6px 0 -1px rgba(255, 255, 255, 0.04), 12px 12px 0 -2px rgba(255, 255, 255, 0.025);\n}\n\nhtml#ariaRoot body.perf-low .lp-case,\nhtml#ariaRoot.is-software-renderer .lp-case {\n    -webkit-mask-image: none;\n            mask-image: none;\n    opacity: 0.6;\n}\n";
const EXTRA_CSS = "\n.lp-mod-root {\n    position: absolute;\n    inset: 0;\n    overflow: hidden;\n    background: #0e0e10;\n}\n.lp-mod-root .visualizer-stage-letterpress {\n    width: 100%;\n    height: 100%;\n}\n";

let installed = false;

const FLY_CSS = "\n.lp-fly {\n    position: fixed;\n    z-index: 9999;\n    display: flex;\n    align-items: center;\n    justify-content: center;\n    background: #1b1b1f;\n    color: #ffd166;\n    border: 1px solid rgba(255, 209, 102, 0.55);\n    border-radius: 2px;\n    box-shadow: 0 8px 20px rgba(0, 0, 0, 0.55);\n    font-weight: 900;\n    pointer-events: none;\n    will-change: transform;\n    transform-origin: center;\n}\n.lp-char.lp-printing {\n    opacity: 0 !important;\n}\n.lp-char.lp-keyword {\n    color: var(--lp-keyword-color) !important;\n}\n.lp-fly.lp-fly-landed {\n    box-shadow: 0 6px 16px rgba(0, 0, 0, 0.65);\n}\n.lp-char.lp-printed {\n    animation: lp-print-flash 0.38s ease-out;\n}\n@keyframes lp-print-flash {\n    0% { filter: brightness(2.4); }\n    100% { filter: none; }\n}\n";

const install = () => {
    if (installed) return;
    installed = true;
    const style = document.createElement('style');
    style.textContent = CSS + EXTRA_CSS + FLY_CSS;
    document.head.appendChild(style);
};

const toAriaLines = (lines) => (Array.isArray(lines) ? lines : []).map((line) => {
    const text = String(line.fullText || line.text || '');
    const start = Number.isFinite(line.startTime)
        ? line.startTime * 1000
        : (Number(line.t) || 0) * 1000;
    const end = Number.isFinite(line.endTime)
        ? line.endTime * 1000
        : start + Math.max(0.5, Number(line.dur) || 3) * 1000;
    const words = Array.isArray(line.words)
        ? line.words.map((word) => {
            const ws = Number.isFinite(word.startTime) ? word.startTime : (Number(word.start) || 0);
            const we = Number.isFinite(word.endTime) ? word.endTime : (Number(word.end) || ws);
            return {text: String(word.text || ''), start: ws * 1000, end: we * 1000};
        }).filter((word) => word.text)
        : [];
    return {
        start,
        end,
        duration: Math.max(1, end - start),
        text,
        original: text,
        translation: String(line.translation || ''),
        words,
    };
});


class FoliumLetterpress extends LetterpressVisualizer {
    constructor(root, options = {}) {
        super(root, options);
        this._flyCount = 0;
        this._flights = [];
        this._lineGen = 0;
        this.keepPrinted = false;
        this.scatter = false;
        this._colorRanges = typeof options.colorRanges === 'function'
            ? options.colorRanges
            : () => [];
    }

    onLineChange(activeIdx, line) {
        this._lineGen += 1;
        if (!this.keepPrinted) this.recallPrinted();
        super.onLineChange(activeIdx, line);
    }

    renderLine(line, slot) {
        super.renderLine(line, slot);
        this.applyKeywordColors(line);
    }

    applyKeywordColors(line) {
        const text = String(line.original || line.text || '');
        if (!text) return;
        const ranges = this._colorRanges(text) || [];
        if (!ranges.length) return;
        let offset = 0;
        for (const el of this.charEls) {
            const value = el.textContent || '';
            const startOffset = offset;
            const endOffset = offset + value.length;
            offset = endOffset;
            const range = ranges.find((item) => item.startOffset < endOffset && item.endOffset > startOffset);
            if (!range || !range.color) continue;
            el.style.setProperty('--lp-keyword-color', range.color);
            el.classList.add('lp-keyword');
        }
    }

    colorOf(item) {
        if (!item || !item.el) return '';
        return item.el.style.getPropertyValue('--lp-keyword-color').trim();
    }

    printChar(item, generation = this._lineGen) {
        if (generation !== this._lineGen) return;
        if (this._flyCount > 200) return;
        const list = this._caseMap && this._caseMap.get(item.firstCh);
        const cell = list && list[0];
        const target = item.el;
        if (!target || !target.isConnected) return;
        const paper = target.closest('.lp-paper');
        if (paper) {
            if (!paper.classList.contains('is-active')) {
                item._printTry = (item._printTry || 0) + 1;
                if (item._printTry < 24) {
                    setTimeout(() => {
                        if (generation === this._lineGen && item.state >= 1 && target.isConnected) {
                            this.printChar(item, generation);
                        }
                    }, 60);
                }
                return;
            }
            item._printTry = 0;
        }
        const from = cell ? cell.getBoundingClientRect() : target.getBoundingClientRect();
        const range = document.createRange();
        range.selectNodeContents(target);
        let to = range.getBoundingClientRect();
        if (to.width < 1 || to.height < 1) to = target.getBoundingClientRect();
        if (from.width < 1 || from.height < 1 || to.width < 1 || to.height < 1) return;

        const label = String(target.textContent || '').trim() || item.firstCh;
        const fly = document.createElement('span');
        fly.className = 'lp-fly';
        fly.textContent = label;
        fly.style.left = from.left + 'px';
        fly.style.top = from.top + 'px';
        fly.style.width = from.width + 'px';
        fly.style.height = from.height + 'px';
        fly.style.fontSize = Math.max(9, Math.min(34, from.height * 0.62 / Math.max(1, Math.sqrt([...label].length)))).toFixed(0) + 'px';
        const keywordColor = this.colorOf(item);
        if (keywordColor) {
            fly.style.color = keywordColor;
            fly.style.borderColor = keywordColor;
        }
        fly.style.fontFamily = getComputedStyle(this.viewContainer).fontFamily;
        this.viewContainer.appendChild(fly);
        target.classList.add('lp-printing');
        this._flyCount += 1;

        const index = this._charItems ? this._charItems.indexOf(item) : 0;
        const total = this._charItems ? this._charItems.length : 1;
        const paperEl = target.closest('.lp-paper');
        const paperRect = paperEl ? paperEl.getBoundingClientRect() : null;
        let centerX = to.left + to.width / 2;
        let centerY = to.top + to.height / 2;
        if (this.scatter && paperRect && paperRect.width > 80 && paperRect.height > 80) {
            /*
             * 印刷字模不按歌词原位排成一行，而是散在纸面中央的 5 列字盘里：
             * 字模按唱到的顺序依次落进格子，读起来仍是左到右、上到下。
             */
            const cols = 5;
            const col = index % cols;
            const row = Math.floor(index / cols);
            const left = paperRect.left + paperRect.width * 0.12;
            const top = paperRect.top + paperRect.height * 0.24;
            const areaW = paperRect.width * 0.76;
            const rowH = paperRect.height * 0.16;
            centerX = left + areaW * ((col + 0.5) / cols);
            centerY = top + rowH * row + rowH * 0.5;
        }
        const dx = centerX - (from.left + from.width / 2);
        const dy = centerY - (from.top + from.height / 2);
        const sx = to.width / Math.max(1, from.width);
        const sy = to.height / Math.max(1, from.height);
        const scale = Math.max(0.3, Math.min(sx, sy));
        const rot = (Math.random() * 16 - 8).toFixed(1);
        const finalTransform = `translate(${dx}px, ${dy}px) rotate(${rot}deg) scale(${scale})`;
        const anim = fly.animate([
            {transform: 'translate(0, 0) rotate(0deg) scale(1)', opacity: 1},
            {transform: finalTransform, opacity: 1},
        ], {duration: 340, easing: 'cubic-bezier(.2,.75,.15,1)', fill: 'forwards'});

        const record = {fly, target, finalTransform};
        this._flights.push(record);
        anim.onfinish = () => {
            fly.classList.add('lp-fly-landed');
        };
    }

    recallPrinted() {
        for (const record of this._flights) {
            const {fly, target, finalTransform} = record;
            target?.classList.remove('lp-printing');
            if (!fly || !fly.isConnected) continue;
            fly.getAnimations().forEach((animation) => animation.cancel());
            const back = fly.animate([
                {transform: finalTransform, opacity: 1},
                {transform: 'translate(0, 0) rotate(0deg) scale(1)', opacity: 0.8},
            ], {duration: 280, easing: 'cubic-bezier(.4,0,.2,1)'});
            back.onfinish = () => fly.remove();
        }
        this._flights = [];
        this._flyCount = 0;
    }

    onUpdate(timeMs) {
        const items = this._charItems || [];
        const generation = this._lineGen;
        const before = items.map((item) => item.state);
        super.onUpdate(timeMs);
        for (let i = 0; i < items.length; i += 1) {
            const item = items[i];
            if (before[i] < 1 && item.state >= 1 && !item.isSpace && item.firstCh) {
                this.printChar(item, generation);
            }
        }
    }
}

export const mountLetterpress = (container, ctx, folium) => {
    install();
    const root = document.createElement('div');
    root.className = 'lp-mod-root';
    container.appendChild(root);

    const theme = ctx.getTheme();
    const fontStack = folium.theme.resolveFontStack(theme);
    root.style.fontFamily = fontStack;
    root.style.setProperty('--vis-font-family', fontStack);
    root.style.setProperty('--app-font-family', fontStack);

    const colorRanges = (text) => {
        try {
            return folium.lyrics.buildWordColorRanges(text, ctx.getTheme().wordColors || []);
        } catch {
            return [];
        }
    };
    const viz = new FoliumLetterpress(root, {colorRanges});
    viz.init();
    viz.setLyrics(toAriaLines(ctx.lines), {});

    const lyricsKey = (lines) => {
        const list = Array.isArray(lines) ? lines : [];
        const first = list[0] || {};
        const last = list[list.length - 1] || {};
        const song = ctx.song || {};
        return [
            song.id || song.name || '',
            first.fullText || first.text || '',
            first.startTime ?? first.t ?? '',
        ].join('|');
    };
    let lastLyricsKey = lyricsKey(ctx.lines);

    let wasKeepingPrinted = false;
    const applySettings = () => {
        const settings = ctx.getSettings();
        const scale = Number(settings.fontScale);
        const keeping = settings.accumulate === true;
        viz.scatter = settings.scatter === true;
        if (wasKeepingPrinted && !keeping) viz.recallPrinted();
        wasKeepingPrinted = keeping;
        viz.keepPrinted = keeping;
        viz.onApplySettings({
            fontSize: Number.isFinite(scale) ? scale : 1,
            showTranslation: settings.showTranslation !== false,
        });
        root.style.setProperty('--lp-font-scale', String(Number.isFinite(scale) ? scale : 1));
    };
    applySettings();

    ctx.onResize(() => viz.handleResize());
    ctx.onFrame(() => viz.update(ctx.lyricTime.get()));
    ctx.onChange(() => {
        const nextLines = ctx.lines;
        const nextLyricsKey = lyricsKey(nextLines);
        if (nextLyricsKey !== lastLyricsKey) {
            lastLyricsKey = nextLyricsKey;
            viz.recallPrinted();
            viz.setLyrics(toAriaLines(nextLines), {});
        }
        applySettings();
        const nextTheme = ctx.getTheme();
        const nextFont = folium.theme.resolveFontStack(nextTheme);
        root.style.fontFamily = nextFont;
        root.style.setProperty('--vis-font-family', nextFont);
        root.style.setProperty('--app-font-family', nextFont);
    });

    return () => {
        viz.destroy();
        root.remove();
    };
};

