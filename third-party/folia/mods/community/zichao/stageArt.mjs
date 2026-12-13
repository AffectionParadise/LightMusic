// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/stageArt.mjs
// 字潮画面里的装饰：背景残影、环形/几何线稿、彗星轨迹、重音光环。

import {ORNAMENTS, FLOATER_PATHS} from './decorData.mjs';
import {cssColor, mixColor, withLightness, saturate} from './expr.mjs';

const clamp = (value, lo, hi) => Math.min(hi, Math.max(lo, value));
const clamp01 = (value) => clamp(value, 0, 1);
const smoothstep = (edge0, edge1, value) => {
    const range = edge1 - edge0;
    if (range === 0) return value < edge0 ? 0 : 1;
    const t = clamp01((value - edge0) / range);
    return t * t * (3 - 2 * t);
};
const easeInOut = (t) => {
    const x = clamp01(t);
    return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
};

const evalProp = (runtime, bag, source) => {
    if (typeof source !== 'string') return source;
    if (!source.startsWith('=')) return source;
    return runtime.evalSource(source, bag.scope, bag.scopeKey);
};

const parsePath = (points) => {
    const out = [];
    const tokens = String(points || '').match(/[MLZ]|-?\d*\.?\d+/gi) || [];
    let mode = 'M';
    let cx = 0;
    let cy = 0;
    for (const token of tokens) {
        if (token === 'M' || token === 'L' || token === 'Z' || token === 'm' || token === 'l' || token === 'z') {
            mode = token.toUpperCase();
            continue;
        }
        const value = Number(token);
        if (!Number.isFinite(value)) continue;
        if (mode === 'M' || mode === 'L') {
            if (!out.length || out[out.length - 1].x !== undefined) {
                // 成对读取
            }
            if (out.length && out[out.length - 1].pendingX !== undefined) {
                const x = out[out.length - 1].pendingX;
                out[out.length - 1] = {x, y: value};
            } else {
                out.push({x: value, pendingX: value});
            }
        } else if (mode === 'Z') {
            break;
        }
    }
    return out.map(({x, y}) => ({x, y: y ?? 0}));
};

const drawPathShape = (ctx, points, {x, y, size, rotation, stroke, lineWidth, alpha, trim = 1}) => {
    const all = parsePath(points);
    if (all.length < 2) return;
    const parsed = trim < 0.999 ? all.slice(0, Math.max(2, Math.ceil(all.length * clamp01(trim)))) : all;
    ctx.save();
    ctx.translate(x, y);
    if (rotation) ctx.rotate((rotation * Math.PI) / 180);
    ctx.globalAlpha = clamp01(alpha);
    ctx.strokeStyle = stroke;
    ctx.lineWidth = Math.max(0.5, lineWidth);
    ctx.lineJoin = 'round';
    ctx.lineCap = 'round';
    ctx.beginPath();
    parsed.forEach((point, index) => {
        const px = (point.x - 0.5) * size;
        const py = (point.y - 0.5) * size;
        if (index === 0) ctx.moveTo(px, py);
        else ctx.lineTo(px, py);
    });
    if (trim >= 0.999) ctx.closePath();
    ctx.stroke();
    ctx.restore();
};

/** decor：残影大字 + 几何线稿（Muci components/decor.json）。 */
export const drawDecor = (ctx, options) => {
    const {
        runtime,
        bags,
        state,
        clock,
        stageW,
        stageH,
        stageMin,
        stageMax,
        camX,
        camY,
        theme,
        settings,
        time,
        makeIndexBag
    } = options;
    for (const entry of bags) {
        if (!entry) continue;
        const {bag} = entry;
        if (!bag.get('dLine')) continue;
        const line = bag.scope.props.line;
        if (!line || !(line.index >= 0)) continue;
        const unit = bag.get('slotUnit');
        const slotDX = bag.get('slotDX') ?? 0;
        const slotDY = bag.get('slotDY') ?? 0;
        const dX = (stageW / 2 + unit * (line.cam?.x ?? 0) - camX) + slotDX;
        const dY = (stageH / 2 + unit * (line.cam?.y ?? 0) - camY) + slotDY;
        const baseX = stageW / 2 + unit * (line.cam?.x ?? 0) - camX + slotDX;
        const baseY = stageH / 2 + unit * (line.cam?.y ?? 0) - camY + slotDY;
        const dAge = bag.get('dAge') ?? 0;
        const dFade = bag.get('dFade') ?? 1;
        const dDraw = bag.get('dDraw') ?? 0;

        // 残影：上一句/下一句的超大模糊字。用 text shadow 做柔化，避免 Chromium 的大字号
        // filter blur 在后续绘制里留下条纹。
        const ghost = line.ghost || {};
        if (ghost.scale > 0 && ghost.text && !(typeof location !== 'undefined' && (new URLSearchParams(location.search).get('debug') || '').includes('noGhost'))) {
            const debugList = (globalThis.__zcDecor = globalThis.__zcDecor || []);
            if (debugList.length < 40) debugList.push({
                slot: line.index,
                text: String(ghost.text),
                size: Math.min(stageMin * 0.62, 100 * unit * ghost.scale),
                x: dX + unit * ghost.x,
                y: dY + unit * ghost.y
            });
            const fontSize = Math.min(stageMin * 0.62, 100 * unit * ghost.scale);
            const blurRadius = Math.max(0, stageMin * 0.012 * (1 - smoothstep(0, 0.9, dAge)));
            ctx.save();
            ctx.globalAlpha = clamp01(0.075 * smoothstep(0, 0.9, dAge) * dFade);
            ctx.font = `400 ${fontSize.toFixed(1)}px ${theme.fontStack}`;
            ctx.textAlign = 'center';
            ctx.textBaseline = 'middle';
            // 只留阴影、不画字身：阴影就是那层大残影。
            ctx.fillStyle = 'rgba(0,0,0,0)';
            ctx.shadowColor = cssColor(mixColor(theme.accent, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.7));
            ctx.shadowBlur = blurRadius * 2;
            ctx.fillText(String(ghost.text), dX + unit * ghost.x, dY + unit * ghost.y);
            ctx.restore();
        }

        // 几何线稿：环、花瓣、星形。
        const strokeColor = cssColor(withLightness(saturate(theme.accent, 1.2), 0.62));
        ORNAMENTS.forEach((ornament, index) => {
            const show = ornament.show ? evalProp(runtime, bag, ornament.show) : false;
            if (!show) return;
            const x = (ornament.x ? evalProp(runtime, bag, ornament.x) : baseX);
            const y = (ornament.y ? evalProp(runtime, bag, ornament.y) : baseY);
            const size = ornament.size ? evalProp(runtime, bag, ornament.size) : stageMin * 0.5;
            const turn = ornament.turn ? evalProp(runtime, bag, ornament.turn) : 0;
            const spin = Number(ornament.spin) || 0;
            const drift = Number(ornament.drift) || 0;
            const rotation = (turn ?? 0) + time * spin + Math.sin(time * 0.3 + index) * drift;
            drawPathShape(ctx, ornament.points, {
                x, y, size, rotation,
                stroke: strokeColor,
                lineWidth: Number(ornament.width) || 1,
                alpha: clamp01((bag.get('dFade') ?? 1) * smoothstep(0, 1, dAge) * 0.55),
            });
        });

        // 漂浮的小线稿（Muci decor 的 floaters）：数量、深度、大小、旋转都由 let.f* 决定。
        if (makeIndexBag && line.items?.length) {
            const countExpression = '=count(props.line.items ?? []) > 0 ? range(random(props.line.index * 1.37 + 0.5) < 0.35 ? 0 : (random(props.line.index * 1.37 + 0.5) < 0.78 ? 1 : (random(props.line.index * 1.37 + 0.5) < 0.92 ? 2 : (random(props.line.index * 1.37 + 0.5) < 0.98 ? 3 : 4)))) : []';
            const list = runtime.evalSource(countExpression, bag.scope, bag.scopeKey);
            const count = Math.min(4, Array.isArray(list) ? list.length : 0);
            for (let index = 0; index < count; index += 1) {
                const itemBag = makeIndexBag(line, index);
                const fX = itemBag.get('fX');
                const fY = itemBag.get('fY');
                const fSide = itemBag.get('fSide');
                if (!Number.isFinite(fX) || !Number.isFinite(fY) || !(fSide > 4)) continue;
                const fWidth = itemBag.get('fWidth') ?? 1;
                const fSize = itemBag.get('fSize') ?? 0;
                const trim = clamp(Math.min(itemBag.get('fGrow') ?? 0, 1 - (itemBag.get('fGone') ?? 0)), 0, 1);
                if (trim <= 0.01) continue;
                const tone = clamp(itemBag.get('fTone') ?? 0.5, 0, 1);
                const chroma = clamp(itemBag.get('fChroma') ?? 1, 0, 3);
                const kind = itemBag.get('fKind') ?? 0;
                const path = FLOATER_PATHS[kind < 0.24 ? 0 : (kind < 0.42 ? 1 : (kind < 0.6 ? 2 : (kind < 0.8 ? 3 : 4)))];
                if (!path) continue;
                const lead = itemBag.get('fLead') ?? 0;
                const rotation = hash01((line.index ?? 0) * 2.3 + index * 5.3) * 360
                    + time * (hash01((line.index ?? 0) * 4.7 + index * 1.9) - 0.5) * 12 / (1 + 4 * fSize);
                const opacity = smoothstep(0, 0.4, dAge + lead - 0.12 * index) * (itemBag.get('fShow') ?? 0);
                drawPathShape(ctx, path, {
                    x: fX, y: fY, size: fSide, rotation, trim,
                    stroke: cssColor(withLightness(saturate(theme.accent, chroma), tone)),
                    lineWidth: fWidth,
                    alpha: clamp01(opacity),
                });
            }
        }

        // 单个巨大线稿（偶尔出现），带笔画生长。
        if (bag.get('fGiantOn') && line.items?.length) {
            const giantX = bag.get('fGiantX');
            const giantY = bag.get('fGiantY');
            const giantSize = bag.get('fGiantSide');
            const grow = bag.get('fGiantGrow') ?? 0;
            const shapePoints = ORNAMENTS[indexOrFlower]?.points;
            if (shapePoints && Number.isFinite(giantX)) {
                ctx.save();
                ctx.globalAlpha = clamp01(smoothstep(0, 0.5, dAge + 0.4) * (bag.get('fShow') ?? 0) * 0.5);
                drawPathShape(ctx, shapePoints, {
                    x: giantX, y: giantY, size: giantSize * grow,
                    rotation: (bag.get('fGiantAngle') ?? 0) * 180 / Math.PI + time * 1.2,
                    stroke: cssColor(withLightness(saturate(theme.accent, 1.2), 0.42)),
                    lineWidth: stageMin * (0.012 + 0.01 * hash01((line.index ?? 0) * 8.1 + 0.4)),
                    alpha: 1,
                });
                ctx.restore();
            }
        }
    }
};

const indexOrFlower = 1;
const hash01 = (value) => {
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

const cometArc = (ctx, {centerX, centerY, rx, ry, progress, angle, sweep, trail, width, color, alpha}) => {
    if (!(progress > 0) || rx < 1 || ry < 1) return;
    const start = (angle * Math.PI) / 180;
    const total = (sweep * Math.PI) / 180;
    const steps = 28;
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';
    ctx.lineCap = 'round';
    for (let i = 0; i < steps; i += 1) {
        const t0 = (i / steps) * progress;
        const t1 = ((i + 1) / steps) * progress;
        if (t1 <= 0) continue;
        const a0 = start + total * t0;
        const a1 = start + total * t1;
        const fade = Math.pow(clamp01(t1), 1.6);
        ctx.globalAlpha = clamp01(alpha * fade);
        ctx.strokeStyle = color;
        ctx.lineWidth = width * (0.35 + 0.65 * fade);
        ctx.beginPath();
        ctx.ellipse(centerX, centerY, rx, ry, 0, 0, 0);
        // 手动画两个点，避免整圆弧
        ctx.moveTo(centerX + Math.cos(a0) * rx, centerY + Math.sin(a0) * ry);
        ctx.lineTo(centerX + Math.cos(a1) * rx, centerY + Math.sin(a1) * ry);
        ctx.stroke();
    }
    // 彗核
    const head = start + total * progress;
    const hx = centerX + Math.cos(head) * rx;
    const hy = centerY + Math.sin(head) * ry;
    const glow = ctx.createRadialGradient(hx, hy, 0, hx, hy, Math.max(2, width * 6));
    glow.addColorStop(0, color);
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.globalAlpha = clamp01(alpha * 0.9);
    ctx.fillStyle = glow;
    ctx.beginPath();
    ctx.arc(hx, hy, Math.max(2, width * 6), 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();
};

/** comet：hero / 整句 / 某个词周围的弧线（Muci components/comet.json）。 */
export const drawComets = (ctx, options) => {
    const {runtime, bags, state, clock, stageW, stageH, stageMin, camX, camY, theme, settings} = options;
    if (settings.comets === false) return;
    for (const entry of bags) {
        if (!entry) continue;
        const {bag} = entry;
        const line = bag.scope.props.line;
        if (!line || !(line.index >= 0)) continue;
        if (!bag.get('slotShown')) continue;
        const unit = bag.get('slotUnit');
        const slotDX = bag.get('slotDX') ?? 0;
        const slotDY = bag.get('slotDY') ?? 0;
        const x0 = stageW / 2 + unit * (line.cam?.x ?? 0) - camX + slotDX;
        const y0 = stageH / 2 + unit * (line.cam?.y ?? 0) - camY + slotDY;
        const comet = line.comet || {count: 0};
        const sizeK = Number(settings.cometSize) || 1;
        const color = cssColor(withLightness(saturate(theme.accent, 1.5), 0.8));
        const blend = clamp01(bag.get('dFade') ?? 1);

        if ((comet.count ?? 0) >= 1 && line.hero >= 0 && line.heroItem) {
            const hero = line.heroItem;
            const rx = unit * ((hero.w ?? 100) / 2 + 36);
            const ry = unit * ((hero.h ?? 100) / 2 + 28);
            const progress = clamp01((clock - (hero.start ?? 0) + 0.36) / clamp(1.2 + 0.4 * ((hero.end ?? 0) - (hero.start ?? 0)), 1.2, 2.8));
            cometArc(ctx, {
                centerX: x0 + unit * (hero.x ?? 0), centerY: y0 + unit * (hero.y ?? 0),
                rx, ry, progress,
                angle: comet.angle ?? 90,
                sweep: (comet.sweep ?? 1) * (210 + 110 * hash01((line.index ?? 0) * 1.3 + 0.2)),
                trail: 0.16,
                width: Math.max(1.6, stageMin * 0.0013 * sizeK),
                color,
                alpha: blend,
            });
        }
        if ((comet.count ?? 0) >= 2) {
            const rx = unit * ((line.size?.[0] ?? 100) / 2 + 60);
            const ry = unit * ((line.size?.[1] ?? 100) / 2 + 50);
            const progress = clamp01((clock - (line.t0 ?? 0) + 0.1) / clamp((line.dur ?? 4) * 0.6, 1.5, 3.2));
            cometArc(ctx, {
                centerX: x0, centerY: y0, rx, ry, progress,
                angle: (comet.angle ?? 90) + 150,
                sweep: -(comet.sweep ?? 1) * (150 + 90 * hash01((line.index ?? 0) * 2.1 + 0.6)),
                trail: 0.12,
                width: Math.max(1.3, stageMin * 0.001 * sizeK),
                color: cssColor(mixColor(theme.accent, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.85)),
                alpha: blend * 0.9,
            });
        }
        const wordIndex = comet.word ?? -1;
        if ((comet.count ?? 0) >= 3 && wordIndex >= 0 && line.items?.[wordIndex]) {
            const word = line.items[wordIndex];
            const rx = unit * ((word.w ?? 100) / 2 + 24);
            const ry = unit * ((word.h ?? 100) / 2 + 20);
            const progress = clamp01((clock - (word.start ?? 0) + 0.3) / 1.3);
            cometArc(ctx, {
                centerX: x0 + unit * (word.x ?? 0), centerY: y0 + unit * (word.y ?? 0),
                rx, ry, progress,
                angle: (comet.angle ?? 90) - 120,
                sweep: (comet.sweep ?? 1) * 260,
                trail: 0.14,
                width: Math.max(1.2, stageMin * 0.0009 * sizeK),
                color: cssColor(withLightness(saturate(theme.accent, 1.4), 0.86)),
                alpha: blend,
            });
        }
        // handoff：换人时从上一个词划到新词的彗星。
        const handoff = line.handoff;
        if (handoff && handoff.r > 0) {
            const progress = (clock - (handoff.at ?? -100)) / ((handoff.span ?? 1) / 0.36) + 0.7;
            if (progress > 0 && progress < 1) {
                cometArc(ctx, {
                    centerX: x0 + unit * handoff.x, centerY: y0 + unit * handoff.y,
                    rx: unit * handoff.r, ry: unit * handoff.r * 0.42,
                    progress,
                    angle: Math.abs(handoff.angle) > 90 ? 350 : 10,
                    sweep: Math.abs(handoff.angle) > 90 ? -500 : 500,
                    trail: 0.1,
                    width: Math.max(1.6, stageMin * 0.0013 * sizeK),
                    color: cssColor(withLightness(saturate(mixColor(theme.accent, theme.lyricHarmony, handoff.c ?? 0), 1.5), 0.8)),
                    alpha: blend,
                });
            }
        }
    }
};

/** accents：重音时的冲击波/光盘（Muci components/burst.json + accents.json）。 */
export const drawAccents = (ctx, options) => {
    const {runtime, bags, state, clock, stageW, stageH, stageMin, camX, camY, theme, settings} = options;
    for (const entry of bags) {
        if (!entry) continue;
        const {bag} = entry;
        const line = bag.scope.props.line;
        if (!line || !(line.index >= 0)) continue;
        const accent = line.accent || {};
        if (accent.kind !== 2 && accent.kind !== 4) continue;
        if (!bag.get('dLine') || bag.get('slotNext')) continue;
        const unit = bag.get('slotUnit');
        const slotDX = bag.get('slotDX') ?? 0;
        const slotDY = bag.get('slotDY') ?? 0;
        const heroX = stageW / 2 + unit * ((line.cam?.x ?? 0) + (line.heroBox?.x ?? 0)) - camX + slotDX;
        const heroY = stageH / 2 + unit * ((line.cam?.y ?? 0) + (line.heroBox?.y ?? 0)) - camY + slotDY;
        const age = clock - (accent.start ?? -1000);
        const span = Math.max(0.6, 1.1);
        const t = clamp01(age / span);
        const show = clamp01(bag.get('dShow') ?? 1);
        const accentColor = cssColor(withLightness(saturate(theme.accent, 1.5), 0.64));
        const whiteish = cssColor(mixColor(theme.accent, {lightness: 1, chroma: 0, hue: null, alpha: 1}, 0.9));
        ctx.save();
        ctx.globalCompositeOperation = 'lighter';
        if (accent.kind === 4) {
            const grow = unit * ((line.heroBox?.w ?? 100) / 2 + 20) * 3.6 * (0.55 * t + 0.45 * (1 - Math.pow(1 - t, 3)));
            ctx.globalAlpha = clamp01(age > 0 && age < span ? 0.8 * show : 0);
            ctx.strokeStyle = accentColor;
            ctx.lineWidth = Math.max(0.5, grow * (1 - Math.pow(t, 1.8)) * 0.08);
            ctx.beginPath();
            ctx.arc(heroX, heroY, Math.max(1, grow * (1 + Math.pow(t, 1.8)) * 0.5), 0, Math.PI * 2);
            ctx.stroke();
        } else {
            const k = clamp01(age / 1.7);
            const alpha = age > 0 && age < 1.7 ? 0.85 * Math.pow(1 - k, 1.4) * show : 0;
            const size = unit * ((line.heroBox?.w ?? 100) + 40) * (1 + 4.6 * (1 - Math.pow(1 - k, 4)));
            ctx.globalAlpha = clamp01(alpha);
            ctx.strokeStyle = whiteish;
            ctx.lineWidth = Math.max(0.6, stageMin * 0.016 * Math.pow(1 - k, 1.5));
            ctx.beginPath();
            ctx.arc(heroX, heroY, Math.max(1, size / 2), 0, Math.PI * 2);
            ctx.stroke();
        }
        ctx.restore();
    }
};
