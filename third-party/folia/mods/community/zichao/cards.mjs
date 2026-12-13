// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/cards.mjs
// 字潮的开场/收场标题卡与间奏状态（Muci components/titleCard.json、pause.json 的简化版）。

import {cssColor, mixColor, withLightness, saturate} from './expr.mjs';

const clamp = (value, lo, hi) => Math.min(hi, Math.max(lo, value));
const clamp01 = (value) => clamp(value, 0, 1);
const smoothstep = (edge0, edge1, value) => {
    const range = edge1 - edge0;
    if (range === 0) return value < edge0 ? 0 : 1;
    const t = clamp01((value - edge0) / range);
    return t * t * (3 - 2 * t);
};
const easeOut = (t) => 1 - Math.pow(1 - clamp01(t), 3);

const white = {lightness: 1, chroma: 0, hue: null, alpha: 1};

/** 开场/收场标题：歌名、细线、歌手（Muci 的 titleCard 布局）。 */
export const drawTitleCard = (ctx, options) => {
    const {bag, theme, settings, stageW, stageH, stageMin, song, time, track, clock} = options;
    const titleOut = bag.get('titleOut') ?? 0;
    if (titleOut >= 0.98) return;
    const titleGo = bag.get('titleGo') ?? 1;
    if (!titleGo && titleOut <= 0.001) return;
    const title = String(track?.title || song?.title || '');
    globalThis.__zcTitle = {title, titleSize: bag.get('titleSize'), titleY: bag.get('titleY'), titleOut};
    if (!title) return;
    const titleSize = bag.get('titleSize') ?? stageMin * 0.1;
    const titleY = bag.get('titleY') ?? stageH * 0.42;
    const ruleY = bag.get('titleRuleY') ?? titleY + titleSize * 0.6;
    const artistY = bag.get('titleArtistY') ?? ruleY + stageMin * 0.05;
    const position = clock?.position ?? time;
    const camX = Math.sin(position * 0.07) * stageW * 0.012 * (Number(settings.camera) || 1) * smoothstep(1.5, 6, position);
    const camY = Math.sin(position * 0.053) * stageH * 0.012 * (Number(settings.camera) || 1) * smoothstep(1.5, 6, position);
    const opacity = 1 - smoothstep(0.3, 0.85, titleOut);
    if (opacity <= 0.002) return;

    ctx.save();
    ctx.globalAlpha = clamp01(opacity);
    ctx.translate(camX, camY);
    ctx.font = `800 ${Math.max(8, titleSize).toFixed(2)}px ${theme.fontStack}`;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillStyle = cssColor(mixColor(theme.accent, white, 0.94));
    ctx.filter = titleOut > 0.05 ? `blur(${(stageMin * 0.02 * smoothstep(0.1, 0.8, titleOut)).toFixed(2)}px)` : 'none';
    ctx.fillText(title, stageW / 2, titleY - titleOut * stageH * 0.3);
    ctx.filter = 'none';

    // 细线
    const ruleWidth = stageMin * 0.16 * (1 - smoothstep(0.2, 0.7, titleOut));
    ctx.globalAlpha = clamp01(opacity * 0.85);
    ctx.fillStyle = cssColor(withLightness(saturate(theme.accent, 1.5), 0.64));
    ctx.fillRect(stageW / 2 - ruleWidth / 2, ruleY - titleOut * stageH * 0.3, ruleWidth, 1.5);

    // 歌手
    const artist = String(track?.artist || song?.artist || '');
    if (artist) {
        const artistSize = stageMin * 0.026;
        ctx.globalAlpha = clamp01(opacity * 0.72);
        ctx.font = `500 ${artistSize.toFixed(2)}px ${theme.fontStack}`;
        ctx.fillStyle = cssColor({...mixColor(theme.accent, white, 0.8), alpha: 0.72});
        ctx.fillText(artist, stageW / 2, artistY - titleOut * stageH * 0.3);
    }
    ctx.restore();
};

/** 间奏：三颗呼吸的点（Muci 的 gap kind 0）或一段胶囊频谱。 */
export const drawPause = (ctx, options) => {
    const {bag, theme, stageW, stageH, stageMin, time, audio, settings} = options;
    const gap = bag.scope.state?.gap;
    if (!gap || gap.on !== 1) return;
    if (bag.get('endCard')) return;
    const kind = gap.kind ?? 0;
    const accent = cssColor(mixColor(theme.accent, white, 0.85));
    ctx.save();
    ctx.globalCompositeOperation = 'lighter';

    // 光晕
    const halo = ctx.createRadialGradient(stageW / 2, stageH / 2, 0, stageW / 2, stageH / 2, stageMin * 0.31);
    halo.addColorStop(0, cssColor(withLightness(saturate(theme.accent, 1.4), 0.6), 0.3));
    halo.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = halo;
    ctx.fillRect(stageW / 2 - stageMin * 0.31, stageH / 2 - stageMin * 0.31, stageMin * 0.62, stageMin * 0.62);

    if (kind === 0) {
        const dots = Math.max(3, gap.dots ?? 3);
        const spacing = stageMin * 0.05;
        for (let index = 0; index < dots; index += 1) {
            const phase = (index / dots) * Math.PI * 2;
            const pulse = 0.45 + 0.55 * (0.5 + 0.5 * Math.sin(time * 2.6 - phase));
            const x = stageW / 2 + (index - (dots - 1) / 2) * spacing;
            ctx.globalAlpha = clamp01(0.35 + 0.65 * pulse);
            ctx.fillStyle = accent;
            ctx.beginPath();
            ctx.arc(x, stageH / 2, stageMin * 0.011 * (0.55 + 0.45 * pulse), 0, Math.PI * 2);
            ctx.fill();
        }
    } else {
        // 胶囊频谱：用 Folia 的音频能量驱动，形状按 Muci 的胶囊行。
        const bars = Math.max(9, gap.bars ?? 9);
        const scale = Math.min(1.15, stageMin / 500);
        const barWidth = 6 * scale;
        const gapWidth = 4 * scale;
        const rowWidth = (bars * barWidth + (bars - 1) * gapWidth);
        const power = audio ? clamp01(audio) : 0.3;
        const level = 0.25 + 0.75 * power;
        for (let index = 0; index < bars; index += 1) {
            const distance = Math.abs(index - (bars - 1) / 2) / Math.max(1, (bars - 1) / 2);
            const height = stageMin * (0.02 + 0.06 * level * (1 - distance * 0.7) * (0.6 + 0.4 * Math.sin(time * 3 + index)));
            const x = stageW / 2 - rowWidth / 2 + index * (barWidth + gapWidth);
            ctx.globalAlpha = 0.75;
            ctx.fillStyle = accent;
            ctx.beginPath();
            ctx.roundRect(x, stageH / 2 - height / 2, barWidth, height, barWidth / 2);
            ctx.fill();
        }
    }
    ctx.restore();
};
