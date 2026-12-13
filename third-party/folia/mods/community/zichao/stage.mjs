// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/stage.mjs
// 字潮的挂载点：把 Muci 那份 skin（layout.js + director.js + manifest 的 let 公式）跑起来，
// 用自己的 canvas 渲染层画歌词、镜头和后处理。

import {SKIN} from './skin.mjs';
import {directorHost, nextLine, nextInterlude, placeSlots} from './director.mjs';
import {ExpressionRuntime, LetBag, cssColor, parseColor, mixColor, makeColor} from './expr.mjs';
import {LyricsPost} from './post.mjs';
import {drawSlot, drawBacking, weightCss} from './slots.mjs';
import {drawDecor, drawComets, drawAccents} from './stageArt.mjs';
import {drawTitleCard, drawPause} from './cards.mjs';
import {LUTS} from './lutdata.mjs';

const LUT_FILES = {
    'luts/F-8840-LOG.cube': 'F-8840-LOG.cube',
    'luts/F-9300-LOG.cube': 'F-9300-LOG.cube',
    'luts/DELUTS_CLOG3_Look_29.cube': 'DELUTS_CLOG3_Look_29.cube',
    'luts/C-8020-LOG.cube': 'C-8020-LOG.cube',
};

const DEFAULT_PARAMS = Object.fromEntries((SKIN.parameters || []).map((item) => [item.id, item.defaultValue]));

const clamp = (value, lo, hi) => Math.min(hi, Math.max(lo, value));

const decodeLut = (base64) => {
    const binary = atob(base64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
    return bytes;
};

const lutCache = new Map();
const getLut = (file, size) => {
    const key = file;
    if (lutCache.has(key)) return lutCache.get(key);
    const raw = LUTS[file];
    if (!raw) return null;
    const data = {size: raw.size, bytes: decodeLut(raw.data)};
    lutCache.set(key, data);
    return data;
};

/** 从 Folia 的 theme 造出 Muci skin 读的主题：强调色、和声色、背景主色与色板。 */
const buildTheme = (theme, settings, fontStack) => {
    const accent = parseColor(theme.accentColor) || makeColor(0.72, 0.12, 0.08);
    const harmony = parseColor(theme.secondaryColor) || accent;
    const background = parseColor(theme.backgroundColor) || makeColor(0.12, 0.01, null);
    const primary = parseColor(theme.primaryColor) || makeColor(0.95, 0.01, null);
    return {
        accent,
        lyricHarmony: harmony,
        artBackgroundPrimary: background,
        artSwatches: [accent, harmony, background, primary],
        background,
        primary,
        fontStack,
        isDaylight: Boolean(theme.isDaylight),
    };
};

const DEBUG = typeof location !== 'undefined' ? new URLSearchParams(location.search).get('debug') || '' : '';

export const mountZichao = async (container, ctx, folium) => {

    const settings = () => ({...DEFAULT_PARAMS, ...(ctx.getSettings() || {})});

    // 字体跟随宿主：用 Folia 当前主题的字体栈（用户自己选的那套）。
    const fontPreset = () => {
        const theme = ctx.getTheme();
        const weight = typeof folium.theme.resolveFontWeight === 'function'
            ? folium.theme.resolveFontWeight(theme, 700)
            : 700;
        return {
            stack: folium.theme.resolveFontStack(theme),
            weight,
        };
    };

    // ---------------- DOM ----------------
    const root = document.createElement('div');
    root.className = 'zc-root';
    root.innerHTML = `
        <canvas class="zc-bg"></canvas>
        <canvas class="zc-dust"></canvas>
        <canvas class="zc-post"></canvas>
        <div class="zc-bar zc-bar-top"></div>
        <div class="zc-bar zc-bar-bottom"></div>
        <div class="zc-bar zc-bar-left"></div>
        <div class="zc-bar zc-bar-right"></div>
    `;
    container.appendChild(root);

    const style = document.createElement('style');
    style.textContent = `
    .zc-root { position: absolute; inset: 0; overflow: hidden; background: transparent; pointer-events: none; }
    .zc-root canvas { position: absolute; left: 0; top: 0; width: 100%; height: 100%; display: block; }
    .zc-bg { z-index: 0; }
    .zc-dust { z-index: 1; }
    .zc-post { z-index: 2; will-change: transform; transform-origin: 50% 50%; }
    .zc-bar { position: absolute; background: #000; z-index: 3; pointer-events: none; opacity: 0; transition: opacity .45s ease; }
    .zc-bar-top { left: 0; right: 0; top: 0; }
    .zc-bar-bottom { left: 0; right: 0; bottom: 0; }
    .zc-bar-left { top: 0; bottom: 0; left: 0; }
    .zc-bar-right { top: 0; bottom: 0; right: 0; }
    `;
    root.appendChild(style);

    const bgCanvas = root.querySelector('.zc-bg');
    const dustCanvas = root.querySelector('.zc-dust');
    const postCanvas = root.querySelector('.zc-post');
    const bars = {
        top: root.querySelector('.zc-bar-top'),
        bottom: root.querySelector('.zc-bar-bottom'),
        left: root.querySelector('.zc-bar-left'),
        right: root.querySelector('.zc-bar-right'),
    };

    const textCanvas = document.createElement('canvas');
    const glowCanvas = document.createElement('canvas');
    const textCtx = textCanvas.getContext('2d');
    const glowCtx = glowCanvas.getContext('2d');
    const dustCtx = dustCanvas.getContext('2d');
    const post = new LyricsPost(postCanvas);

    // ---------------- 测量 ----------------
    const measureCanvas = document.createElement('canvas');
    const measureCtx = measureCanvas.getContext('2d');
    const measureFont = (size, weight) => {
        const preset = fontPreset();
        return `${weightCss({__fontWeight: weight}, true)} ${size.toFixed(3)}px ${preset.stack}`;
    };
    const measureText = (value, size, weight) => {
        if (!value || !(size > 0)) return 0;
        const weightName = weight || 'heavy';
        measureCtx.font = measureFont(size, weightName);
        return measureCtx.measureText(String(value)).width;
    };
    const textHeight = (value, size, width) => {
        if (!value || !(size > 0)) return 0;
        if (!(width > 0)) return size;
        measureCtx.font = measureFont(size, 'heavy');
        const text = String(value);
        let rows = 1;
        let current = '';
        for (const ch of Array.from(text)) {
            const next = current + ch;
            if (measureCtx.measureText(next).width > width && current) {
                rows += 1;
                current = ch;
            } else {
                current = next;
            }
        }
        return rows * size * 1.25;
    };

    const runtime = new ExpressionRuntime({measureText, textHeight});
    runtime.tokens = SKIN.scenes?.fullscreen?.motion?.tokens || {};

    // layout.mjs 沿用 Muci 的全局 host 契约（测量与断词）。
    globalThis.host = {
        measureText: (value, size, weight) => measureText(value, size, weight),
        lineHeight: (font, weight, size) => size,
        wordStarts: (value) => {
            const text = String(value || '');
            const starts = [];
            for (let index = 0; index < text.length; index += 1) if (/\S/.test(text[index])) starts.push(index);
            return starts;
        },
    };

    directorHost.measureText = (text, size, weight) => measureText(text, size, weight);
    directorHost.lineHeight = (font, weight, size) => size * 1.0;

    // ---------------- 状态 ----------------
    const emptyCamNext = () => ({
        k: 1,
        x: 0,
        y: 0,
        ay: 0,
        zoom: 1,
        roll: 0,
        spin: 0,
        curve: 'camLine',
        at: 100000,
        scrollX: 0,
        scrollY: 0
    });
    const emptyCap = () => ({text: '', size: 40, wrap: 600, w: 0, h: 0, y: 0, start: 0});
    const emptyLine = () => ({
        index: -2, track: '', text: '', translation: '', spread: 0, t0: 0, dur: 4, out: 0.45, k: 1,
        font: {}, family: -1, prevFamily: -1, size: [0, 0], box: [0, 0], items: [], n: 0, partner: -1,
        voice: 0, lane: 0, shot: -1, leave: null, nm: 0, nb: 0, backs: [{}, {}],
        hero: -1, heroItem: null, heroBox: {x: 0, y: 0, w: 0, h: 0}, heroTime: [0, 0],
        accent: {on: 0, start: -100000, dur: 1, kind: -1, flash: 0, focusAt: null, focusSeed: 0, sinceFocus: 4},
        entry: {bounce: 0.2, time: 0.9, min: 0.45},
        cam: {x: 0, y: 0, ay: 0, lift: 0, zoom: 1, curve: 'camLine', head: 0, roll: 0, spin: 0, scrollX: 0, scrollY: 0},
        camNext: emptyCamNext(), cap: emptyCap(),
        comet: {count: 0, angle: 90, sweep: 1, word: -1}, ornament: -1,
        run: 1, handoff: null, handoffAt: -100,
        ghost: {x: 0, y: 0, scale: 0, text: ''},
        fade: 0.4, upcoming: null, live: 0,
    });
    const normalizeLine = (record) => {
        if (!record || typeof record !== 'object') return emptyLine();
        if (!record.camNext) record.camNext = emptyCamNext();
        if (!record.cap) record.cap = emptyCap();
        record.accent = {
            on: 0,
            start: -100000,
            dur: 1,
            kind: -1,
            flash: 0,
            focusAt: null,
            focusSeed: 0,
            sinceFocus: 4, ...(record.accent || {})
        };
        if (!record.comet) record.comet = {count: 0, angle: 90, sweep: 1, word: -1};
        if (!record.ghost) record.ghost = {x: 0, y: 0, scale: 0, text: ''};
        if (!Array.isArray(record.backs)) record.backs = [{}, {}];
        return record;
    };
    const state = {
        line: emptyLine(),
        slots: [],
        word: {x: 0, y: 0, w: 0, h: 0},
        gap: {on: 0, t0: -100000, count: 0, kind: 0, dots: 3},
        stageHidden: 0,
        lyricsDone: 0,
        infoScroll: 0,
        infoBg: {},
        infoDoc: {},
        infoCloseHover: 0,
        infoScrollX: 0,
        infoZoom: 1,
        grab: {on: 0, x: 0, y: 0},
    };

    let width = 2;
    let height = 2;
    let stageW = 2;
    let stageH = 2;
    let stageMin = 2;
    let stageMax = 2;
    let lastFrameAt = 0;
    let disposed = false;
    let lastLatchSignature = '';
    let lastLineIndex = -2;
    let lyricDoc = {current: null, next: null, previous: null, upcoming: [], currentIndex: -1};
    let lastThemeKey = '';
    let lastLutKey = '';
    let lastUniforms = null;
    let nextPaintAt = 0;

    // 粒子（背景微尘）状态
    let dust = [];

    const themeFor = () => {
        const preset = fontPreset();
        const theme = buildTheme(ctx.getTheme(), settings(), preset.stack);
        return theme;
    };

    const mapLine = (line) => {
        if (!line) return null;
        const words = (line.words || []).map((word) => ({
            text: word.text,
            start: word.startTime,
            end: word.endTime,
        }));
        if (!words.length) words.push({text: line.fullText || '', start: line.startTime || 0, end: line.endTime || 0});
        const background = Array.isArray(line.backgroundVocals) && line.backgroundVocals.length
            ? {
                text: line.backgroundVocals[0].text,
                start: line.backgroundVocals[0].startTime,
                end: line.backgroundVocals[0].endTime,
                words: (line.backgroundVocals[0].words || []).map((word) => ({
                    text: word.text,
                    start: word.startTime,
                    end: word.endTime
                })),
            }
            : null;
        return {
            text: line.fullText || '',
            start: line.startTime || 0,
            end: line.endTime ?? line.startTime ?? 0,
            words,
            translation: line.translation || '',
            agent: line.agentId || '',
            isDuet: false,
            background,
        };
    };

    const refreshLyrics = (time) => {
        const lines = ctx.lines || [];
        const lead = Number(settings().lyricsLead) || 0;
        const clockLyrics = time + lead;
        let currentIndex = -1;
        for (let index = 0; index < lines.length; index += 1) {
            if ((lines[index].startTime || 0) <= clockLyrics) currentIndex = index;
            else break;
        }
        const current = mapLine(lines[currentIndex] || null);
        const next = mapLine(lines[currentIndex + 1] || null);
        const previous = mapLine(lines[currentIndex - 1] || null);
        const upcoming = [mapLine(lines[currentIndex + 2] || null), mapLine(lines[currentIndex + 3] || null)];
        lyricDoc = {current, next, previous, upcoming, currentIndex, clockLyrics};
        return clockLyrics;
    };

    const wordIndexFor = (current, clockLyrics) => {
        if (!current) return 0;
        let index = 0;
        (current.words || []).forEach((word, position) => {
            if ((word.start ?? 0) <= clockLyrics + 0.001) index = position;
        });
        return index;
    };

    const inGapFor = (current, next, clockLyrics) => {
        if (!current) return false;
        if (next && next.start < 100000) return clockLyrics < next.start - 3 && clockLyrics > (current.end ?? 0) + 1.2;
        return clockLyrics > (current.end ?? 0) + 3;
    };

    const computeStage = () => {
        const params = settings();
        const viewport = {width, height, min: Math.min(width, height), max: Math.max(width, height)};
        const aspect = params.cinema ? cinemAspect(params.cinemaAspect) : 0;
        const targetW = aspect > 0 ? Math.min(width, height * aspect) : width;
        const targetH = aspect > 0 ? Math.min(height, width / aspect) : height;
        stageW = Math.max(2, targetW);
        stageH = Math.max(2, targetH);
        stageMin = Math.min(stageW, stageH);
        stageMax = Math.max(stageW, stageH);
        return {params, viewport};
    };

    const cinemAspect = (value) => {
        switch (value) {
            case 'academy':
                return 1.37;
            case 'imax':
                return 1.43;
            case 'flat':
                return 1.85;
            case 'scope':
                return 2.39;
            default:
                return 0;
        }
    };

    /*
     * 镜头：Muci 的场景是 3D 相机（x/y 平移、zoom、roll、rotationX/Y 与透视）。
     * 直接把镜头画进 2D 画布：平移已经由各元素的位置减掉，这里只补绕画面中心的
     * 旋转/缩放和俯仰带来的斜切。不用 CSS 3D 变换——Chromium 对 WebGL 画布做 3D
     * 变换时会把上一帧和这一帧叠在一起（重影）。
     */
    const applyCameraTransform = (context, bag) => {
        const zoom = clamp(Number(bag.get('viewZoom') ?? 1), 0.05, 6);
        const roll = Number(bag.get('viewRoll') ?? 0) || 0;
        const tiltX = Number(bag.get('viewTiltX') ?? 0) || 0;
        const tiltY = Number(bag.get('viewTiltY') ?? 0) || 0;
        const perspective = clamp(Number(settings().perspective) || 1, 0.1, 1.5);
        const cx = stageW / 2;
        const cy = stageH / 2;
        context.translate(cx, cy);
        context.rotate((roll * Math.PI) / 180);
        const shearY = Math.tan((clamp(tiltX, -30, 30) * Math.PI) / 180) * 0.45 * perspective;
        const shearX = Math.tan((clamp(tiltY, -30, 30) * Math.PI) / 180) * 0.45 * perspective;
        context.transform(1, shearY, shearX, 1, 0, 0);
        context.scale(zoom, zoom);
        context.translate(-cx, -cy);
        return {zoom, roll, tiltX, tiltY};
    };

    const drawDust = (time, dt, theme) => {
        const params = settings();
        const amount = clamp(Number(params.particles) || 0, 0, 3);
        const dpr = Math.min(2, window.devicePixelRatio || 1);
        dustCtx.setTransform(1, 0, 0, 1, 0, 0);
        dustCtx.clearRect(0, 0, dustCanvas.width, dustCanvas.height);
        if (amount <= 0.001) return;
        const scale = width / Math.max(1, dustCanvas.width / dpr);
        dustCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
        const count = Math.round(160 * amount);
        while (dust.length < count) {
            dust.push({
                x: Math.random(),
                y: Math.random(),
                r: 0.4 + Math.random() * 1.2,
                phase: Math.random() * Math.PI * 2,
                speed: 0.004 + Math.random() * 0.01,
                alpha: 0.12 + Math.random() * 0.3,
            });
        }
        dust.length = Math.min(dust.length, count);
        const accent = cssColor(mixColor(theme.accent, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.8), 0.6);
        for (const mote of dust) {
            mote.y -= mote.speed * dt;
            if (mote.y < -0.02) {
                mote.y = 1.02;
                mote.x = Math.random();
            }
            const twinkle = 0.6 + 0.4 * Math.sin(time * 1.3 + mote.phase);
            dustCtx.globalAlpha = mote.alpha * twinkle;
            dustCtx.fillStyle = accent;
            dustCtx.beginPath();
            dustCtx.arc(mote.x * width, mote.y * height, mote.r * (width / 1600 + 0.6), 0, Math.PI * 2);
            dustCtx.fill();
        }
        dustCtx.globalAlpha = 1;
    };

    const resize = () => {
        const rect = root.getBoundingClientRect();
        width = Math.max(2, rect.width);
        height = Math.max(2, rect.height);
        const dpr = Math.min(2, window.devicePixelRatio || 1);
        textCanvas.width = Math.round(width * dpr);
        textCanvas.height = Math.round(height * dpr);
        glowCanvas.width = Math.max(2, Math.round(width * dpr * 0.5));
        glowCanvas.height = Math.max(2, Math.round(height * dpr * 0.5));
        dustCanvas.width = Math.round(width * dpr);
        dustCanvas.height = Math.round(height * dpr);
        post.setSize(width * dpr, height * dpr);
        computeStage();
        for (const bar of Object.values(bars)) bar.style.transition = 'none';
        applyBars();
    };

    const applyBars = () => {
        const params = settings();
        const cinema = params.cinema === true;
        const barH = cinema ? Math.max(0, (height - stageH) / 2) : 0;
        const barW = cinema ? Math.max(0, (width - stageW) / 2) : 0;
        bars.top.style.height = `${barH}px`;
        bars.bottom.style.height = `${barH}px`;
        bars.left.style.width = `${barW}px`;
        bars.right.style.width = `${barW}px`;
        bars.top.style.opacity = barH > 0.5 ? '1' : '0';
        bars.bottom.style.opacity = barH > 0.5 ? '1' : '0';
        bars.left.style.opacity = barW > 0.5 ? '1' : '0';
        bars.right.style.opacity = barW > 0.5 ? '1' : '0';
    };

    const makeBag = (line, scopeKey) => {
        const theme = themeFor();
        const params = settings();
        const viewport = {width, height, min: Math.min(width, height), max: Math.max(width, height)};
        const scope = {
            params,
            theme,
            viewport,
            host: {
                layout: {window: {height}},
                lyricsVisible: true,
                queueVisible: false,
                detailVisible: false,
                pointerInside: false,
                quickPanelVisible: false,
                popoutOpen: false,
                detail: {},
            },
            lyrics: {
                current: lyricDoc.current,
                next: lyricDoc.next,
                previous: lyricDoc.previous,
                upcoming: lyricDoc.upcoming,
                currentIndex: lyricDoc.currentIndex,
                lines: (ctx.lines || []).map((item) => ({
                    start: item.startTime,
                    end: item.endTime,
                    text: item.fullText
                })),
                available: true,
                lineCount: (ctx.lines || []).length,
                isInterlude: lyricDoc.currentIndex < 0,
                hasDuet: false,
                wordIndex: wordIndexFor(lyricDoc.current, lyricDoc.clockLyrics),
                prefs: {
                    showTranslation: ctx.getDisplay().showSubtitleTranslation !== false,
                    fontFamily: theme.fontStack,
                },
            },
            track: {
                id: (ctx.song && (ctx.song.id ?? ctx.song.title)) || 'song',
                title: (ctx.song && ctx.song.title) || '',
                artist: (ctx.song && ctx.song.artist) || '',
                album: (ctx.song && ctx.song.album) || '',
                duration: ctx.getDuration() || 0,
            },
            clock: {
                lyrics: lyricDoc.clockLyrics,
                remaining: Math.max(0, (ctx.getDuration() || 0) - lyricDoc.clockLyrics),
                seekOffset: 0
            },
            motion: {speed: 1},
            time: lyricDoc.clockLyrics,
            state,
            props: {line: line || {}, group: 0},
            item: {},
            glyph: {index: 0, count: 1, fontSize: 0},
            index: 0,
            ...runtime.helpers,
        };
        const bag = new LetBag(runtime, SKIN.let, scope, scopeKey);
        scope.let = bag.proxy;
        bag.scope = scope;
        return {bag, scope, theme};
    };

    let frameCount = 0;
    let frozen = false;
    const frame = (timestamp) => {
        if (disposed) return;
        if (frozen) return;
        frameCount += 1;
        if (DEBUG.includes('freeze') && frameCount > 120) frozen = true;
        const now = performance.now();
        const dt = lastFrameAt ? clamp((now - lastFrameAt) / 1000, 0.001, 0.1) : 1 / 60;
        lastFrameAt = now;
        runtime.setDelta(dt);
        runtime.frame += 1;

        const time = ctx.lyricTime.get();
        computeStage();
        const clockLyrics = refreshLyrics(time);
        const params = settings();
        const display = ctx.getDisplay();
        const theme = themeFor();
        runtime.viewport = {width, height, min: Math.min(width, height), max: Math.max(width, height)};

        // 换行：像 Muci 的 latch 一样调一次 director。
        const current = lyricDoc.current;
        const signature = `${(ctx.song && (ctx.song.id ?? ctx.song.title)) || ''}|${lyricDoc.currentIndex}|${current ? current.text : ''}`;
        if (signature !== lastLatchSignature) {
            lastLatchSignature = signature;
            const input = {
                index: lyricDoc.currentIndex,
                line: current,
                next: lyricDoc.next,
                before: lyricDoc.previous,
                after: lyricDoc.upcoming[1] || null,
                duet: false,
                now: clockLyrics,
                track: String((ctx.song && (ctx.song.id ?? ctx.song.title)) || ''),
                title: (ctx.song && ctx.song.title) || '',
                duration: ctx.getDuration() || 0,
                width: stageW,
                height: stageH,
                min: stageMin,
                translate: display.showSubtitleTranslation !== false,
                hidden: false,
                fonts: {
                    latin: 'youyou-yisong',
                    cjk: 'youyou-yisong',
                    weight: 'heavy',
                    tr: 'youyou-yisong',
                    trw: 'medium',
                    trk: 1,
                },
                params: {
                    size: 1.85,
                    font: params.font,
                    layout: params.layout,
                    accent: 0.75,
                    comets: params.comets,
                    bounce: params.bounce,
                    entry: 0.9,
                    entryMin: 0.45,
                    spinChance: params.spinChance,
                    spinAngle: params.spinAngle,
                    defocus: params.defocus,
                },
            };
            // Muci 的 let.size/entry/accent 来自 emphasis/tempo 参数，按同一组公式算好再喂给 director。
            const tempoK = clamp(Number(params.tempo) || 0, 0, 1);
            const emphK = clamp(Number(params.emphasis) || 0, 0, 1);
            const mixValue = (a, b, t) => a + (b - a) * t;
            input.params.accent = emphK < 0.5 ? mixValue(0.6, 2, 2 * emphK) : mixValue(2, 2.8, 2 * emphK - 1);
            input.params.entry = tempoK < 0.5 ? mixValue(2, 1.4, 2 * tempoK) : mixValue(1.4, 0.8, 2 * tempoK - 1);
            input.params.entryMin = tempoK < 0.5 ? mixValue(0.95, 0.65, 2 * tempoK) : mixValue(0.65, 0.35, 2 * tempoK - 1);
            state.line = normalizeLine(nextLine(state.line, input) ?? state.line);
            state.slots = placeSlots({slots: state.slots, line: state.line}) ?? state.slots;
            state.slots = (state.slots || []).map((slot) => (slot && slot.items ? normalizeLine(slot) : slot));
        }

        const lineClock = clockLyrics;
        const wordIndex = wordIndexFor(current, lineClock);
        state.word = state.line.items?.[wordIndex] ?? {x: 0, y: 0, w: 0, h: 0};

        const inGap = inGapFor(current, lyricDoc.next, lineClock);
        state.gap = nextInterlude(state.gap, {
            on: inGap,
            now: lineClock,
            start: (current ? current.end : lineClock) + (lyricDoc.next ? 0 : 3),
            left: lyricDoc.next ? lyricDoc.next.start - lineClock : (ctx.getDuration() > 0 ? ctx.getDuration() - lineClock - 12 : 100000),
            title: (ctx.song && ctx.song.title) || '',
        }) ?? state.gap;
        state.stageHidden = state.gap.on === 1 && lineClock - state.gap.t0 > 2 ? 1 : 0;
        state.lyricsDone = current && !lyricDoc.next && lineClock > (current.end ?? 0) ? 1 : 0;

        // 三个 slot 各有一份 let。
        const perfStart = DEBUG.includes('perf') ? performance.now() : 0;
        const slots = state.slots || [];
        const bags = slots.map((slot, index) => makeBag(slot, `slot${index}`));
        // 全局镜头/后处理用当前行（state.line）的 let，不能用某个 slot：slot 可能装着上一句/下一句。
        const globalEntry = makeBag(state.line || {}, 'main');
        const globalBag = globalEntry.bag;
        const camX = globalBag.get('viewX') ?? 0;
        const camY = globalBag.get('viewY') ?? 0;
        const stageFade = globalBag.get('stageFade') ?? 1;

        const perfBags = DEBUG.includes('perf') ? performance.now() - perfStart : 0;
        // 画布
        const dpr = Math.min(2, window.devicePixelRatio || 1);
        textCtx.setTransform(1, 0, 0, 1, 0, 0);
        textCtx.clearRect(0, 0, textCanvas.width, textCanvas.height);
        glowCtx.setTransform(1, 0, 0, 1, 0, 0);
        glowCtx.clearRect(0, 0, glowCanvas.width, glowCanvas.height);

        const hidden = display.showText === false || state.stageHidden === 1;
        root.classList.toggle('zc-hidden', hidden);

        // 电影模式：按 Muci 的步进帧率抽帧（画布保留上一帧，不重画）。
        const cinemaStyle = params.cinema === true ? String(params.cinemaStyle || 'none') : 'none';
        const stepFps = cinemaStyle === 'detached' ? 6 : (cinemaStyle === 'linger' ? 15 : (cinemaStyle === 'classic' ? 24 : 0));
        if (stepFps > 0 && now < nextPaintAt) {
            applyBars();
            return;
        }
        if (stepFps > 0) nextPaintAt = now + 1000 / stepFps;

        const drawn = {glowRadii: []};
        if (!hidden) {
            textCtx.setTransform(dpr, 0, 0, dpr, 0, 0);
            applyCameraTransform(textCtx, globalBag);
            const onlyLyrics = DEBUG.includes('onlyLyrics');
            const onlyDecor = DEBUG.includes('onlyDecor');
            if (!onlyLyrics && !DEBUG.includes('noDecor')) drawDecor(textCtx, {
                runtime, bags, state, clock: lineClock, stageW, stageH, stageMin, stageMax, camX, camY,
                theme, settings: params, time: lineClock,
                makeIndexBag: (line, index) => {
                    const entry = makeBag(line, `idx${index}`);
                    entry.scope.index = index;
                    return {get: (key) => entry.bag.get(key)};
                },
            });
            for (let index = 0; index < slots.length && !onlyDecor; index += 1) {
                if (DEBUG.includes('onlySlot0') && index > 0) break;
                const slot = slots[index];
                if (!slot || !(slot.index >= 0)) continue;
                drawBacking({
                    ctx: textCtx,
                    bag: bags[index].bag,
                    line: slot,
                    state,
                    clock: lineClock,
                    theme: bags[index].theme,
                    settings: params,
                    stageW,
                    stageH,
                    camX,
                    camY,
                });
                drawSlot({
                    ctx: textCtx,
                    runtime,
                    bag: bags[index].bag,
                    line: slot,
                    state,
                    clock: lineClock,
                    theme: bags[index].theme,
                    settings: {
                        ...params,
                        __fontWeight: bags[index].theme ? fontPreset().weight : 'heavy',
                        __fontStack: fontPreset().stack
                    },
                    stageW,
                    stageH,
                    camX,
                    camY,
                    glowCtx,
                    glowScale: (textCanvas.width / glowCanvas.width) * dpr / dpr,
                    wordIndex,
                });
            }
            if (!onlyLyrics && !DEBUG.includes('noComets')) drawComets(textCtx, {
                runtime, bags, state, clock: lineClock, stageW, stageH, stageMin, camX, camY, theme, settings: params,
            });
            if (!onlyLyrics && !DEBUG.includes('noAccents')) drawAccents(textCtx, {
                runtime, bags, state, clock: lineClock, stageW, stageH, stageMin, camX, camY, theme, settings: params,
            });
            const primaryBag = globalEntry;
            if (!onlyLyrics && !DEBUG.includes('noCards')) drawTitleCard(textCtx, {
                bag: primaryBag.bag, theme, settings: params, stageW, stageH, stageMin,
                song: ctx.song, time: lineClock, track: primaryBag.scope.track, clock: primaryBag.scope.clock,
            });
            if (!onlyLyrics && !DEBUG.includes('noCards')) drawPause(textCtx, {
                bag: primaryBag.bag, theme, stageW, stageH, stageMin, time: lineClock,
                audio: ctx.audio.getPower(), settings: params,
            });
        }

        const perfDraw = DEBUG.includes('perf') ? performance.now() - perfStart - perfBags : 0;
        if (DEBUG.includes('dumpFrame')) globalThis.__zcFrameDump = textCanvas.toDataURL('image/png');

        // 背景：一律用宿主的（Folia 自己的封面背景），模组只画歌词层。
        bgCanvas.style.display = 'none';
        dustCanvas.style.display = 'none';

        if (DEBUG.includes('perf')) globalThis.__zcBackdropMs = 0;
        // 后处理
        const heat = clamp(globalBag.get('heat') ?? 0, 0, 2);
        const textureK = clamp(Number(params.texture) || 0, 0, 1);
        const lutOn = Boolean(params.lut);
        const lutFile = params.lut ? LUT_FILES[params.lut] : null;
        const lutData = lutOn && lutFile ? getLut(lutFile) : null;
        if (lutData && lastLutKey !== lutFile) {
            post.setLut(lutData);
            lastLutKey = lutFile;
        }
        const glowRadiusMax = drawn.glowRadii.length ? Math.max(...drawn.glowRadii) : 0;
        const uniforms = {
            uTime: lineClock,
            uOpacity: clamp((globalBag.get('stageFade') ?? 1) * (1 - (globalBag.get('queueOut') ?? 0)), 0, 1),
            uLutOn: lutData ? 1 : 0,
            uLutAmount: clamp(Number(params.lutAmount) || 0, 0, 1),
            uHeat: heat > 0 ? 1 : 0,
            uHeatDistortion: clamp(Number(params.heatDistortion) || 0, 0, 40) * (stageMin / 900),
            uHeatSize: Math.max(1, (Number(params.heatSize) || 100) * (stageMin / 900)),
            uHeatRise: (Number(params.heatRise) || 80) * (stageMin / 900),
            uHeatBlur: (Number(params.heatBlur) || 10) * (stageMin / 900),
            uHeatCoverage: clamp(Number(params.heatCoverage) || 0, 0, 1),
            uFovDistortion: (globalBag.get('distortion') ?? 0) * 0.35,
            uFovChromatic: (globalBag.get('aberration') ?? 0) * 0.12,
            uFovBlur: (globalBag.get('edgeBlur') ?? 0) * 0.3,
            uFovStart: globalBag.get('edgeStart') ?? 0.4,
            uGrain: clamp(globalBag.get('grain') ?? 0, 0, 0.2),
            uGrainRate: clamp(Number(params.grainRate) || 6, 1, 24),
            uBokeh: 0,
            uBokehRadius: Number(params.defocusRadius) || 22,
            uBokehProgress: 0,
            uBokehSwirl: Number(params.defocusSwirl) || 1,
            uBokehGlow: Number(params.defocusGlow) || 0.2,
            uBokehThreshold: Number(params.defocusThreshold) || 0.6,
            uGlowStrength: globalBag.get('glowStrength') ?? 4,
            uGlowHaze: globalBag.get('glowHaze') ?? 2.7,
            uGlowSaturation: Number(params.glowSaturation) || 0.2,
            uGlowAt: [0.5, 0.5],
            uGlowRadius: glowRadiusMax * dpr,
            uHasGlow: glowRadiusMax > 1 ? 1 : 0,
            uRaw: params.__raw === true ? 1 : 0,
        };
        lastUniforms = uniforms;
        const perfBeforePost = DEBUG.includes('perf') ? performance.now() : 0;
        if (!DEBUG.includes('noPost')) post.render(textCanvas, glowCanvas, uniforms);
        if (DEBUG.includes('perf')) {
            const now = performance.now();
            globalThis.__zcPerf = {
                bags: perfBags,
                draw: perfDraw,
                post: now - perfBeforePost,
                backdrop: globalThis.__zcPerf ? globalThis.__zcPerf.backdrop : 0,
                total: now - perfStart
            };
        }

        applyBars();
        lastLineIndex = lyricDoc.currentIndex;
    };

    resize();
    root.style.opacity = '1';
    const disposers = [];
    disposers.push(ctx.onResize(() => resize()));
    disposers.push(ctx.onFrame((timestamp) => frame(timestamp)));
    disposers.push(ctx.onChange(() => {
        applyBars();
    }));
    applyBars();

    // 调试口（只读）：看当前行、slot、镜头和画布状态。
    globalThis.__zc = {
        state,
        runtime,
        textCanvas,
        glowCanvas,
        get uniforms() {
            return lastUniforms;
        },
        get lyric() {
            return lyricDoc;
        },
        snapshot() {
            const line = state.line || {};
            return {
                index: lyricDoc.currentIndex,
                clock: lyricDoc.clockLyrics,
                lineIndex: line.index,
                items: (line.items || []).length,
                nm: line.nm,
                slots: (state.slots || []).map((slot) => (slot ? {
                    index: slot.index,
                    items: (slot.items || []).length,
                    t: slot.text
                } : null)),
                cap: line.cap,
                cam: {x: line.cam?.x, y: line.cam?.y, zoom: line.cam?.zoom},
                stage: {width, height, stageW, stageH},
                font: fontPreset().stack,
                glow: glowCanvas.width + 'x' + glowCanvas.height,
                text: textCanvas.width + 'x' + textCanvas.height,
                fontLoaded: true,
            };
        },
        bag(line, key) {
            return makeBag(line, key);
        },
    };

    return () => {
        disposed = true;
        for (const dispose of disposers) {
            try {
                dispose();
            } catch { /* 已结束 */
            }
        }
        root.remove();
    };
};
