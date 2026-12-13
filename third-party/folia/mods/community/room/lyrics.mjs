// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/room/lyrics.mjs
// 把宿主给的歌词行整理成「逐词 token + 时间 + 关键词颜色」，房间场景只读这份模型。
// 不依赖宿主内部对象：token 的时间用 line.words 推出来，没有逐字时间就按行均分。

const CJK = /[\u3400-\u9fff\uf900-\ufaff]/;
const CJK_OR_WORD = /[\u3400-\u9fff\uf900-\ufaff]+|[A-Za-z][A-Za-z'’-]*/g;

const STOP_CHARS = new Set('的了是在有我和你他她它们吗呢吧啊这那都很又还也把被让给对从向于与及就才再没不太过到说看想要会能可个么什怎为以之与而但却还只把被让给'.split(''));
const STOP_WORDS = new Set(['the', 'and', 'you', 'that', 'this', 'with', 'for', 'are', 'was', 'were', 'have', 'has', 'had', 'not', 'but', 'all', 'can', 'will', 'just', 'from', 'they', 'them', 'his', 'her', 'its', 'our', 'your', 'about', 'into', 'over', 'when', 'what', 'who', 'how', 'why', 'where']);

export const clamp = (value, min, max) => (value < min ? min : value > max ? max : value);

export const hashSeed = (text) => {
    let hash = 2166136261;
    const value = String(text ?? '');
    for (let index = 0; index < value.length; index += 1) {
        hash ^= value.charCodeAt(index);
        hash = Math.imul(hash, 16777619);
    }
    return hash >>> 0;
};

export const mulberry32 = (seed) => {
    let state = seed >>> 0;
    return () => {
        state = (state + 0x6d2b79f5) >>> 0;
        let t = Math.imul(state ^ (state >>> 15), 1 | state);
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
};

/** 行内每个 UTF-16 单元的时间；line.words 的文本能对上时用真实逐字时间，否则按行均分。 */
const buildCharTimes = (line) => {
    const text = line.fullText || '';
    const times = new Array(text.length).fill(null);
    const words = Array.isArray(line.words) ? line.words : [];
    const fallbackStart = Number.isFinite(line.startTime) ? line.startTime : 0;
    const fallbackEnd = Number.isFinite(line.endTime) ? line.endTime : fallbackStart + 4;
    let cursor = 0;

    for (const word of words) {
        const wordText = typeof word.text === 'string' ? word.text : '';
        if (!wordText) continue;
        let at = text.indexOf(wordText, cursor);
        if (at < 0) at = text.indexOf(wordText);
        if (at < 0) continue;
        const length = wordText.length;
        const start = Number.isFinite(word.startTime) ? word.startTime : fallbackStart;
        const end = Number.isFinite(word.endTime) ? word.endTime : start + 0.2;
        const duration = Math.max(0.001, end - start);
        for (let index = 0; index < length; index += 1) {
            times[at + index] = {
                start: start + (duration * index) / length,
                end: start + (duration * (index + 1)) / length,
            };
        }
        cursor = at + length;
    }

    // 没有逐字时间的字：按它在整行里的位置线性插值，保证 token 仍有自己的起止。
    const span = Math.max(0.001, fallbackEnd - fallbackStart);
    let knownStart = fallbackStart;
    for (let index = 0; index < times.length; index += 1) {
        if (times[index]) {
            knownStart = times[index].end;
            continue;
        }
        let next = index + 1;
        while (next < times.length && !times[next]) next += 1;
        const nextStart = next < times.length ? times[next].start : fallbackEnd;
        const gap = Math.max(0.001, nextStart - knownStart);
        const remaining = next - index;
        times[index] = {
            start: knownStart + (gap * (index - (next - remaining))) / Math.max(1, remaining),
            end: knownStart + (gap * (index - (next - remaining) + 1)) / Math.max(1, remaining),
        };
    }
    return times;
};

/**
 * 把一行切成展示用的词：优先用户保存的分词，其次 Intl.Segmenter 分出的词，
 * 最后退回单字。切出来的片段拼起来必须正好是 fullText，否则用单字兜底。
 */
const segmentLine = (folium, line) => {
    const text = line.fullText || '';
    if (!text) return [];

    const saved = Array.isArray(line.wordSegments) ? line.wordSegments.filter((part) => typeof part === 'string' && part) : [];
    if (saved.length > 0 && saved.join('') === text) return saved;

    try {
        const segments = folium.lyrics.segmentWords(line)
            .map((item) => (item && typeof item.segment === 'string' ? item.segment : ''))
            .filter(Boolean);
        if (segments.length > 0 && segments.join('') === text) return segments;
    } catch {
        // 宿主没给分词就继续往下走。
    }

    const parts = text.match(/[\u3400-\u9fff\uf900-\ufaff]|[^\s\u3400-\u9fff\uf900-\ufaff]+|\s+/gu) || [];
    if (parts.length > 0 && parts.join('') === text) return parts.filter((part) => part.trim() !== '');
    return Array.from(text);
};

/** 整首歌词里自动挑 2-3 个反复出现的词，作为没有配置关键词时的兜底着色。 */
const extractAutoKeywords = (texts, accentColor) => {
    const counts = new Map();
    const add = (phrase) => {
        if (!phrase) return;
        counts.set(phrase, (counts.get(phrase) || 0) + 1);
    };

    for (const text of texts) {
        const seen = new Set();
        const matches = String(text).match(CJK_OR_WORD) || [];
        for (const match of matches) {
            if (CJK.test(match)) {
                for (let index = 0; index + 2 <= match.length; index += 1) {
                    const gram = match.slice(index, index + 2);
                    if ([...gram].every((char) => STOP_CHARS.has(char))) continue;
                    if (seen.has(gram)) continue;
                    seen.add(gram);
                    add(gram);
                }
            } else {
                const word = match.toLowerCase();
                if (word.length < 4 || STOP_WORDS.has(word)) continue;
                if (seen.has(word)) continue;
                seen.add(word);
                add(word);
            }
        }
    }

    const ranked = [...counts.entries()]
        .filter(([, count]) => count >= 3)
        .sort((a, b) => b[1] - a[1] || b[0].length - a[0].length || a[0].localeCompare(b[0]))
        .slice(0, 3);
    const base = typeof accentColor === 'string' && accentColor.startsWith('#') ? accentColor : '#e6b877';
    const palette = [base, '#e6b877', '#8fd3c0', '#e59a9a'];
    return ranked.map(([word], index) => ({word, color: palette[index % palette.length]}));
};

const tokenHitsPhrase = (tokenText, phrase) => {
    if (!tokenText || !phrase) return false;
    if (CJK.test(phrase)) {
        return tokenText.includes(phrase) || phrase.includes(tokenText);
    }
    return tokenText.toLowerCase().replace(/[^\w]/g, '') === phrase.toLowerCase().replace(/[^\w]/g, '');
};

/**
 * 生成整首歌的歌词模型。
 * @returns {{ lines: Array<{ text: string, start: number, end: number, renderEnd: number, tokens: Array<{ text: string, start: number, end: number, keyword: boolean, color: string }> }>, keywords: Array<{ word: string, color: string }> }}
 */
export const buildLyricModel = ({folium, lines, theme, fallbackKeywords = true}) => {
    const wordColors = Array.isArray(theme?.wordColors) ? theme.wordColors : [];
    const keywords = wordColors.length === 0 && fallbackKeywords
        ? extractAutoKeywords(lines.map((line) => line.fullText || ''), theme?.accentColor)
        : [];

    const model = [];
    lines.forEach((line, lineIndex) => {
        const text = line.fullText || '';
        if (!text.trim()) {
            model.push({
                text,
                start: line.startTime || 0,
                end: line.endTime || 0,
                renderEnd: line.endTime || 0,
                tokens: []
            });
            return;
        }

        const charTimes = buildCharTimes(line);
        const segments = segmentLine(folium, line);
        let ranges = [];
        try {
            ranges = folium.lyrics.buildWordColorRanges(text, wordColors);
        } catch {
            ranges = [];
        }

        const tokens = [];
        let cursor = 0;
        for (const segment of segments) {
            let offset = text.indexOf(segment, cursor);
            if (offset < 0) offset = text.indexOf(segment);
            if (offset < 0) continue;
            cursor = offset + segment.length;

            const first = charTimes[offset];
            const last = charTimes[offset + segment.length - 1];
            const start = first ? first.start : (line.startTime || 0);
            const end = last ? last.end : Math.max(start + 0.05, line.endTime || start + 0.2);

            let color = '';
            const range = ranges.find((item) => item.startOffset < offset + segment.length && offset < item.endOffset);
            if (range) color = range.color;
            let matched = null;
            if (!color) matched = keywords.find((item) => tokenHitsPhrase(segment, item.word));
            if (!color && matched) color = matched.color;

            tokens.push({
                text: segment,
                start,
                end,
                keyword: Boolean(color),
                color: color || '',
            });
        }

        model.push({
            text,
            start: Number.isFinite(line.startTime) ? line.startTime : 0,
            end: Number.isFinite(line.endTime) ? line.endTime : (line.startTime || 0) + 3,
            renderEnd: Number.isFinite(line.renderHints?.renderEndTime) ? line.renderHints.renderEndTime : (line.endTime || 0),
            tokens,
        });
    });

    return {lines: model, keywords};
};
