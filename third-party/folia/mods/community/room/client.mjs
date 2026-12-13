// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/room/client.mjs
// Folium 歌词动画「房间」：薄荷绿纵深隧道。
// 背景（渐变 / 流星 / 光点 / 透视地毯 / 暗角 / 颗粒）画在 Canvas2D 上，
// 歌词是逐个词散落在前方竖直平面上的 DOM，和背景共用同一套相机投影：
// 镜头只在 z 方向推进或后退、换句时轻微滚转、叠一点手持晃动。
//
// 契约要点：
//   - ctx.lines / ctx.song 在一次挂载内不变，排版只在换歌/换尺寸/改布局设置时重算；
//   - 当前句和歌词时间每帧从 getLineIndex() / lyricTime.get() 读，不走 React state；
//   - ctx.onChange 覆盖暂停、换主题、改设置这些时钟不走时的变化；
//   - 所有定时和监听由宿主在挂载结束时停掉，disposer 只清自己创建的 DOM。

import {buildLyricModel, clamp, hashSeed, mulberry32} from './lyrics.mjs';

const TAU = Math.PI * 2;
const FOV_Y = (50 * Math.PI) / 180;
const CAM_ROLL_DAMP = 3.6;
const SHAKE_YAW = 0.013;
const SHAKE_PITCH = 0.0095;
const SHAKE_ROLL = 0.0075;
const SHAKE_X = 0.055;
const SHAKE_Y = 0.038;
const WORD_MAX_FRAC = 0.18;
const WORD_MIN_FRAC = 0.046;
const FOG_NEAR_DEPTH = 6;
const FOG_FAR_DEPTH = 34;

const DEFAULTS = {
    textColor: '#fff9f2',
    keywordColoring: true,
    keywordScale: 1.12,
    autoKeywords: true,
    glow: 1,
    bgTop: '#a9e0cd',
    bgBottom: '#57bf9f',
    bgAngle: 53,
    vignette: 0.42,
    grain: 0.055,
    meteorCount: 7,
    meteorStrength: 1,
    particleCount: 36,
    particleSize: 1,
    rugVisible: true,
    rugColor: '#faf6f0',
    rugWidth: 0.95,
    rugOpacity: 1,
    spreadX: 0.335,
    rotation: 4.2,
    neighborLines: 1,
    entrance: true,
    entranceMs: 320,
    shake: 1,
    roll: true,
};

const SETTINGS = [
    {
        key: 'textColor', type: 'color', defaultValue: DEFAULTS.textColor,
        label: {'zh-CN': '歌词颜色', en: 'Lyric color'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'keywordColoring', type: 'boolean', defaultValue: DEFAULTS.keywordColoring,
        label: {'zh-CN': '关键词着色', en: 'Keyword coloring'},
        description: {
            'zh-CN': '跟着「关键词配色」给重点词上色，并放大一点。',
            en: 'Tint keyword words with the theme keyword colors and scale them up slightly.'
        },
        group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'keywordScale', type: 'number', min: 1, max: 1.4, step: 0.01, defaultValue: DEFAULTS.keywordScale,
        label: {'zh-CN': '关键词字号', en: 'Keyword size'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'autoKeywords', type: 'boolean', defaultValue: DEFAULTS.autoKeywords,
        label: {'zh-CN': '自动挑关键词', en: 'Auto keywords'},
        description: {
            'zh-CN': '没有配置关键词配色时，从整首歌词里挑反复出现的词上色。',
            en: 'When no keyword colors are configured, pick repeated words from the song and color them.'
        },
        group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'glow', type: 'number', min: 0, max: 2, step: 0.05, defaultValue: DEFAULTS.glow,
        label: {'zh-CN': '正在唱的辉光', en: 'Active glow'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'spreadX', type: 'number', min: 0.12, max: 0.45, step: 0.005, defaultValue: DEFAULTS.spreadX,
        label: {'zh-CN': '横向离散', en: 'Horizontal spread'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'rotation', type: 'number', min: 0, max: 15, step: 0.1, defaultValue: DEFAULTS.rotation,
        label: {'zh-CN': '词的随机角度', en: 'Word rotation'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'neighborLines', type: 'select', defaultValue: '1',
        options: [
            {value: '0', label: {'zh-CN': '只看当前句', en: 'Current line only'}},
            {value: '1', label: {'zh-CN': '前后各一句', en: 'One either side'}},
            {value: '2', label: {'zh-CN': '前后各两句', en: 'Two either side'}},
        ],
        label: {'zh-CN': '残影句数', en: 'Ghost lines'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'entrance', type: 'boolean', defaultValue: DEFAULTS.entrance,
        label: {'zh-CN': '逐词浮现', en: 'Word entrance'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'entranceMs', type: 'number', min: 0, max: 800, step: 10, defaultValue: DEFAULTS.entranceMs,
        label: {'zh-CN': '浮现时长', en: 'Entrance time'}, group: {'zh-CN': '歌词', en: 'Lyrics'},
    },
    {
        key: 'bgTop', type: 'color', defaultValue: DEFAULTS.bgTop,
        label: {'zh-CN': '背景上端', en: 'Background top'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'bgBottom', type: 'color', defaultValue: DEFAULTS.bgBottom,
        label: {'zh-CN': '背景下端', en: 'Background bottom'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'bgAngle', type: 'number', min: 0, max: 180, step: 1, defaultValue: DEFAULTS.bgAngle,
        label: {'zh-CN': '渐变角度', en: 'Gradient angle'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'vignette', type: 'number', min: 0, max: 1, step: 0.01, defaultValue: DEFAULTS.vignette,
        label: {'zh-CN': '暗角', en: 'Vignette'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'grain', type: 'number', min: 0, max: 0.2, step: 0.005, defaultValue: DEFAULTS.grain,
        label: {'zh-CN': '颗粒', en: 'Grain'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'meteorCount', type: 'number', min: 0, max: 20, step: 1, defaultValue: DEFAULTS.meteorCount,
        label: {'zh-CN': '流星数量', en: 'Meteors'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'meteorStrength', type: 'number', min: 0, max: 2, step: 0.05, defaultValue: DEFAULTS.meteorStrength,
        label: {'zh-CN': '流星亮度', en: 'Meteor brightness'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'particleCount', type: 'number', min: 0, max: 80, step: 1, defaultValue: DEFAULTS.particleCount,
        label: {'zh-CN': '光点数量', en: 'Particles'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'particleSize', type: 'number', min: 0.3, max: 3, step: 0.05, defaultValue: DEFAULTS.particleSize,
        label: {'zh-CN': '光点大小', en: 'Particle size'}, group: {'zh-CN': '背景', en: 'Background'},
    },
    {
        key: 'rugVisible', type: 'boolean', defaultValue: DEFAULTS.rugVisible,
        label: {'zh-CN': '地面地毯', en: 'Floor rug'}, group: {'zh-CN': '地面', en: 'Floor'},
    },
    {
        key: 'rugColor', type: 'color', defaultValue: DEFAULTS.rugColor,
        label: {'zh-CN': '地毯颜色', en: 'Rug color'}, group: {'zh-CN': '地面', en: 'Floor'},
    },
    {
        key: 'rugWidth', type: 'number', min: 0.4, max: 1.6, step: 0.01, defaultValue: DEFAULTS.rugWidth,
        label: {'zh-CN': '地毯宽度', en: 'Rug width'}, group: {'zh-CN': '地面', en: 'Floor'},
    },
    {
        key: 'rugOpacity', type: 'number', min: 0, max: 1, step: 0.01, defaultValue: DEFAULTS.rugOpacity,
        label: {'zh-CN': '地毯不透明度', en: 'Rug opacity'}, group: {'zh-CN': '地面', en: 'Floor'},
    },
    {
        key: 'shake', type: 'number', min: 0, max: 2, step: 0.05, defaultValue: DEFAULTS.shake,
        label: {'zh-CN': '手持晃动', en: 'Handheld shake'}, group: {'zh-CN': '镜头', en: 'Camera'},
    },
    {
        key: 'roll', type: 'boolean', defaultValue: DEFAULTS.roll,
        label: {'zh-CN': '换句滚转', en: 'Roll per line'}, group: {'zh-CN': '镜头', en: 'Camera'},
    },
];

const STYLE = `
.folr-root { position: absolute; inset: 0; overflow: hidden; --folr-ink: #fff9f2; }
.folr-canvas { position: absolute; inset: 0; width: 100%; height: 100%; display: block; }
.folr-words { position: absolute; inset: 0; }
.folr-line { position: absolute; inset: 0; transform-origin: 50% 50%; will-change: filter; }
.folr-word {
  position: absolute; left: 0; top: 0; display: block; white-space: pre;
  font-weight: 900; letter-spacing: 0.004em; line-height: 1;
  transform-origin: 50% 50%; will-change: transform, opacity;
  text-rendering: geometricPrecision;
}
.folr-word.folr-keyword { font-weight: 900; }
.folr-titlecard {
  position: absolute; left: 50%; top: 50%; transform: translate(-50%, -46%);
  display: flex; flex-direction: column; align-items: center; gap: 0.5em;
  text-align: center; pointer-events: none; opacity: 0;
  transition: opacity 0.5s ease, transform 0.7s ease;
}
.folr-titlecard.folr-on { opacity: 1; transform: translate(-50%, -50%); }
.folr-titlecard-label { font-size: 12px; letter-spacing: 0.42em; text-transform: uppercase; opacity: 0.62; }
.folr-titlecard-name { font-weight: 900; line-height: 1.1; letter-spacing: 0.01em; }
.folr-titlecard-artist { opacity: 0.72; letter-spacing: 0.08em; }
.folr-hint {
  position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%);
  text-align: center; opacity: 0; transition: opacity 0.5s ease; pointer-events: none;
}
.folr-hint.folr-on { opacity: 0.9; }
.folr-hint-main { font-weight: 900; letter-spacing: 0.04em; }
.folr-hint-sub { margin-top: 0.5em; font-size: 0.42em; letter-spacing: 0.14em; opacity: 0.72; }
`;

const makeStyleElement = () => {
    const style = document.createElement('style');
    style.dataset.foliumStyle = 'room';
    style.textContent = STYLE;
    return style;
};

const hexChannels = (hex) => {
    const value = typeof hex === 'string' && /^#[0-9a-f]{6}$/i.test(hex) ? hex.slice(1) : '7fd6bd';
    return [parseInt(value.slice(0, 2), 16), parseInt(value.slice(2, 4), 16), parseInt(value.slice(4, 6), 16)];
};
const rgba = (hex, alpha) => {
    const [r, g, b] = hexChannels(hex);
    return `rgba(${r},${g},${b},${clamp(alpha, 0, 1).toFixed(3)})`;
};
const mixHex = (a, b, t) => {
    const [r1, g1, b1] = hexChannels(a);
    const [r2, g2, b2] = hexChannels(b);
    const k = clamp(t, 0, 1);
    const to = (x, y) => Math.round(x + (y - x) * k).toString(16).padStart(2, '0');
    return `#${to(r1, r2)}${to(g1, g2)}${to(b1, b2)}`;
};
const damp = (current, target, lambda, dt) => current + (target - current) * (1 - Math.exp(-lambda * dt));
const smoothstep = (edge0, edge1, value) => {
    if (edge0 === edge1) return value < edge0 ? 0 : 1;
    const t = clamp((value - edge0) / (edge1 - edge0), 0, 1);
    return t * t * (3 - 2 * t);
};

const createGlowSprite = () => {
    const size = 96;
    const canvas = document.createElement('canvas');
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext('2d');
    const gradient = ctx.createRadialGradient(size / 2, size / 2, 0, size / 2, size / 2, size / 2);
    gradient.addColorStop(0, 'rgba(255,252,246,1)');
    gradient.addColorStop(0.32, 'rgba(255,252,246,0.55)');
    gradient.addColorStop(0.62, 'rgba(255,252,246,0.12)');
    gradient.addColorStop(1, 'rgba(255,252,246,0)');
    ctx.fillStyle = gradient;
    ctx.fillRect(0, 0, size, size);
    return canvas;
};

const createNoiseSprite = () => {
    const size = 160;
    const canvas = document.createElement('canvas');
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext('2d');
    const image = ctx.createImageData(size, size);
    const random = mulberry32(0x9e3779b9);
    for (let index = 0; index < image.data.length; index += 4) {
        const value = 120 + Math.floor(random() * 136);
        image.data[index] = value;
        image.data[index + 1] = value;
        image.data[index + 2] = value;
        image.data[index + 3] = 255;
    }
    ctx.putImageData(image, 0, 0);
    return canvas;
};

const mountRoom = (folium, container, ctx) => {
    const settingsOf = () => ({...DEFAULTS, ...(ctx.getSettings() || {})});

    const root = document.createElement('div');
    root.className = 'folr-root';
    const styleEl = makeStyleElement();
    const canvas = document.createElement('canvas');
    canvas.className = 'folr-canvas';
    const wordsLayer = document.createElement('div');
    wordsLayer.className = 'folr-words';
    const titleCard = document.createElement('div');
    titleCard.className = 'folr-titlecard';
    const titleLabel = document.createElement('div');
    titleLabel.className = 'folr-titlecard-label';
    titleLabel.textContent = 'NOW PLAYING';
    const titleName = document.createElement('div');
    titleName.className = 'folr-titlecard-name';
    const titleArtist = document.createElement('div');
    titleArtist.className = 'folr-titlecard-artist';
    titleCard.append(titleLabel, titleName, titleArtist);
    const hint = document.createElement('div');
    hint.className = 'folr-hint';
    const hintMain = document.createElement('div');
    hintMain.className = 'folr-hint-main';
    hintMain.textContent = '暂无歌词';
    const hintSub = document.createElement('div');
    hintSub.className = 'folr-hint-sub';
    hintSub.textContent = '纯音乐，慢慢听';
    hint.append(hintMain, hintSub);
    root.append(styleEl, canvas, wordsLayer, titleCard, hint);
    container.appendChild(root);

    const surface = ctx.getSurface();
    const context2d = canvas.getContext('2d');
    const measureCanvas = document.createElement('canvas');
    const measureCtx = measureCanvas.getContext('2d');
    const glowSprite = createGlowSprite();
    const noiseSprite = createNoiseSprite();
    const noisePattern = context2d.createPattern(noiseSprite, 'repeat');

    let width = 0;
    let height = 0;
    let dpr = 1;
    let model = {lines: [], keywords: []};
    let sceneLines = [];
    let hasLyrics = false;
    let lineEls = new Map();
    let lineAlpha = new Map();
    let rolls = [];
    let cameraPath = [];
    let fontStack = 'system-ui, sans-serif';
    let fontWeight = 900;
    let theme = ctx.getTheme();
    let settings = settingsOf();
    let settingsKey = '';
    let layoutKey = '';
    let lastTime = 0;
    let camZ = null;
    let camRoll = 0;
    let camRollEff = 0;
    let camCosRoll = 1;
    let camSinRoll = 0;
    let camView = {x: 0, y: 0.9, z: 0};
    let camCosYaw = 1;
    let camSinYaw = 0;
    let camCosPitch = 1;
    let camSinPitch = 0;
    let activeIndex = 0;
    let displayFocus = 0;
    let displayFontScale = 1;
    let energy = 0;
    let particles = [];
    let particleCount = -1;
    let meteors = [];
    let lastNow = 0;
    let gradientCache = null;
    let gradientKey = '';
    let particlesSpriteCount = -1;
    let firstPainted = false;
    let disposed = false;

    const readSize = () => {
        const nextWidth = Math.max(2, Math.round(root.clientWidth || container.clientWidth || 1200));
        const nextHeight = Math.max(2, Math.round(root.clientHeight || container.clientHeight || 800));
        const nextDpr = clamp(window.devicePixelRatio || 1, 1, 1.75);
        if (nextWidth === width && nextHeight === height && nextDpr === dpr) return false;
        width = nextWidth;
        height = nextHeight;
        dpr = nextDpr;
        canvas.width = Math.round(width * dpr);
        canvas.height = Math.round(height * dpr);
        gradientKey = '';
        return true;
    };

    const measureText = (text, sizePx) => {
        if (!measureCtx) return text.length * sizePx * 0.6;
        measureCtx.font = `${fontWeight} ${sizePx}px ${fontStack}`;
        return measureCtx.measureText(text).width;
    };

    /* ── 排版：把每句的词散到前方平面 ─────────────────────────── */

    const placeLine = (tokens, seed, lineIndex) => {
        if (tokens.length === 0) return [];
        const fontScale = displayFontScale;
        const areaHalfW = settings.spreadX * width;
        const top = -0.275 * height;
        const bottom = -0.01 * height;
        const areaHeight = Math.max(1, bottom - top);
        const pad = height * 0.03;
        const rowsNeeded = tokens.length <= 4 ? 1 : tokens.length <= 8 ? 2 : 3;
        const sizeCap = (areaHeight / rowsNeeded - pad) / 1.16;
        let baseFrac = clamp(0.42 / Math.pow(tokens.length, 0.6), WORD_MIN_FRAC, WORD_MAX_FRAC) * fontScale;
        baseFrac = Math.min(baseFrac, sizeCap / height);
        const randomOf = (attempt) => mulberry32((hashSeed(`${seed}|${lineIndex}`) + attempt * 0x9e3779b1) >>> 0);

        for (let attempt = 0; attempt < 5; attempt += 1) {
            const random = randomOf(attempt);
            const boxes = [];
            const result = [];
            let failed = false;
            for (const token of tokens) {
                const sizeFrac = baseFrac * (0.94 + random() * 0.12);
                let sizePx = sizeFrac * height;
                let textWidth = measureText(token.text, sizePx) + sizePx * 0.06;
                const maxWidth = width * 0.82;
                if (textWidth > maxWidth) {
                    const scale = maxWidth / textWidth;
                    sizePx *= scale;
                    textWidth = maxWidth;
                }
                const textHeight = sizePx * 1.16;
                const halfW = Math.max(1, Math.min(areaHalfW - textWidth / 2, areaHalfW * 0.96));
                const usableTop = top + textHeight / 2;
                const usableBottom = bottom - textHeight / 2;
                let box = null;
                for (let tries = 0; tries < 220; tries += 1) {
                    const cx = (random() * 2 - 1) * Math.max(0, halfW);
                    const cy = usableTop + random() * Math.max(1, usableBottom - usableTop);
                    const candidate = {x: cx, y: cy, w: textWidth + pad * 1.2, h: textHeight + pad};
                    let overlap = false;
                    for (const placed of boxes) {
                        if (Math.abs(placed.x - candidate.x) < (placed.w + candidate.w) / 2
                            && Math.abs(placed.y - candidate.y) < (placed.h + candidate.h) / 2) {
                            overlap = true;
                            break;
                        }
                    }
                    if (!overlap) {
                        box = candidate;
                        break;
                    }
                }
                if (!box) {
                    failed = true;
                    break;
                }
                boxes.push(box);
                result.push({
                    ...token,
                    nx: box.x / width,
                    ny: box.y / height,
                    sizeFrac: sizePx / height,
                    depth: (random() * 1.6 - 0.7),
                    rot: (random() * 2 - 1) * settings.rotation,
                    entMs: settings.entrance ? (200 + random() * 220) * Math.max(0.001, settings.entranceMs / 320) : 0.001,
                    entDelayMs: settings.entrance ? random() * 70 : 0,
                    entDx: (random() * 2 - 1) * 30,
                    entDy: (random() * 2 - 1) * 24,
                    entRot: (random() * 2 - 1) * 3.2,
                });
            }
            if (!failed) return result;
            baseFrac *= 0.86;
        }

        // 极端窄窗 / 超长句兜底：均匀铺开，至少不叠字。
        return tokens.map((token, index) => ({
            ...token,
            nx: (index / Math.max(1, tokens.length - 1) - 0.5) * 0.72,
            ny: 0,
            sizeFrac: WORD_MIN_FRAC,
            depth: 0,
            rot: 0,
            entMs: Math.max(1, settings.entranceMs),
            entDelayMs: index * 40,
            entDx: 0,
            entDy: 18,
            entRot: 0,
        }));
    };

    const buildLayout = () => {
        const songKey = `${ctx.song?.id ?? ''}|${ctx.song?.title ?? ''}|${ctx.song?.artist ?? ''}|${model.lines.length}`;
        const pathRandom = mulberry32(hashSeed(`${songKey}::camera`));
        let path = 0;
        cameraPath = model.lines.map((line, index) => {
            if (index > 0) path += pathRandom() < 0.34 ? 9.4 : -5.6;
            return path;
        });
        const rollRandom = mulberry32(hashSeed(`${songKey}::roll`));
        rolls = model.lines.map((line, index) => {
            if (index === 0 || !settings.roll) return 0;
            const direction = rollRandom() < 0.5 ? -1 : 1;
            const min = (6 * Math.PI) / 180;
            const max = (13 * Math.PI) / 180;
            return direction * (min + rollRandom() * (max - min));
        });
        sceneLines = model.lines.map((line, index) => ({
            ...line,
            z: (cameraPath[index] ?? 0) - 7.6,
            layout: placeLine(line.tokens, `${songKey}#${index}`, index),
        }));
        for (const element of lineEls.values()) element.remove();
        lineEls.clear();
        lineAlpha.clear();
        hasLyrics = sceneLines.some((line) => line.layout.some((word) => word.text.trim() !== ''));
        camZ = null;
        activeIndex = -1;
    };

    const refreshTheme = () => {
        theme = ctx.getTheme();
        displayFontScale = clamp(ctx.getDisplay().lyricsFontScale || 1, 0.4, 2.5);
        fontStack = folium.theme.resolveFontStack(theme);
        fontWeight = Math.max(700, folium.theme.resolveFontWeight(theme, 900));
        settings = settingsOf();
        settingsKey = JSON.stringify(settings);
        model = buildLyricModel({
            folium,
            lines: ctx.lines,
            theme,
            fallbackKeywords: settings.autoKeywords !== false,
        });
        root.style.setProperty('--folr-ink', settings.textColor);
        layoutKey = `${width}x${height}|${JSON.stringify({
            spreadX: settings.spreadX, rotation: settings.rotation, entrance: settings.entrance,
            entranceMs: settings.entranceMs, roll: settings.roll,
        })}`;
        if (width > 1 && height > 1) buildLayout();
    };

    const ensureLine = (index) => {
        const existing = lineEls.get(index);
        if (existing) return existing;
        const line = sceneLines[index];
        if (!line) return null;
        const element = document.createElement('div');
        element.className = 'folr-line';
        element.style.zIndex = String(600 - index);
        for (const word of line.layout) {
            const span = document.createElement('span');
            span.className = word.keyword && settings.keywordColoring ? 'folr-word folr-keyword' : 'folr-word';
            span.textContent = word.text;
            span.style.fontSize = `${(word.sizeFrac * height * (word.keyword && settings.keywordColoring ? settings.keywordScale : 1)).toFixed(2)}px`;
            span.style.opacity = '0';
            span.style.display = word.text.trim() ? 'block' : 'none';
            element.appendChild(span);
            word.span = span;
            word.state = -1;
        }
        wordsLayer.appendChild(element);
        lineEls.set(index, element);
        return element;
    };

    const dropLine = (index) => {
        const element = lineEls.get(index);
        if (!element) return;
        element.remove();
        lineEls.delete(index);
        lineAlpha.delete(index);
        const line = sceneLines[index];
        if (line) for (const word of line.layout) word.span = null;
    };

    /* ── 相机与投影 ─────────────────────────────────────────── */

    const focal = () => (height * 0.5) / Math.tan(FOV_Y * 0.5);

    const projectWorld = (wx, wy, wz) => {
        const dx = wx - camView.x;
        const dy = wy - camView.y;
        const dz = wz - camView.z;
        const y1 = dy * camCosPitch - dz * camSinPitch;
        const z1 = dy * camSinPitch + dz * camCosPitch;
        const x2 = dx * camCosYaw - z1 * camSinYaw;
        const z2 = dx * camSinYaw + z1 * camCosYaw;
        const depth = Math.max(0.05, -z2);
        const f = focal();
        const rx = (f * x2) / depth;
        const ry = (-f * y1) / depth;
        return {
            x: width * 0.5 + rx * camCosRoll - ry * camSinRoll,
            y: height * 0.5 + rx * camSinRoll + ry * camCosRoll,
            depth,
        };
    };

    /* ── 背景绘制 ───────────────────────────────────────────── */

    const rebuildGradients = () => {
        const key = `${width}x${height}|${settings.bgTop}|${settings.bgBottom}|${settings.bgAngle}|${settings.vignette}`;
        if (key === gradientKey && gradientCache) return;
        gradientKey = key;
        const angle = (settings.bgAngle * Math.PI) / 180;
        const dirX = Math.sin(angle);
        const dirY = Math.cos(angle);
        const span = Math.hypot(width, height) * 0.62;
        const cx = width * 0.5;
        const cy = height * 0.5;
        const sky = context2d.createLinearGradient(cx - dirX * span, cy - dirY * span, cx + dirX * span, cy + dirY * span);
        sky.addColorStop(0, settings.bgTop);
        sky.addColorStop(0.35, mixHex(settings.bgTop, settings.bgBottom, 0.35));
        sky.addColorStop(0.7, mixHex(settings.bgTop, settings.bgBottom, 0.72));
        sky.addColorStop(1, settings.bgBottom);
        const glow = context2d.createRadialGradient(width * 0.5, height * 0.44, 0, width * 0.5, height * 0.44, width * 0.32);
        glow.addColorStop(0, 'rgba(255,252,246,0.06)');
        glow.addColorStop(0.55, 'rgba(255,252,246,0.022)');
        glow.addColorStop(1, 'rgba(255,252,246,0)');
        const horizon = context2d.createRadialGradient(width * 0.5, height * 0.52, 0, width * 0.5, height * 0.52, width * 0.3);
        horizon.addColorStop(0, 'rgba(255,252,246,0.22)');
        horizon.addColorStop(0.45, 'rgba(255,252,246,0.08)');
        horizon.addColorStop(1, 'rgba(255,252,246,0)');
        const bloom = context2d.createRadialGradient(width * 0.12, height * 0.03, 0, width * 0.12, height * 0.03, width * 0.62);
        bloom.addColorStop(0, 'rgba(255,255,252,.30)');
        bloom.addColorStop(0.4, 'rgba(255,255,252,.12)');
        bloom.addColorStop(1, 'rgba(255,255,252,0)');
        const strength = clamp(settings.vignette, 0, 1);
        const vignette = context2d.createRadialGradient(width * 0.5, height * 0.46, height * 0.24, width * 0.5, height * 0.5, width * 0.78);
        vignette.addColorStop(0, 'rgba(18,74,60,0)');
        vignette.addColorStop(0.55, rgba('#10483a', 0.06 * (strength / 0.42)));
        vignette.addColorStop(1, rgba('#0a3a2f', strength));
        const floorShade = context2d.createLinearGradient(0, height * 0.66, 0, height);
        floorShade.addColorStop(0, 'rgba(10,58,47,0)');
        floorShade.addColorStop(1, 'rgba(10,58,47,0.26)');
        gradientCache = {sky, glow, bloom, horizon, vignette, floorShade};
    };

    const ensureMeteors = () => {
        const count = Math.max(0, Math.round(settings.meteorCount));
        if (meteors.length === count) return;
        const random = mulberry32(0x2f6e1b3d);
        meteors = Array.from({length: count}, () => {
            const angle = random() * TAU;
            const reach = 0.7 + random() * 5.2;
            return {
                bx: Math.cos(angle) * reach,
                by: Math.sin(angle) * reach * 0.72,
                vx: (random() * 2 - 1) * 0.12,
                vy: (random() * 2 - 1) * 0.08,
                period: 2100 + random() * 3800,
                phase: random(),
                toward: random() < 0.72,
                strength: 0.55 + random() * 0.45,
            };
        });
    };

    const ensureParticles = () => {
        const count = Math.max(0, Math.round(settings.particleCount));
        if (particleCount === count) return;
        particleCount = count;
        const random = mulberry32(0x51ed270b);
        particles = Array.from({length: count}, () => ({
            x: (random() * 2 - 1) * 2.4,
            y: 0.15 + random() * 1.6,
            depth: random() * 30,
            speed: 0.5 + random() * 1.5,
            size: 0.014 + random() * 0.05,
            alpha: 0.1 + random() * 0.2,
            drift: 0.2 + random() * 1.2,
        }));
    };

    const drawMeteors = (time) => {
        const strength = settings.meteorStrength;
        if (!(strength > 0) || meteors.length === 0) return;
        context2d.save();
        context2d.lineCap = 'round';
        for (let index = 0; index < meteors.length; index += 1) {
            const meteor = meteors[index];
            const tRaw = time / meteor.period + meteor.phase;
            const t = tRaw - Math.floor(tRaw);
            const envelope = Math.sin(Math.PI * t);
            if (envelope <= 0.02) continue;
            const nearDepth = 1.4;
            const farDepth = 30;
            const headDepth = meteor.toward ? farDepth - (farDepth - nearDepth) * t : nearDepth + (farDepth - nearDepth) * t;
            const trail = 2 + 0.34 * 13;
            const tailDepth = meteor.toward ? headDepth + trail : Math.max(nearDepth * 0.9, headDepth - trail);
            const drift = time * 0.00012;
            const bx = meteor.bx + meteor.vx * 40 + Math.sin(drift + index) * 0.12;
            const by = meteor.by + meteor.vy * 40 + Math.cos(drift * 1.3 + index) * 0.1;
            const head = projectWorld(bx, by, camView.z - headDepth);
            const tail = projectWorld(bx, by, camView.z - tailDepth);
            const lengthPx = Math.hypot(head.x - tail.x, head.y - tail.y);
            if (lengthPx < 2) continue;
            const near = clamp(1 - (headDepth - nearDepth) / (farDepth - nearDepth), 0, 1);
            const farFade = clamp((farDepth - headDepth) / 6, 0, 1);
            const nearFade = clamp((headDepth - nearDepth) / 1.6, 0, 1);
            const alpha = (0.16 + near * 0.55) * strength * envelope * meteor.strength * (meteor.toward ? 1 : 0.55) * farFade * nearFade;
            if (alpha <= 0.01) continue;
            const thickness = (0.7 + near * 2.2) * clamp(strength, 0.2, 3) * 0.8;
            context2d.strokeStyle = `rgba(255,255,255,${(alpha * 0.3).toFixed(3)})`;
            context2d.lineWidth = thickness * (2.4 + near * 3.2);
            context2d.beginPath();
            context2d.moveTo(tail.x, tail.y);
            context2d.lineTo(head.x, head.y);
            context2d.stroke();
            const gradient = context2d.createLinearGradient(tail.x, tail.y, head.x, head.y);
            gradient.addColorStop(0, 'rgba(255,255,255,0)');
            gradient.addColorStop(0.55, `rgba(255,255,255,${(alpha * 0.5).toFixed(3)})`);
            gradient.addColorStop(1, `rgba(255,255,255,${alpha.toFixed(3)})`);
            context2d.strokeStyle = gradient;
            context2d.lineWidth = thickness * (0.7 + near * 1.6);
            context2d.beginPath();
            context2d.moveTo(tail.x, tail.y);
            context2d.lineTo(head.x, head.y);
            context2d.stroke();
            const glowRadius = (2 + near * 6) * 0.8;
            if (glowRadius > 2.2) {
                context2d.globalAlpha = Math.min(1, alpha * 1.8);
                context2d.drawImage(glowSprite, head.x - glowRadius, head.y - glowRadius, glowRadius * 2, glowRadius * 2);
                context2d.globalAlpha = 1;
            }
        }
        context2d.restore();
    };

    const drawRug = (time) => {
        if (!settings.rugVisible || settings.rugOpacity <= 0) return;
        const opacity = clamp(settings.rugOpacity, 0, 1);
        const gap = 1.1;
        const scroll = (time * 0.00018) % gap;
        const nearZ = camView.z - 1.3;
        const farZ = camView.z - 30;
        const halfW = settings.rugWidth;
        const nearY = projectWorld(0, 0, nearZ).y;
        const farY = projectWorld(0, 0, farZ).y;
        const rugTint = settings.rugColor;
        const leftNear = projectWorld(-halfW, 0, nearZ);
        const rightNear = projectWorld(halfW, 0, nearZ);
        const leftFar = projectWorld(-halfW, 0, farZ);
        const rightFar = projectWorld(halfW, 0, farZ);

        context2d.save();
        context2d.beginPath();
        context2d.moveTo(leftNear.x, leftNear.y);
        context2d.lineTo(leftFar.x, leftFar.y);
        context2d.lineTo(rightFar.x, rightFar.y);
        context2d.lineTo(rightNear.x, rightNear.y);
        context2d.closePath();
        const bodyGradient = context2d.createLinearGradient(0, farY, 0, nearY);
        bodyGradient.addColorStop(0, rgba(rugTint, 0));
        bodyGradient.addColorStop(0.12, rgba(rugTint, 0.34 * opacity));
        bodyGradient.addColorStop(0.42, rgba(rugTint, 0.72 * opacity));
        bodyGradient.addColorStop(1, rgba(rugTint, 0.92 * opacity));
        context2d.fillStyle = bodyGradient;
        context2d.shadowColor = rgba(rugTint, 0.4 * opacity);
        context2d.shadowBlur = Math.max(10, width * 0.014);
        context2d.fill();
        context2d.shadowBlur = 0;

        const bandHalf = gap * 0.14;
        const bandBase = camView.z - scroll;
        const firstBand = Math.ceil((bandBase - 30) / gap);
        const lastBand = Math.floor((bandBase - 1.3) / gap);
        for (let band = firstBand; band <= lastBand; band += 1) {
            const worldZ = band * gap + scroll;
            const depthMid = camView.z - worldZ;
            const fog = smoothstep(36, 9.6, depthMid);
            const nearFade = smoothstep(1.2, 2.47, depthMid);
            const accent = band % 4 === 0 ? 1.6 : 1;
            const alpha = 0.24 * accent * fog * nearFade * opacity;
            if (alpha <= 0.004) continue;
            const bandFarL = projectWorld(-halfW, 0, worldZ - bandHalf);
            const bandFarR = projectWorld(halfW, 0, worldZ - bandHalf);
            const bandNearR = projectWorld(halfW, 0, worldZ + bandHalf);
            const bandNearL = projectWorld(-halfW, 0, worldZ + bandHalf);
            context2d.beginPath();
            context2d.moveTo(bandFarL.x, bandFarL.y);
            context2d.lineTo(bandFarR.x, bandFarR.y);
            context2d.lineTo(bandNearR.x, bandNearR.y);
            context2d.lineTo(bandNearL.x, bandNearL.y);
            context2d.closePath();
            context2d.fillStyle = rgba(mixHex(rugTint, '#7f9a8f', 0.55), alpha);
            context2d.fill();
        }

        for (const side of [-1, 1]) {
            const x = side * (halfW - 0.13);
            const edgeNear = projectWorld(x, 0, nearZ);
            const edgeFar = projectWorld(x, 0, farZ);
            const stitch = context2d.createLinearGradient(0, farY, 0, nearY);
            stitch.addColorStop(0, rgba(mixHex(rugTint, '#7f9a8f', 0.55), 0));
            stitch.addColorStop(0.5, rgba(mixHex(rugTint, '#7f9a8f', 0.55), 0.2 * opacity));
            stitch.addColorStop(1, rgba(mixHex(rugTint, '#7f9a8f', 0.55), 0.42 * opacity));
            context2d.strokeStyle = stitch;
            context2d.lineWidth = Math.max(1.4, width * 0.002);
            context2d.beginPath();
            context2d.moveTo(edgeFar.x, edgeFar.y);
            context2d.lineTo(edgeNear.x, edgeNear.y);
            context2d.stroke();
        }

        const haze = mixHex(settings.bgTop, settings.bgBottom, 0.45);
        const dissolve = context2d.createLinearGradient(0, farY, 0, farY + (nearY - farY) * 0.26);
        dissolve.addColorStop(0, rgba(haze, 0.96));
        dissolve.addColorStop(0.4, rgba(haze, 0.58));
        dissolve.addColorStop(1, rgba(haze, 0));
        context2d.save();
        context2d.clip();
        context2d.fillStyle = dissolve;
        context2d.fillRect(Math.min(leftFar.x, leftNear.x) - 2, farY - 40, Math.abs(rightFar.x - leftFar.x) + 4, nearY - farY + 80);
        context2d.restore();
        context2d.restore();
    };

    const drawParticles = (time) => {
        if (particles.length === 0) return;
        const f = focal();
        const range = 30;
        const near = 1.2;
        const cam = camView.z;
        context2d.save();
        for (const particle of particles) {
            const raw = cam + particle.depth + time * 0.001 * particle.speed;
            const depth = (((raw - near) % range) + range) % range + near;
            const wobbleX = Math.sin(time * 0.00013 * particle.drift + particle.depth) * 0.07;
            const wobbleY = Math.cos(time * 0.00011 * particle.drift + particle.depth * 1.7) * 0.05;
            const projected = projectWorld(particle.x + wobbleX, particle.y + wobbleY, camView.z - depth);
            const radius = Math.min(9, Math.max(0.35, ((particle.size * settings.particleSize) * f) / depth));
            const nearFade = Math.min(1, Math.max(0, (depth - near) / 1.4));
            const farFade = Math.min(1, Math.max(0, (range - depth) / 9));
            const alpha = particle.alpha * nearFade * farFade * 0.9;
            if (alpha <= 0.004) continue;
            const glow = radius * 2.6;
            context2d.globalAlpha = alpha;
            context2d.drawImage(glowSprite, projected.x - glow, projected.y - glow, glow * 2, glow * 2);
        }
        context2d.globalAlpha = 1;
        context2d.restore();
    };

    const drawBackground = (time) => {
        rebuildGradients();
        context2d.setTransform(dpr, 0, 0, dpr, 0, 0);
        context2d.clearRect(0, 0, width, height);
        if (!gradientCache) return;
        const transparent = Boolean(surface.transparent);
        context2d.globalAlpha = transparent ? 0.62 : 1;
        context2d.fillStyle = gradientCache.sky;
        context2d.fillRect(0, 0, width, height);
        context2d.globalAlpha = 1;
        drawMeteors(time);
        context2d.fillStyle = gradientCache.glow;
        context2d.fillRect(0, 0, width, height);
        context2d.fillStyle = gradientCache.bloom;
        context2d.fillRect(0, 0, width, height);
        context2d.fillStyle = gradientCache.horizon;
        context2d.fillRect(0, 0, width, height);
        drawRug(time);
        context2d.fillStyle = gradientCache.floorShade;
        context2d.fillRect(0, 0, width, height);
        drawParticles(time);
        context2d.fillStyle = gradientCache.vignette;
        context2d.fillRect(0, 0, width, height);
        if (noisePattern && settings.grain > 0) {
            context2d.globalAlpha = clamp(settings.grain, 0, 0.2);
            context2d.fillStyle = noisePattern;
            context2d.fillRect(0, 0, width, height);
            context2d.globalAlpha = 1;
        }
    };

    /* ── 每帧：镜头 + 逐词 ─────────────────────────────────── */

    const indexAt = (seconds) => {
        if (sceneLines.length === 0) return -1;
        let found = 0;
        for (let index = 0; index < sceneLines.length; index += 1) {
            if (sceneLines[index].start <= seconds + 0.001) found = index;
            else break;
        }
        return found;
    };

    const lineProgressAt = (index, seconds) => {
        const line = sceneLines[index];
        if (!line) return 0;
        return clamp((seconds - line.start) / Math.max(0.36, line.end - line.start), 0, 1);
    };

    const renderWords = (seconds, dt, paused) => {
        if (sceneLines.length === 0 || camZ === null) return;
        const showText = ctx.getDisplay().showText;
        wordsLayer.style.visibility = showText ? 'visible' : 'hidden';
        if (!showText) return;

        const f = focal();
        const planeUnit = 7.6 / f;
        const active = displayFocus;
        const progress = lineProgressAt(active, seconds);
        const neighbors = Math.max(0, Math.min(2, Number(settings.neighborLines) || 0));
        const windowStart = Math.max(0, active - neighbors - 1);
        const windowEnd = Math.min(sceneLines.length - 1, active + neighbors + 4);
        for (let index = windowStart; index <= windowEnd; index += 1) ensureLine(index);
        for (const index of [...lineEls.keys()]) {
            if (index < windowStart || index > windowEnd) dropLine(index);
        }

        for (let index = windowStart; index <= windowEnd; index += 1) {
            const line = sceneLines[index];
            const element = lineEls.get(index);
            if (!line || !element) continue;
            const depth = camZ - line.z;
            const distance = index - active;
            let base;
            if (distance === 0) base = 1;
            else if (distance > 0) {
                const anticipation = smoothstep(0.66, 1, progress);
                base = Math.max(0.02, 0.1 * Math.pow(0.4, distance - 1)) * anticipation;
            } else {
                base = Math.max(0, 0.18 * Math.pow(0.38, -distance - 1));
            }
            const fog = smoothstep(FOG_FAR_DEPTH, FOG_NEAR_DEPTH, depth);
            const targetAlpha = base * fog;
            const previous = lineAlpha.get(index) ?? targetAlpha;
            const alpha = paused ? targetAlpha : damp(previous, targetAlpha, 6.5, dt);
            lineAlpha.set(index, alpha);
            const blurPx = index === active ? 0 : Math.min(2.4, (1 - alpha) * 3.4);
            const blurValue = blurPx > 0.25 ? `blur(${blurPx.toFixed(2)}px)` : '';
            if (element.style.filter !== blurValue) element.style.filter = blurValue;
            element.style.zIndex = String(Math.max(1, 4000 - Math.round(depth * 40)));

            for (const word of line.layout) {
                const span = word.span;
                if (!span) continue;
                const wordDepth = depth + word.depth;
                const nearFade = smoothstep(4.2, 6.4, wordDepth);
                const fade = alpha * nearFade;
                if (wordDepth <= 1.2 || fade <= 0.012) {
                    if (span.style.opacity !== '0') span.style.opacity = '0';
                    continue;
                }
                const entrance = settings.entrance
                    ? clamp((seconds - word.start - word.entDelayMs / 1000) / Math.max(0.001, word.entMs / 1000), 0, 1)
                    : 1;
                if (entrance <= 0) {
                    if (span.style.opacity !== '0') span.style.opacity = '0';
                    continue;
                }
                const ease = 1 - Math.pow(1 - entrance, 3);
                let state = 0;
                if (distance < 0) state = 1;
                else if (distance === 0) {
                    if (seconds >= word.end) state = 1;
                    else if (seconds >= word.start) state = 2;
                }
                if (state !== word.state) {
                    word.state = state;
                    const keyword = word.keyword && settings.keywordColoring;
                    const baseColor = keyword ? word.color : settings.textColor;
                    const lighten = keyword ? (state === 2 ? 0.22 : state === 1 ? 0.12 : 0.04) : (state === 2 ? 0.32 : state === 1 ? 0.14 : 0);
                    const color = mixHex(baseColor || '#fff9f2', '#ffffff', lighten);
                    span.style.color = color;
                    const baseShadow = '0 12px 32px rgba(19,83,66,0.26)';
                    if (state === 2 && settings.glow > 0) {
                        const [r, g, b] = hexChannels(color);
                        const glow = clamp(settings.glow, 0, 2);
                        span.style.textShadow = `0 0 ${(22 * glow).toFixed(1)}px rgba(${r},${g},${b},${(0.55 * glow).toFixed(3)}), 0 0 ${(64 * glow).toFixed(1)}px rgba(${r},${g},${b},${(0.26 * glow).toFixed(3)}), ${baseShadow}`;
                    } else {
                        span.style.textShadow = baseShadow;
                    }
                }
                word.pop = damp(word.pop ?? 0, state === 2 ? 1 : 0, 14, dt);
                const enterScale = 1 + 0.22 * (1 - ease);
                const scale = (7.6 / wordDepth) * enterScale * (1 + (word.pop || 0) * (0.05 + energy * 0.03));
                const seedPhase = word.nx * 41.7 + word.ny * 23.3;
                const floatX = Math.sin(seconds * 0.42 + seedPhase) * 2.4;
                const floatY = Math.sin(seconds * 0.61 + seedPhase * 1.7) * 3.2;
                const projected = projectWorld(
                    word.nx * width * planeUnit,
                    0.9 - word.ny * height * planeUnit,
                    line.z - word.depth,
                );
                const x = projected.x + floatX + word.entDx * (1 - ease);
                const y = projected.y + floatY + word.entDy * (1 - ease);
                const stateAlpha = state === 2 ? 1 : state === 1 ? 0.98 : 0.92;
                const opacity = clamp(fade * stateAlpha * ease, 0, 1);
                const transform = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0) scale(${scale.toFixed(3)}) rotate(${(word.rot + word.entRot * (1 - ease) + camRollEff * (180 / Math.PI)).toFixed(2)}deg) translate(-50%, -50%)`;
                if (span.style.opacity !== opacity.toFixed(3)) span.style.opacity = opacity.toFixed(3);
                if (span.style.transform !== transform) span.style.transform = transform;
                const wordBlur = (1 - ease) * 4.5;
                const wordFilter = wordBlur > 0.2 ? `blur(${wordBlur.toFixed(2)}px)` : '';
                if (span.style.filter !== wordFilter) span.style.filter = wordFilter;
            }
        }
    };

    const renderTitle = (seconds) => {
        const song = ctx.song;
        const firstStart = sceneLines[0]?.layout?.[0]?.start ?? sceneLines[0]?.start ?? Infinity;
        const show = Boolean(song?.title) && hasLyrics && seconds < firstStart - 0.2 && ctx.getDisplay().showText;
        titleCard.classList.toggle('folr-on', show);
        if (!show) return;
        const nameSize = Math.round(height * 0.062 * 10) / 10;
        if (titleName.textContent !== song.title) titleName.textContent = song.title;
        if (titleArtist.textContent !== (song.artist || '')) titleArtist.textContent = song.artist || '';
        titleName.style.fontSize = `${nameSize}px`;
        titleArtist.style.fontSize = `${Math.max(12, Math.round(nameSize * 0.3))}px`;
        titleCard.style.color = settings.textColor;
        titleCard.style.fontFamily = fontStack;
    };

    const render = () => {
        if (disposed) return;
        const now = performance.now();
        const dt = lastNow > 0 ? clamp((now - lastNow) / 1000, 0.001, 0.08) : 0.016;
        lastNow = now;
        const sizeChanged = readSize();
        if (sizeChanged && width > 1 && height > 1) {
            layoutKey = '';
            buildLayout();
        }
        if (width < 2 || height < 2) return;

        const seconds = ctx.lyricTime.get();
        const paused = ctx.isPaused();
        const seeked = Math.abs(seconds - lastTime) > 1.5;
        energy = damp(energy, clamp(ctx.audio.getPower(), 0, 1), 6, dt);

        if (sceneLines.length > 0) {
            const index = indexAt(seconds);
            activeIndex = index;
            let focus = index;
            const firstStart = (i) => sceneLines[i]?.layout?.[0]?.start ?? sceneLines[i]?.start ?? 0;
            while (focus > 0 && seconds < firstStart(focus) - 0.06) focus -= 1;
            displayFocus = focus;
            const line = sceneLines[focus];
            const progress = lineProgressAt(focus, seconds);
            const creep = smoothstep(0, 1, progress) * 0.5;
            const targetZ = line.z + 7.6 - creep;
            const targetRoll = rolls[focus] ?? 0;
            if (camZ === null || seeked) {
                camZ = targetZ;
                camRoll = targetRoll;
            } else {
                camZ = damp(camZ, targetZ, paused ? 8 : 3.4, dt);
                camRoll = damp(camRoll, targetRoll, CAM_ROLL_DAMP, dt);
            }
        } else if (camZ === null) {
            camZ = 0;
        }

        const shakeT = now * 0.001;
        const amp = (paused ? 0.62 : 1) * clamp(settings.shake, 0, 2);
        const wobble = (a, b, c) => Math.sin(shakeT * a) * 0.58 + Math.sin(shakeT * b + 1.3) * 0.29 + Math.sin(shakeT * c + 2.6) * 0.13;
        const shakeX = wobble(0.61, 1.37, 2.53) * SHAKE_X * amp;
        const shakeY = wobble(0.73, 1.61, 2.91) * SHAKE_Y * amp;
        const shakeRoll = wobble(0.94, 2.21, 3.61) * SHAKE_ROLL * amp;
        const shakeYaw = wobble(0.83, 1.97, 3.11) * SHAKE_YAW * amp;
        const shakePitch = wobble(0.67, 1.79, 3.37) * SHAKE_PITCH * amp;

        camRollEff = camRoll + shakeRoll;
        camView.x = shakeX;
        camView.y = 0.9 + shakeY;
        camView.z = Number.isFinite(camZ) ? camZ : 0;
        camCosRoll = Math.cos(camRollEff);
        camSinRoll = Math.sin(camRollEff);
        camCosYaw = Math.cos(shakeYaw);
        camSinYaw = Math.sin(shakeYaw);
        camCosPitch = Math.cos(shakePitch);
        camSinPitch = Math.sin(shakePitch);

        ensureMeteors();
        ensureParticles();
        drawBackground(now);
        if (sceneLines.length > 0) renderWords(seconds, paused ? 0 : dt, paused);
        renderTitle(seconds);
        hint.classList.toggle('folr-on', !hasLyrics);
        if (!hasLyrics) {
            hint.style.color = settings.textColor;
            hint.style.fontFamily = fontStack;
            hint.style.fontSize = `${Math.max(20, height * 0.05)}px`;
        }
        lastTime = seconds;
        if (!firstPainted) firstPainted = true;
    };

    readSize();
    refreshTheme();
    if (document.fonts?.ready?.then) {
        document.fonts.ready.then(() => {
            if (disposed) return;
            layoutKey = '';
            buildLayout();
        }).catch(() => {
        });
    }

    ctx.onResize(() => {
        if (readSize()) {
            layoutKey = '';
            if (width > 1 && height > 1) buildLayout();
        }
    });

    ctx.onFrame(render);

    ctx.onChange(() => {
        const nextSettings = settingsOf();
        const nextKey = JSON.stringify(nextSettings);
        const previousSettings = settings;
        const themeBefore = theme;
        const scaleBefore = displayFontScale;
        displayFontScale = clamp(ctx.getDisplay().lyricsFontScale || 1, 0.4, 2.5);
        const layoutFieldsChanged = (
            nextSettings.spreadX !== previousSettings.spreadX
            || nextSettings.rotation !== previousSettings.rotation
            || nextSettings.entrance !== previousSettings.entrance
            || nextSettings.entranceMs !== previousSettings.entranceMs
            || nextSettings.roll !== previousSettings.roll
            || scaleBefore !== displayFontScale
        );
        const colorFieldsChanged = (
            nextSettings.textColor !== previousSettings.textColor
            || nextSettings.keywordColoring !== previousSettings.keywordColoring
            || nextSettings.autoKeywords !== previousSettings.autoKeywords
            || nextSettings.glow !== previousSettings.glow
            || nextSettings.keywordScale !== previousSettings.keywordScale
        );
        if (nextKey !== settingsKey) {
            settings = nextSettings;
            settingsKey = nextKey;
            root.style.setProperty('--folr-ink', settings.textColor);
        }
        if (ctx.getTheme() !== themeBefore) {
            refreshTheme();
            settingsKey = JSON.stringify(settings);
            return;
        }
        if (layoutFieldsChanged) {
            if (width > 1) buildLayout();
        } else if (colorFieldsChanged) {
            // 颜色是挂在已创建的元素上的；清掉这一行，下一帧按新颜色重建。
            for (const element of lineEls.values()) element.remove();
            lineEls.clear();
            lineAlpha.clear();
        }
    });

    return () => {
        disposed = true;
        for (const element of lineEls.values()) element.remove();
        lineEls.clear();
        root.remove();
    };
};

export default function activate(folium) {
    folium.registries.visualizers.register({
        id: 'room',
        label: {'zh-CN': '房间', en: 'Room'},
        order: 460,
        hostLayers: {background: false, subtitles: true},
        settings: SETTINGS,
        mount: (container, ctx) => mountRoom(folium, container, ctx),
    });
}
