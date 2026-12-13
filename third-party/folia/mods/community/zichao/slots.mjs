// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/slots.mjs
// 字潮的歌词层：按 Muci `components/slot.json` + `manifest.json` 的 `let` 公式，
// 把 director 排好的每个词逐字画到 canvas 上（入场弹簧、位移、旋转、模糊、辉光）。

import {springValue, cssColor, mixColor, withLightness, saturate} from './expr.mjs';

const clamp = (value, lo, hi) => Math.min(hi, Math.max(lo, value));

export const slotDebug = {calls: 0, items: 0, glyphs: 0, painted: 0, lastError: null};
const clamp01 = (value) => clamp(value, 0, 1);
const smoothstep = (edge0, edge1, value) => {
    const range = edge1 - edge0;
    if (range === 0) return value < edge0 ? 0 : 1;
    const t = clamp01((value - edge0) / range);
    return t * t * (3 - 2 * t);
};
const easeIn = (t) => Math.pow(clamp01(t), 3);
const easeInOut = (t) => {
    const x = clamp01(t);
    return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
};
const easeOut = (t) => 1 - Math.pow(1 - clamp01(t), 3);

/** 一个 slot 的 `let` 计算上下文（每帧每 slot 一份）。 */
export const slotMetrics = (runtime, bag, line, state, settings, clock) => {
    const runtimeValues = {
        slotUnit: bag.get('slotUnit'),
        slotLive: bag.get('slotLive'),
        slotNext: bag.get('slotNext'),
        slotHere: bag.get('slotHere'),
        slotFade: bag.get('slotFade'),
        slotShown: bag.get('slotShown'),
        slotResting: bag.get('slotResting'),
        slotDX: bag.get('slotDX'),
        slotDY: bag.get('slotDY'),
        dShow: bag.get('dShow'),
        dFade: bag.get('dFade'),
        dAge: bag.get('dAge'),
    };
    return runtimeValues;
};

/** 词的颜色：Muci `let.gColor`。 */
const wordColor = (item, theme, runtime) => {
    const accent = theme.accent;
    const harmony = theme.lyricHarmony;
    const role = item.role ?? 0;
    const tintA = role === 2 ? withLightness(saturate(accent, 1.25), 0.88) : mixColor(accent, {
        lightness: 1,
        chroma: 0,
        hue: null,
        alpha: 1
    }, role === 1 ? 0.76 : 0.93);
    const tintH = role === 2 ? withLightness(saturate(harmony, 1.25), 0.86) : mixColor(harmony, {
        lightness: 1,
        chroma: 0,
        hue: null,
        alpha: 1
    }, role === 1 ? 0.62 : 0.8);
    const back = mixColor(mixColor(accent, {
        lightness: 1,
        chroma: 0,
        hue: null,
        alpha: 1
    }, 0.62), mixColor(harmony, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.62), item.c ?? 0);
    if ((item.b ?? 0) === 1) return withLightness(back, back.lightness * 0.72);
    if ((item.c ?? 0) <= 0) return tintA;
    if ((item.c ?? 0) >= 1) return tintH;
    return mixColor(tintA, tintH, item.c);
};

/** 一个词的逐字时间/弹簧；Muci `let.gSince` / `let.gIn` 与 slot.json 的 glyphMotion。 */
const glyphState = (item, glyphIndex, glyphCount, line, clock, settings, slot) => {
    const entryMin = line.entry?.min ?? 0.45;
    const entryTime = line.entry?.time ?? 0.9;
    const glyphSpan = (item.end - item.start) / Math.max(1, glyphCount);
    const stagger = item.k === 1 ? glyphSpan : Math.min(0.035, glyphSpan);
    const since = clock - item.start - glyphIndex * stagger;
    const entryDuration = clamp((item.k === 1 ? glyphSpan : item.end - item.start) * 1.2, entryMin, Math.max(entryMin, entryTime));
    const bounce = (item.eb ?? line.entry?.bounce ?? 0.2) * (item.k === 1 ? 0.35 : 1);
    const gin = springValue(since + 0.25, entryDuration, bounce);
    return {since, entry: entryDuration, gin, stagger};
};

/**
 * 画一个 slot 的歌词与翻译。
 * options: { ctx, runtime, bag, line, state, clock, theme, settings, stageW, stageH, camX, camY,
 *            glowCtx, glowScale, fontSizeBoost }
 */
export const drawSlot = (options) => {
    const {
        ctx, runtime, bag, line, state, clock, theme, settings, stageW, stageH, camX, camY,
        glowCtx, glowScale, wordIndex,
    } = options;
    if (!line || !(line.index >= 0)) return;
    slotDebug.calls += 1;
    const callCount = {};
    const unit = bag.get('slotUnit');
    const slotShown = bag.get('slotShown');
    if (!slotShown) return;
    const slotFade = bag.get('slotFade');
    const slotResting = bag.get('slotResting');
    const slotHere = bag.get('slotHere');
    const slotNext = bag.get('slotNext');
    const slotDX = bag.get('slotDX');
    const slotDY = bag.get('slotDY');
    const gapT0 = state.gap?.t0 ?? -100000;
    const restTime = clock - gapT0;
    const entryMin = line.entry?.min ?? 0.45;
    const entryTime = line.entry?.time ?? 0.9;
    const accent = line.accent || {};
    const accentKind = accent.kind ?? -1;
    const glitchOn = accentKind === 3;
    const items = line.items || [];
    const nm = line.nm ?? items.length;
    const nb = line.nb ?? 0;

    for (let index = 0; index < items.length; index += 1) {
        const item = items[index];
        if (!item || !item.t) continue;
        const isBack = (item.b ?? 0) === 1;
        // 和声词由 backing 层单独画（带自己的偏移/视差）。
        if (isBack) continue;
        const own = (item.ln ?? line.index) === line.index;
        const shown = own ? (slotHere || line.index !== (state.line.partner ?? -1)) : !slotNext;
        if (!shown) continue;
        if (clock < (item.start ?? 0) - 0.5) continue;

        const role = item.role ?? 0;
        const fontSize = 100 * unit * item.s;
        if (!(fontSize > 1)) continue;
        const color = cssColor(wordColor(item, theme, runtime));
        const vertical = item.v === 1;
        const chars = vertical ? Array.from(String(item.t).replace(/\n/g, '')) : Array.from(String(item.t));
        const count = chars.length;
        if (!count) continue;

        const centerX = stageW / 2 + unit * ((line.cam?.x ?? 0) + item.x) - camX + slotDX;
        const centerY = stageH / 2 + unit * ((line.cam?.y ?? 0) + item.y) - camY + slotDY;

        ctx.save();
        ctx.translate(centerX, centerY);
        ctx.rotate(((item.r ?? 0) * Math.PI) / 180);
        ctx.font = `${weightCss(settings, item.k)} ${fontSize.toFixed(2)}px ${fontFamily(settings, item.k, theme)}`;
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';

        const advances = chars.map((ch) => {
            const measured = ctx.measureText(ch).width;
            return measured > 0 ? measured : fontSize;
        });
        const totalWidth = advances.reduce((sum, value) => sum + value, 0);
        const pitch = fontSize * 1.08;
        const totalHeight = pitch * count;

        let cursor = vertical ? -totalHeight / 2 : -totalWidth / 2;
        for (let gi = 0; gi < count; gi += 1) {
            const glyph = glyphState(item, gi, count, line, clock, settings, null);
            const glyphIndex = gi;
            const rest = slotResting ? smoothstep(0, line.fade ?? 0.4, restTime - glyphIndex * 0.03 * (line.fade ?? 0.4)) : 0;
            const travel = (item.k === 1 ? 0.16 : 0.28)
                * (item.m === 4 ? 1.8 : (item.m === 1 ? 0.25 : (item.m === 3 ? 1.1 : 1)))
                * fontSize;
            const sharp = role > 0 && hashRandom((item.ln ?? line.index) * 3.71 + (item.q ?? index) * 0.53 + 0.17) < (role === 2 ? 0.4 : 0.2);
            const ownLine = (item.ln ?? line.index) === line.index;
            const accentValue = item.ak ?? (ownLine ? accentKind : -1);
            const accentAge = clock - (item.as ?? accent.start ?? -100000);
            const accentDuration = item.ad ?? accent.dur ?? 1;
            const glitch = accentValue === 3 && role === 2 && clock >= item.start && clock < item.end + 0.25;
            const glitchBurst = hashRandom(Math.floor(clock * 12) * 1.37 + (line.index ?? 0) * 0.53) < 0.3;
            const flash = accent.flash === 1 && role === 2 && ownLine
                && ((index === line.hero && gi === 0) || hashRandom(index * 1.9 + gi * 3.1 + (line.index ?? 0) * 0.7) < 0.25)
                && Math.abs(clock - item.start - gi * 0.06 - 0.12) < 0.28
                && hashRandom(Math.floor(clock * 14) * 1.7 + gi * 2.3 + index * 0.9 + (line.index ?? 0) * 0.31) < 0.3;
            const glitchFlicker = glitch && glitchBurst && hashRandom(Math.floor(clock * 15) + gi * 0.7 + index * 1.3) < 0.12;

            const opacity = smoothstep(0, 0.4 * glyph.entry, glyph.since + 0.25)
                * slotFade * (1 - rest)
                * (flash ? 0.22 : 1)
                * (glitchFlicker ? 0.6 : 1);
            if (opacity <= 0.002) {
                cursor += vertical ? pitch : advances[gi];
                continue;
            }
            const scale = 1 + (1 - glyph.gin) * (
                item.m === 1 ? (item.k === 1 ? 0.2 : 0.35)
                    : (item.m === 2 ? -0.15 : (item.k === 1 ? (role === 2 ? 0.04 : 0) : (role === 2 ? 0.08 : -0.1)))
            );
            const rotation = (item.m === 2 || item.m === 4)
                ? (1 - glyph.gin) * ((item.ex ?? 0) >= 0 ? 1 : -1) * (item.m === 2 ? (item.k === 1 ? 14 : 28) : 6)
                : 0;
            const driftX = (1 - glyph.gin) * travel * (item.m === 3
                ? ((item.r ?? 0) > 45 ? (item.ex ?? 0) : -(item.ey ?? 0)) * (gi % 2 === 0 ? 1 : -1)
                : ((item.r ?? 0) > 45 ? (item.ey ?? 0) : (item.ex ?? 0)));
            const driftY = (1 - glyph.gin) * travel * (item.m === 3
                ? ((item.r ?? 0) > 45 ? (item.ey ?? 0) : (item.ex ?? 0)) * (gi % 2 === 0 ? 1 : -1)
                : ((item.r ?? 0) > 45 ? -(item.ex ?? 0) : (item.ey ?? 0)));
            const glitchX = glitch && glitchBurst && hashRandom(Math.floor(clock * 15) * 0.7 + gi * 2.9 + index * 1.3) < 0.4
                ? (hashRandom(Math.floor(clock * 15) * 2.1 + gi * 1.9) - 0.5) * fontSize * 0.07
                : 0;
            const bobY = Math.sin(clock * 1.1 - gi * 0.5 - (item.q ?? index) * 0.7) * fontSize * 0.01
                - 0.14 * rest * fontSize;
            const blurRaw = Math.min(18,
                (sharp ? 0 : (1 - easeOut((glyph.since + 0.25) / (0.7 * glyph.entry))) * (item.m === 1 ? 0.16 : 0.1) * fontSize)
                + 0.12 * rest * fontSize);
            const split = glitch ? (glitchBurst ? 0.035 : 0.006) * fontSize : 0;
            const smear = glitch && glitchBurst && hashRandom(Math.floor(clock * 12) + gi * 3.3 + index * 1.1) < 0.18
                ? fontSize * 0.12
                : 0;

            const glyphAlpha = clamp01(opacity);
            const centerOffset = vertical ? (cursor + pitch / 2) : (cursor + advances[gi] / 2);
            const px = driftX + glitchX;
            const py = driftY + bobY;
            const x = vertical ? px : centerOffset + px;
            const y = vertical ? centerOffset + py : py;
            if (!slotDebug.lastGlyph) {
                slotDebug.lastGlyph = {
                    fontSize, centerX, centerY, glyphAlpha, opacity, font: ctx.font, color,
                    x, y, scale, rotation, blurPx: blurRaw, unit, itemX: item.x, itemY: item.y,
                    camX, camY, lineCamX: line.cam?.x, lineCamY: line.cam?.y, slotDX, slotDY,
                };
            }

            ctx.save();
            ctx.translate(x, y);
            if (rotation) ctx.rotate((rotation * Math.PI) / 180);
            if (scale !== 1) ctx.scale(scale, scale);
            ctx.globalAlpha = glyphAlpha;
            ctx.fillStyle = color;
            const blurPx = blurRaw;
            if (blurPx > 0.4 && !(typeof location !== 'undefined' && (new URLSearchParams(location.search).get('debug') || '').includes('noBlur'))) ctx.filter = `blur(${blurPx.toFixed(2)}px)`;
            if (split > 0.05) {
                ctx.globalCompositeOperation = 'lighter';
                ctx.globalAlpha = glyphAlpha * 0.55;
                ctx.fillStyle = 'rgba(255, 60, 90, 0.8)';
                ctx.fillText(chars[gi], -split, 0);
                ctx.fillStyle = 'rgba(80, 190, 255, 0.8)';
                ctx.fillText(chars[gi], split, 0);
                ctx.globalCompositeOperation = 'source-over';
                ctx.globalAlpha = glyphAlpha;
                ctx.fillStyle = color;
            }
            ctx.fillText(chars[gi], 0, 0);
            slotDebug.glyphs += 1;
            callCount[`${index}:${gi}`] = (callCount[`${index}:${gi}`] || 0) + 1;

            slotDebug.painted += 1;
            if (smear > 0.5) {
                ctx.globalAlpha = glyphAlpha * 0.25;
                for (let s = 1; s <= 4; s += 1) ctx.fillText(chars[gi], -smear * (s / 4), 0);
                ctx.globalAlpha = glyphAlpha;
            }
            ctx.restore();

            // 辉光：Muci 的 text glow 只给 hero（accent 0/1/5 时），在 post 里做 bloom。
            if (glowCtx && role === 2 && (accentValue === 0 || accentValue === 1 || accentValue === 5)
                && !(typeof location !== 'undefined' && (new URLSearchParams(location.search).get('debug') || '').includes('noGlowSrc'))) {
                const glowRadius = 300 * unit * item.s;
                const accentTime = accentValue === 0
                    ? 0.9 * Math.sin(Math.PI * clamp01(accentAge / accentDuration))
                    : (accentValue === 1 || accentValue === 5
                        ? (accentValue === 1 ? 0.75 : 1) * smoothstep(-0.05, 0.18, glyph.since)
                        * (1 + 0.7 * Math.exp(-Math.max(0, glyph.since) * 4))
                        * (1 - smoothstep(0.2, 1.1, clock - Math.max(item.end, item.start + 0.6)))
                        : 0);
                const glowAmount = clamp01(accentTime) * glyphAlpha;
                if (glowAmount > 0.01) {
                    glowCtx.save();
                    glowCtx.setTransform(glowScale, 0, 0, glowScale, 0, 0);
                    glowCtx.translate(centerX, centerY);
                    glowCtx.rotate(((item.r ?? 0) * Math.PI) / 180);
                    glowCtx.globalAlpha = glowAmount;
                    glowCtx.font = ctx.font;
                    glowCtx.textAlign = 'center';
                    glowCtx.textBaseline = 'middle';
                    glowCtx.fillStyle = '#fff';
                    if (blurPx > 0.4) glowCtx.filter = `blur(${blurPx.toFixed(2)}px)`;
                    glowCtx.fillText(chars[gi], x, y);
                    glowCtx.restore();
                    glowCtx.filter = 'none';
                }
                // 供 shader 的半径（按屏幕像素）
                options.glowRadii = options.glowRadii || [];
                options.glowRadii.push(glowRadius);
            }
            cursor += vertical ? pitch : advances[gi];
        }
        ctx.restore();
    }

    slotDebug.lastCall = callCount;
    // 翻译行：挂在整块歌词下面（Muci 的 caption 是 slot 的第二个 child，不是逐词画）。
    if (line.cap && line.cap.text) {
        drawCaption(ctx, {
            line,
            unit,
            stageW,
            stageH,
            camX,
            camY,
            slotDX,
            slotDY,
            clock,
            theme,
            slotFade,
            slotResting,
            gapT0,
            settings
        });
    }
};

/**
 * 和声（Muci `components/backing.json`）：贴着自己那句字的背面，带滑动与视差。
 * 画在正文之前，位置由 `let.bkSlideX/Y`、`let.bkParX/Y` 决定，逐字动画同样是弹簧入场。
 */
export const drawBacking = (options) => {
    const {
        ctx, bag, line, state, clock, theme, settings, stageW, stageH, camX, camY,
    } = options;
    if (!line || !(line.index >= 0)) return;
    const nb = line.nb ?? 0;
    const nm = line.nm ?? 0;
    if (!nb) return;
    const items = (line.items || []).slice(nm, nm + nb);
    if (!items.length) return;
    const unit = bag.get('slotUnit');
    if (!(unit > 0)) return;
    const slotShown = bag.get('slotShown');
    if (!slotShown) return;
    const slotFade = bag.get('slotFade');
    const offsetX = (bag.get('bkSlideX') ?? 0) * unit + (bag.get('bkParX') ?? 0);
    const offsetY = (bag.get('bkSlideY') ?? 0) * unit + (bag.get('bkParY') ?? 0);
    const bkOut = bag.get('bkOut') ?? 0;
    const slotDX = bag.get('slotDX') ?? 0;
    const slotDY = bag.get('slotDY') ?? 0;
    const gapT0 = state.gap?.t0 ?? -100000;
    const restTime = clock - gapT0;
    const entryMin = line.entry?.min ?? 0.45;
    const entryTime = line.entry?.time ?? 0.9;
    const backBlur = Number(settings.backBlur) || 0.05;

    for (let index = 0; index < items.length; index += 1) {
        const item = items[index];
        if (!item || !item.t) continue;
        if (clock < (item.start ?? 0) - 0.5) continue;
        const fontSize = 100 * unit * item.s;
        if (!(fontSize > 1)) continue;
        const color = cssColor(wordColor(item, theme));
        const chars = Array.from(String(item.t));
        const count = chars.length;
        if (!count) continue;
        const centerX = stageW / 2 + unit * ((line.cam?.x ?? 0) + item.x) - camX + slotDX + offsetX;
        const centerY = stageH / 2 + unit * ((line.cam?.y ?? 0) + item.y) - camY + slotDY + offsetY;
        ctx.save();
        ctx.translate(centerX, centerY);
        ctx.rotate(((item.r ?? 0) * Math.PI) / 180);
        ctx.font = `${weightCss(settings)} ${fontSize.toFixed(2)}px ${fontFamily(settings, 1, theme)}`;
        ctx.textAlign = 'center';
        ctx.textBaseline = 'middle';
        const advances = chars.map((ch) => {
            const measured = ctx.measureText(ch).width;
            return measured > 0 ? measured : fontSize;
        });
        const totalWidth = advances.reduce((sum, value) => sum + value, 0);
        let cursor = -totalWidth / 2;
        for (let gi = 0; gi < count; gi += 1) {
            const glyph = glyphState(item, gi, count, line, clock, settings);
            const rest = bag.get('slotResting') ? smoothstep(0, line.fade ?? 0.4, restTime - gi * 0.03 * (line.fade ?? 0.4)) : 0;
            const travel = (item.k === 1 ? 0.16 : 0.28) * (item.m === 4 ? 1.8 : (item.m === 1 ? 0.25 : (item.m === 3 ? 1.1 : 1))) * fontSize;
            const opacity = smoothstep(0, 0.4 * glyph.entry, glyph.since + 0.25) * slotFade * (1 - rest) * (1 - bkOut);
            if (opacity <= 0.002) {
                cursor += advances[gi];
                continue;
            }
            const scale = (1 + (1 - glyph.gin) * (item.m === 1 ? (item.k === 1 ? 0.2 : 0.35) : (item.m === 2 ? -0.15 : (item.k === 1 ? 0 : -0.1)))) * (1 - 0.18 * bkOut);
            const rotation = (item.m === 2 || item.m === 4)
                ? (1 - glyph.gin) * ((item.ex ?? 0) >= 0 ? 1 : -1) * (item.m === 2 ? (item.k === 1 ? 14 : 28) : 6)
                : 0;
            const x = (1 - glyph.gin) * travel * (item.m === 3
                ? ((item.r ?? 0) > 45 ? (item.ex ?? 0) : -(item.ey ?? 0)) * (gi % 2 === 0 ? 1 : -1)
                : ((item.r ?? 0) > 45 ? (item.ey ?? 0) : (item.ex ?? 0)));
            const y = (1 - glyph.gin) * travel * (item.m === 3
                    ? ((item.r ?? 0) > 45 ? (item.ey ?? 0) : (item.ex ?? 0)) * (gi % 2 === 0 ? 1 : -1)
                    : ((item.r ?? 0) > 45 ? -(item.ex ?? 0) : (item.ey ?? 0)))
                + Math.sin(clock * 1.1 - gi * 0.5 - (item.q ?? index) * 0.7) * fontSize * 0.01
                - 0.14 * rest * fontSize;
            const blurRaw = Math.min(18,
                (1 - easeOut((glyph.since + 0.25) / (0.7 * glyph.entry))) * (item.m === 1 ? 0.16 : 0.1) * fontSize
                + (0.12 * rest + 0.16 * bkOut + backBlur) * fontSize);
            ctx.save();
            ctx.translate(cursor + advances[gi] / 2 + x, y);
            if (rotation) ctx.rotate((rotation * Math.PI) / 180);
            if (scale !== 1) ctx.scale(scale, scale);
            ctx.globalAlpha = clamp01(opacity);
            ctx.fillStyle = color;
            if (blurRaw > 0.4) ctx.filter = `blur(${blurRaw.toFixed(2)}px)`;
            ctx.fillText(chars[gi], 0, 0);
            ctx.restore();
            cursor += advances[gi];
        }
        ctx.restore();
    }
};

const drawCaption = (ctx, options) => {
    const {
        line,
        unit,
        stageW,
        stageH,
        camX,
        camY,
        slotDX,
        slotDY,
        clock,
        theme,
        slotFade,
        slotResting,
        gapT0,
        settings
    } = options;
    const cap = line.cap;
    const since = clock - (cap.start ?? 0) + 0.1;
    if (!(since > 0)) return;
    const capIn = easeOut(clamp01(since / 0.9));
    const opacity = smoothstep(0, 0.6, since) * slotFade
        * (slotResting ? 1 - smoothstep(0, line.fade ?? 0.4, clock - gapT0) : 1);
    if (opacity <= 0.002) return;
    const fontSize = unit * (cap.size ?? 40);
    const x = stageW / 2 + unit * (line.cam?.x ?? 0) - camX;
    const y = stageH / 2 + unit * ((line.cam?.y ?? 0) + (cap.y ?? 0)) - camY;
    const width = unit * (cap.wrap ?? 600);
    const blur = 6 * (1 - capIn);
    ctx.save();
    ctx.globalAlpha = clamp01(opacity);
    ctx.font = `500 ${fontSize.toFixed(2)}px ${fontFamily(settings, 1, theme)}`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillStyle = cssColor(mixColor(theme.accent, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.82), 0.8);
    if (blur > 0.3) ctx.filter = `blur(${blur.toFixed(2)}px)`;
    const words = String(cap.text).split(/(?=\s)|\s+/).filter(Boolean);
    const lines = [];
    let current = '';
    for (const word of words) {
        const next = current ? `${current}${word}` : word;
        if (ctx.measureText(next).width > width && current) {
            lines.push(current);
            current = word.trim();
        } else {
            current = next;
        }
    }
    if (current) lines.push(current);
    const lineHeight = fontSize * 1.35;
    const startY = y - ((lines.length - 1) * lineHeight) / 2 + (1 - capIn) * fontSize * 0.6;
    lines.slice(0, 2).forEach((text, index) => {
        ctx.fillText(text.trim(), x + slotDX, startY + index * lineHeight);
    });
    ctx.restore();
};

const hashRandom = (value) => {
    const scaled = Math.sign(value) * Math.round(Math.abs(value) * 1000);
    const bits = new Float64Array(1);
    const words = new BigUint64Array(bits.buffer);
    bits[0] = scaled;
    let x = words[0];
    const mask = (1n << 64n) - 1n;
    x = ((x ^ (x >> 30n)) * 0xbf58476d1ce4e5b9n) & mask;
    x = ((x ^ (x >> 27n)) * 0x94d049bb133111ebn) & mask;
    x ^= x >> 31n;
    return Number(x % 1000000n) / 1000000;
};

export const weightCss = (settings, cjk) => {
    const weight = settings?.__fontWeight ?? 700;
    // 宿主给了数字字重就直接用（主题的 resolveFontWeight）；否则按名字映射。
    if (typeof weight === 'number' && Number.isFinite(weight)) return weight;
    const table = {heavy: 800, bold: 700, medium: 500, regular: 400, light: 300};
    return table[weight] ?? 700;
};

export const fontFamily = (settings, cjk, theme) => settings?.__fontStack || theme.fontStack || 'serif';
