const clamp = (v, a, b) => Math.max(a, Math.min(b, v));
const lerp = (a, b, t) => a + (b - a) * t;
const RAD = Math.PI / 180;
// DOM 写入的精度没必要比屏幕高：透明度量化到 0.01、位移量化到整数像素，
// 值在阈值内微动就不会触发重绘（冷却尾段大量这种「几乎不变」的帧）。
const q2 = v => (Math.round(v * 100) / 100).toFixed(2);

const FX_GAIN = 5;
const SHOCK_GAIN = 1.8;
const SHOCK_MAX_R = 0.55;
const SPARK_GAIN = 1.35;
const DUST_GAIN = 1.8;
const BLOOM_SCALE = 0.25;
const BLOOM_EVERY = 3;
const MAX_PARTICLES = 3200;
// 片头信息行等短行（< 2s）单独设峰，避免 8 个词同帧齐发在 1.5 秒内堆到全局上限
const SHORT_LINE_PARTICLE_CAP = 1800;
const FRAME_SPARK_BUDGET = 1200;
const STRIKE_PER_FRAME = 3;
const SHAKE_VMAX = 2000;

const G = (zh, en) => ({'zh-CN': zh, en});
const SETTINGS = [
    {
        key: 'glow',
        type: 'number',
        label: G('辉光强度', 'Glow intensity'),
        group: G('热控 / HEAT', 'HEAT'),
        min: 0,
        max: 2,
        step: 0.01,
        defaultValue: 2.0
    },
    {
        key: 'peak',
        type: 'number',
        label: G('白热峰值', 'White-hot peak'),
        group: G('热控 / HEAT', 'HEAT'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 1.0
    },
    {
        key: 'cool',
        type: 'number',
        label: G('冷却速度', 'Cooling rate'),
        group: G('热控 / HEAT', 'HEAT'),
        min: 0.5,
        max: 2,
        step: 0.01,
        defaultValue: 0.70
    },
    {
        key: 'density',
        type: 'number',
        label: G('密度', 'Density'),
        group: G('火花 / SPARK', 'SPARK'),
        min: 0,
        max: 3,
        step: 0.01,
        defaultValue: 2.1
    },
    {
        key: 'gravity',
        type: 'number',
        label: G('重力', 'Gravity (px/s²)'),
        group: G('火花 / SPARK', 'SPARK'),
        min: 200,
        max: 1000,
        step: 10,
        defaultValue: 200
    },
    {
        key: 'speed',
        type: 'number',
        label: G('初速', 'Initial velocity'),
        group: G('火花 / SPARK', 'SPARK'),
        min: 0.5,
        max: 1.8,
        step: 0.01,
        defaultValue: 0.50
    },
    {
        key: 'life',
        type: 'number',
        label: G('余烬寿命', 'Ember lifetime'),
        group: G('火花 / SPARK', 'SPARK'),
        min: 0.5,
        max: 2,
        step: 0.01,
        defaultValue: 2.00
    },
    {
        key: 'shake',
        type: 'number',
        label: G('震动强度', 'Shake intensity'),
        group: G('冲击 / IMPACT', 'IMPACT'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 1.0
    },
    {
        key: 'shock',
        type: 'number',
        label: G('冲击波', 'Shockwave'),
        group: G('冲击 / IMPACT', 'IMPACT'),
        min: 0,
        max: 1.5,
        step: 0.01,
        defaultValue: 1.5
    },
    {
        key: 'rhythm',
        type: 'number',
        label: G('节奏灵敏度', 'Rhythm sensitivity'),
        group: G('冲击 / IMPACT', 'IMPACT'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 1.0
    },
    {
        key: 'asym',
        type: 'number',
        label: G('不对称度', 'Asymmetry'),
        group: G('真实度 / REALISM', 'REALISM'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 1.0
    },
    {
        key: 'vig',
        type: 'number',
        label: G('暗角收缩', 'Vignette'),
        group: G('真实度 / REALISM', 'REALISM'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 0.60
    },
    {
        key: 'bloom',
        type: 'boolean',
        label: G('Bloom 后处理', 'Bloom post'),
        group: G('真实度 / REALISM', 'REALISM'),
        defaultValue: true
    },
    {
        key: 'bloomStrength',
        type: 'number',
        label: G('Bloom 强度', 'Bloom strength'),
        group: G('真实度 / REALISM', 'REALISM'),
        min: 0,
        max: 1.5,
        step: 0.01,
        defaultValue: 0.75
    },
    {
        key: 'ambient',
        type: 'boolean',
        label: G('环境余烬', 'Ambient embers'),
        group: G('真实度 / REALISM', 'REALISM'),
        defaultValue: true
    },
    {
        key: 'firstToss',
        type: 'boolean',
        label: G('句首上抛动画', 'Lead word toss'),
        group: G('真实度 / REALISM', 'REALISM'),
        defaultValue: true
    },
    {
        key: 'vlift',
        type: 'number',
        label: G('整体上移（%屏高）', 'Vertical lift (% height)'),
        group: G('排版 / LAYOUT', 'LAYOUT'),
        min: -10,
        max: 20,
        step: 1,
        defaultValue: 8
    },
    {
        key: 'fscale',
        type: 'number',
        label: G('字号倍率', 'Font scale'),
        group: G('排版 / LAYOUT', 'LAYOUT'),
        min: 0.6,
        max: 1.6,
        step: 0.05,
        defaultValue: 1
    },
    {
        key: 'fjitter',
        type: 'number',
        label: G('字号随机幅度', 'Font size jitter'),
        group: G('排版 / LAYOUT', 'LAYOUT'),
        min: 0,
        max: 0.5,
        step: 0.01,
        defaultValue: 0.22
    },
    {
        key: 'palette',
        type: 'select',
        label: G('配色', 'Thermal profile'),
        group: G('配色 / THERMAL PROFILE', 'THERMAL PROFILE'),
        options: [
            {value: 'standard', label: G('标准锻热', 'Standard forge')},
            {value: 'whitehot', label: G('白热极限', 'White-hot limit')},
            {value: 'quench', label: G('冷淬', 'Quench')},
        ],
        defaultValue: 'standard'
    },
    {
        key: 'reduce',
        type: 'boolean',
        label: G('减少动态', 'Reduce motion'),
        group: G('安全 / SAFETY', 'SAFETY'),
        defaultValue: false
    },
    {
        key: 'flashLimit',
        type: 'boolean',
        label: G('高频闪光限制', 'Flash-rate limit'),
        group: G('安全 / SAFETY', 'SAFETY'),
        defaultValue: false
    },
];
const DEFAULTS = Object.fromEntries(SETTINGS.map(s => [s.key, s.defaultValue]));

const PALETTES = {
    standard: {
        stops: ['#FFF8E7', '#FFE9A8', '#FFC23D', '#F5821F', '#B3240A', '#5C1108', '#23211F'],
        hot: '#E24E14', red: '#B3240A', peak: '#FFF8E7', steel: '#C4C2B8',
    },
    whitehot: {
        stops: ['#FFFFFF', '#FFFDF2', '#FFE9B8', '#FFB459', '#E24E14', '#7A1A08', '#23211F'],
        hot: '#FFD9A0', red: '#E24E14', peak: '#FFFFFF', steel: '#E8E6DE',
    },
    quench: {
        stops: ['#EAF6FF', '#C9ECEC', '#6FB2B8', '#2E6B73', '#12333A', '#1A262B', '#14181B'],
        hot: '#6FB2B8', red: '#2E6B73', peak: '#EAF6FF', steel: '#C9ECEC',
    },
};

function buildLut(stops) {
    const rgb = stops.map(h => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)]);
    const lut = new Array(256);
    for (let i = 0; i < 256; i++) {
        const p = i / 255 * (rgb.length - 1), i0 = Math.floor(p), i1 = Math.min(rgb.length - 1, i0 + 1), f = p - i0;
        lut[i] = `rgb(${Math.round(lerp(rgb[i0][0], rgb[i1][0], f))},${Math.round(lerp(rgb[i0][1], rgb[i1][1], f))},${Math.round(lerp(rgb[i0][2], rgb[i1][2], f))})`;
    }
    return lut;
}

const LUTS = Object.fromEntries(Object.entries(PALETTES).map(([k, v]) => [k, buildLut(v.stops)]));
const LUTS_RGB = Object.fromEntries(
    Object.entries(LUTS).map(([k, lut]) => [k, lut.map(s => {
        const m = s.match(/\d+/g);
        return m ? [+m[0], +m[1], +m[2]] : [255, 200, 120];
    })])
);

// rgba() 字符串缓存：宽高比固定的调色板只有 256 个颜色，alpha 量化到 1/32。
// 火花每帧要写 2~3 次颜色，3200 颗就是近万次模板拼接 + toFixed → 每帧上万个临时
// 字符串，GC 一抖就掉帧。这里改成查表，稳态下不再产生新字符串。
const RGBA_CACHE = new Map();

function rgbaOf(rgb, a) {
    const q = a <= 0 ? 0 : a >= 1 ? 32 : (a * 32) | 0;
    const k = (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
    let slot = RGBA_CACHE.get(k);
    if (!slot) {
        slot = new Array(33);
        RGBA_CACHE.set(k, slot);
    }
    let s = slot[q];
    if (!s) {
        s = `rgba(${rgb[0]},${rgb[1]},${rgb[2]},${(q / 32).toFixed(3)})`;
        slot[q] = s;
    }
    return s;
}

function chooseShape(r) {
    if (r < 0.58) return 'trail';
    if (r < 0.76) return 'cross';
    if (r < 0.94) return 'debris';
    return 'scale';
}

const FORK_MIN = 0.08, FORK_MAX = 0.18, FORK_END = 0.62;
const BRANCH_AT = 0.10;

function forkAtOf(p) {
    return FORK_MIN + fracRand(p.seed || 0, 5.3) * (FORK_MAX - FORK_MIN);
}

function drawSparkShape(c, p, u, colRgb, alpha) {
    const sz = p.size * (1 - u * 0.35);

    const preFork = p.shape === 'cross' && u < (p.variant === 2 ? forkAtOf(p) : BRANCH_AT);
    if (p.shape === 'trail' || preFork || (p.shape !== 'scale' && p.layer === 2 && u < 0.5)) {
        const shrink = u > 0.75 ? 1 - (u - 0.75) * 1.6 : 1;
        const tailLen = (p.layer === 2 ? 0.070 : 0.055) * shrink;
        const tx = p.x - p.vx * tailLen, ty = p.y - p.vy * tailLen;

        c.lineCap = 'round';
        if (sz > 1.5) {
            c.fillStyle = rgbaOf(colRgb, alpha * 0.20);
            c.beginPath();
            c.arc(p.x, p.y, sz * 1.45 * shrink, 0, Math.PI * 2);
            c.fill();
        }
        c.strokeStyle = rgbaOf(colRgb, alpha);
        c.lineWidth = Math.max(0.5, sz * 0.82);
        c.beginPath();
        c.moveTo(p.x, p.y);
        c.lineTo(tx, ty);
        c.stroke();

        if (sz > 0.9) {
            c.fillStyle = rgbaOf(colRgb, alpha * 1.05);
            c.beginPath();
            c.arc(p.x, p.y, Math.max(0.55, sz * 0.82 * shrink), 0, Math.PI * 2);
            c.fill();
        }
        return;
    }
    if (p.shape === 'cross') {
        if (p.variant !== 2) return;
        const sd = p.seed || 0;
        const fa = forkAtOf(p);
        if (u >= fa && u < FORK_END) {
            const lu = (u - fa) / (FORK_END - fa);
            const len = (9 + sz * 5.2) * (1 - lu * 0.55);
            c.strokeStyle = rgbaOf(colRgb, alpha * (1 - lu));
            c.lineWidth = Math.max(0.7, sz * 0.62);
            c.save();
            c.translate(p.x, p.y);
            c.lineCap = 'round';
            c.rotate(Math.atan2(p.vy, p.vx) + Math.PI / 2 + (p.rot || 0) * 0.12);
            const sX = 0.40 + (sd % 7) * 0.055;
            const aS = fracRand(sd, 11.7) < 0.5, aF = fracRand(sd, 13.3) < 0.5;
            const kSL = aS ? 0.35 + fracRand(sd, 23.9) * 0.20 : 0.75 + fracRand(sd, 23.9) * 0.25;
            const kSR = aS ? 0.75 + fracRand(sd, 29.1) * 0.25 : 0.35 + fracRand(sd, 29.1) * 0.20;
            const kFL = aF ? 0.35 + fracRand(sd, 37.1) * 0.20 : 0.75 + fracRand(sd, 37.1) * 0.25;
            const kFR = aF ? 0.75 + fracRand(sd, 41.9) * 0.25 : 0.35 + fracRand(sd, 41.9) * 0.20;
            const mid = -len * 0.1;
            const arm = (sign, kS, kF) => {
                const y = len * 0.95 * kF;
                return [sign * Math.min(len * sX * kS, y * 0.92), -y];
            };
            const aL = arm(-1, kSL, kFL), aR = arm(1, kSR, kFR);
            c.beginPath();
            c.moveTo(0, len * 0.7);
            c.lineTo(0, mid);
            c.moveTo(0, mid);
            c.lineTo(aL[0], aL[1]);
            c.moveTo(0, mid);
            c.lineTo(aR[0], aR[1]);
            c.moveTo(0, mid);
            c.lineTo(((sd | 0) % 3 - 1) * len * 0.12, -len * 0.95 * Math.max(kFL, kFR) * 1.1);
            c.stroke();
            c.restore();
            return;
        }
    }
    c.save();
    c.translate(p.x, p.y);
    c.rotate(p.rot || 0);
    if (p.shape === 'scale') {
        const v = p.variant || 0;
        const sw = 3.4 + sz * 1.6, sh = 1.1 + sz * 0.38;
        c.fillStyle = rgbaOf(colRgb, alpha * 0.56);
        c.scale(1, 1 - u * 0.6);
        if (v === 1) {
            c.beginPath();
            c.moveTo(0, -sh * 1.4);
            c.lineTo(sw, 0);
            c.lineTo(0, sh * 1.4);
            c.lineTo(-sw, 0);
            c.closePath();
            c.fill();
            c.strokeStyle = `rgba(255,226,190,${(alpha * 0.34).toFixed(3)})`;
            c.lineWidth = Math.max(0.45, sz * 0.2);
            c.beginPath();
            c.moveTo(0, -sh * 1.1);
            c.lineTo(0, sh * 1.1);
            c.stroke();
        } else {
            c.beginPath();
            c.moveTo(-sw, -sh);
            c.lineTo(sw * 0.7, -sh * 0.35);
            c.lineTo(sw, sh);
            c.lineTo(-sw * 0.55, sh * 0.6);
            c.closePath();
            c.fill();
        }
    } else {
        c.fillStyle = rgbaOf(colRgb, alpha * 0.82);
        c.beginPath();
        const vs = p.verts || [1, 1, 1];
        for (let k = 0; k < vs.length; k++) {
            const a = k / vs.length * Math.PI * 2, rr = sz * vs[k];
            const x = Math.cos(a) * rr, y = Math.sin(a) * rr * (0.55 + 0.25 * (k % 2));
            if (k === 0) c.moveTo(x, y); else c.lineTo(x, y);
        }
        c.closePath();
        c.fill();
    }
    c.restore();
}

function wScale(level) {
    return level === 3 ? 1.15 : level === 2 ? 0.92 : 0.72;
}

function mulberry32(a) {
    return function () {
        a |= 0;
        a = a + 0x6D2B79F5 | 0;
        let t = Math.imul(a ^ a >>> 15, 1 | a);
        t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t;
        return ((t ^ t >>> 14) >>> 0) / 4294967296;
    };
}

function hashSeed(str) {
    let h = 2166136261;
    for (let i = 0; i < str.length; i++) {
        h ^= str.charCodeAt(i);
        h = Math.imul(h, 16777619);
    }
    return h >>> 0;
}

function fracRand(seed, offset) {
    const x = Math.sin(seed + offset) * 10000;
    return x - Math.floor(x);
}

function makeSpring(k = 200, c = 20) {
    return {x: 0, v: 0, k, c};
}

function stepSpring(s, target, dt) {
    dt = Math.min(dt, 0.05);
    const steps = Math.max(1, Math.ceil(dt / 0.016));
    const h = dt / steps;
    for (let i = 0; i < steps; i++) {
        const a = -s.k * (s.x - target) - s.c * s.v;
        s.v += a * h;
        s.x += s.v * h;
    }
}

const PUNCT = /^[\s,，。.!！?？;；:：、·"'“”‘’()（）\[\]【】—…\-]+$/;

function buildDisplayWords(line, segmentWords, folium) {
    const raw = line.words && line.words.length ? line.words : [
        {text: line.fullText, startTime: line.startTime, endTime: line.endTime},
    ];

    const words = raw.map(w => ({
        ...w,
        startTime: Number.isFinite(w.startTime) ? w.startTime
            : Number.isFinite(w.start) ? w.start
                : (Number.isFinite(line.startTime) ? line.startTime : 0),
        endTime: Number.isFinite(w.endTime) ? w.endTime
            : Number.isFinite(w.end) ? w.end
                : (Number.isFinite(line.endTime) ? line.endTime : 0),
    }));

    const spans = [];
    words.forEach(word => {
        const chars = Array.from(word.text || '');
        const dur = Math.max(0.001, word.endTime - word.startTime);
        chars.forEach((ch, ci) => {
            spans.push({
                start: word.startTime + dur * ci / chars.length,
                end: word.startTime + dur * (ci + 1) / chars.length,
            });
        });
    });

    let segments = null;
    if (segmentWords && folium && folium.lyrics) {
        try {
            segments = folium.lyrics.segmentWords(line);
        } catch (e) {
            segments = null;
        }
    }

    let out = [];
    if (segments && segments.length) {
        segments.forEach(seg => {
            const text = seg.segment;
            const chars = Array.from(text);
            if (!chars.length) return;
            const idx = clamp(seg.index, 0, Math.max(0, spans.length - (seg.isWordLike ? 1 : 0)));
            const take = seg.isWordLike ? Math.max(1, chars.length) : 0;
            let start = spans[idx] ? spans[idx].start : line.startTime;
            let end = spans[Math.min(spans.length - 1, idx + Math.max(0, take - 1))] ? spans[Math.min(spans.length - 1, idx + Math.max(0, take - 1))].end : line.endTime;
            if (PUNCT.test(text) || !seg.isWordLike) {
                if (out.length) {
                    out[out.length - 1].text += text;
                    return;
                }
            }
            out.push({text, start, end, isFirst: out.length === 0, isLast: false});
        });
    } else {
        let pendingPunct = '';
        words.forEach((word, wi) => {
            const chars = Array.from(word.text || '');
            if (!chars.length) return;
            const dur = Math.max(0.001, word.endTime - word.startTime);
            chars.forEach((ch, ci) => {
                const start = word.startTime + dur * ci / chars.length;
                const end = word.startTime + dur * (ci + 1) / chars.length;
                if (PUNCT.test(ch)) {
                    pendingPunct += ch;
                    return;
                }
                out.push({text: ch + pendingPunct, start, end, isFirst: out.length === 0 && wi === 0, isLast: false});
                pendingPunct = '';
            });
            if (pendingPunct && out.length) out[out.length - 1].text += pendingPunct;
        });
    }
    if (out.length) out[out.length - 1].isLast = true;

    const VERB = /[砸裂碎燃烧爆轰斩破铸锻熔烫射破侵犯]/;
    const INTERJ = /[啊呀哦唉嘿哇]/;
    const PUNCT_STRONG = /[！？!?]/;
    out.forEach(w => {
        const ch0 = Array.from(w.text)[0] || '';
        let weight = 0;
        if (VERB.test(ch0)) weight += 40;
        if (INTERJ.test(ch0)) weight += 26;
        if (PUNCT_STRONG.test(ch0)) weight += 30;
        const dur = w.end - w.start;
        if (dur >= 0.6) weight += 24;
        if (w.isFirst) weight += 22;
        if (w.isLast) weight += 10;
        w.weight = weight;
        w.strong = VERB.test(ch0) || PUNCT_STRONG.test(ch0);
    });
    return out;
}

const LAYOUT_CACHE_MAX = 48;

function chunkLine(displayWords, rowCount, seed) {
    const n = displayWords.length;
    const rows = [];
    let idx = 0, remainingRows = rowCount;
    while (idx < n && remainingRows > 0) {
        const remainingUnits = n - idx;
        const avg = remainingUnits / remainingRows;
        let len = remainingRows === 1 ? remainingUnits
            : clamp(Math.round(avg + (fracRand(seed, idx) - 0.5) * avg), 1, Math.ceil(avg * 1.5));
        len = Math.min(len, remainingUnits - (remainingRows - 1));
        rows.push(displayWords.slice(idx, idx + len));
        idx += len;
        remainingRows--;
    }
    return rows;
}

// 行数由「本行字数」决定，不再由容器高度决定：同一个模组在游戏窗口、网页预览、
// 不同分辨率下排出来的形态一致。容器高度只作为安全上限，防止极端长句排到框外。
const CHARS_PER_ROW = 2;
const ROWS_HARD_CAP = 8;

function rowsForLine(totalGraphemes, wordCount, containerH, containerW) {
    const fs = clamp(Math.max(containerW, 1) * 0.055, 40, 72);
    const pitch = fs * 1.12 + 26;
    const capByHeight = Math.max(1, Math.floor((Math.max(containerH, 1) * 0.66) / pitch));
    const byChars = Math.ceil(totalGraphemes / CHARS_PER_ROW);
    return clamp(Math.min(byChars, wordCount || 1, capByHeight), 1, ROWS_HARD_CAP);
}

function buildLayout(line, displayWords, intensity, staggerMin, staggerMax, containerH, seed, containerW) {
    const totalGraphemes = Math.max(
        Array.from((line.fullText || '').replace(/\s+/g, '')).length,
        displayWords.length, 1
    );
    const rowCount = rowsForLine(totalGraphemes, displayWords.length, containerH, containerW);
    const chunks = chunkLine(displayWords, rowCount, seed);
    const calm = intensity === 'calm', chaotic = intensity === 'chaotic';
    const baseSpread = chaotic ? 15 : calm ? 0 : 6;
    const baseRotate = chaotic ? 8 : calm ? 0 : 3;

    const rows = chunks.map((chunk, rowIndex) => {
        const rowBias = rowIndex - (chunks.length - 1) / 2;
        const isLeft = rowIndex % 2 === 0;
        const mag = staggerMin + fracRand(seed, rowIndex + 11) * Math.max(0, staggerMax - staggerMin);
        const rowX = (isLeft ? -1 : 1) * mag;
        const rowY = calm ? 0 : rowBias * 2.5;
        const rowRotate = chaotic ? (isLeft ? -3 : 3) : 0;
        const chunkGraphemes = Array.from(chunk.map(cw => cw.text).join('').replace(/\s+/g, '')).length;
        const staggerScale = calm ? 1 : 0.8 + fracRand(seed, rowIndex + 41) * 0.9;
        const rowScale = staggerScale * (chaotic ? 1 + Math.min(chunkGraphemes * 0.01, 0.05) : 1);
        const wordSeed = chunk[0] ? chunk[0].start * 1000 : seed;
        const words = chunk.map((w, wi) => {
            const s = wordSeed + wi * 7.13;
            return {
                ...w,
                x: isCalmZero(calm, (fracRand(s, 1) - 0.5) * 2 * baseSpread),
                y: isCalmZero(calm, (fracRand(s, 2) - 0.5) * 2 * baseSpread),
                rotate: isCalmZero(calm, (fracRand(s, 3) - 0.5) * 2 * baseRotate),
                passedRotate: isCalmZero(calm, (fracRand(s, 8) - 0.5) * 20),
                scale: rowScale,
            };
        });
        return {
            words, rowX, rowY, rowRotate,
            passedRotate: (isLeft ? 1 : -1) * (chaotic ? 6 : 3),
            isLeft, rowIndex,
            marginBottom: chaotic ? 0.4 : 0.6,
            alignSelf: 'center',
        };
    });
    return {
        rows, totalGraphemes,
        perspective: chaotic ? 720 : 1000,
        densityScale: totalGraphemes > 40 ? 0.8 : 1,
    };
}

function isCalmZero(calm, v) {
    return calm ? 0 : v;
}

function layoutCacheKey(line, intensity, staggerMin, staggerMax, H, W) {
    const seg = (line.wordSegments || []).join('\u0001');
    return [
        line.startTime, line.endTime, line.fullText, seg,
        intensity, Math.round(H / 24), Math.round(W / 32), staggerMin, staggerMax,
    ].join('|');
}

function sungRange(line) {
    const st = Number.isFinite(line.startTime) ? line.startTime : 0;
    let lastEnd = 0;
    if (Array.isArray(line.words)) {
        for (const w of line.words) {
            const e = Number.isFinite(w.endTime) ? w.endTime
                : Number.isFinite(w.end) ? w.end : 0;
            if (e > lastEnd) lastEnd = e;
        }
    }
    if (lastEnd <= st && Number.isFinite(line.endTime)) lastEnd = line.endTime;
    return {start: st, end: lastEnd > st ? lastEnd : st + 0.1};
}

function lineEnergy(line, prevLine) {
    if (!line) return 1;
    const words = Array.isArray(line.words) && line.words.length ? line.words : null;
    const rg = sungRange(line);
    const dur = Math.max(0.1, rg.end - rg.start);
    let charCount = 0;
    if (words) {
        for (const w of words) charCount += Array.from(w.text || '').length;
    } else {
        charCount = Array.from(line.fullText || '').length;
    }
    if (!charCount) return 1;
    const charsPerSec = charCount / dur;
    const gap = prevLine ? Math.max(0, rg.start - sungRange(prevLine).end) : 0;
    const gapFactor = gap > 2 ? 0.75 : gap > 0.5 ? 0.9 : 1.0;
    const density = clamp(charsPerSec / 4, 0.55, 1.5);
    return clamp(density * gapFactor, 0.55, 1.35);
}

const AMBIENT_OVERRIDES = {
    quench: ['#E8F4F8', '#E8F4F8', '#A8DCE0', '#6FB2B8'],
};

const BUILTIN_FONT_STACKS = {
    sans: '"Inter", "Noto Sans CJK SC", "Noto Sans JP", "Source Han Sans SC", "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Helvetica Neue", Arial, sans-serif',
    serif: '"Iowan Old Style", "Noto Serif CJK SC", "Noto Serif JP", "Source Han Serif SC", "Songti SC", "STSong", "Georgia", serif',
    mono: '"IBM Plex Mono", "Sarasa Mono SC", "Noto Sans Mono CJK SC", "Noto Sans Mono", "SFMono-Regular", Consolas, monospace',
};
const GENERIC_FAMILIES = new Set(['serif', 'sans-serif', 'monospace', 'cursive', 'fantasy', 'system-ui', 'ui-serif', 'ui-sans-serif', 'ui-monospace', 'ui-rounded', 'emoji', 'math', 'fangsong']);

function resolveFontStack(theme) {
    const style = (theme && theme.fontStyle) || 'sans';
    const fallback = BUILTIN_FONT_STACKS[style] || BUILTIN_FONT_STACKS.sans;
    const raw = [theme && theme.fontFamily, ...((theme && theme.fontFamilyStack) || [])].filter(Boolean);
    const seen = new Set(), custom = [];
    for (const item of raw) {
        const name = String(item).trim().replace(/^['"]|['"]$/g, '').trim();
        if (!name) continue;
        const key = name.toLowerCase();
        if (seen.has(key)) continue;
        seen.add(key);
        custom.push(GENERIC_FAMILIES.has(key) ? name : '"' + name.replace(/["\\]/g, '\\$&') + '"');
    }
    return custom.length ? custom.join(', ') + ', ' + fallback : fallback;
}

function resolveFontWeight(theme, fallback) {
    const v = theme && theme.fontWeight;
    if (typeof v !== 'number' || !Number.isFinite(v)) return fallback;
    return Math.round(clamp(v, 100, 900) / 10) * 10;
}

const GLOW_LINE_HEIGHT = 1.22;
const ACTIVE_SCALE = 1.4;
const MIN_FIT = 0.5;
const FIT_SLACK = 0.98;
const WORD_GAP = '0.8rem';

function measureOverlapFit(area, line) {
    let padT = 0, padB = 0, padL = 0, padR = 0;
    try {
        const cs = (typeof getComputedStyle !== 'undefined' && getComputedStyle) ? getComputedStyle(area) : null;
        if (cs) {
            padT = parseFloat(cs.paddingTop) || 0;
            padB = parseFloat(cs.paddingBottom) || 0;
            padL = parseFloat(cs.paddingLeft) || 0;
            padR = parseFloat(cs.paddingRight) || 0;
        }
    } catch (e) {
    }
    const areaH = (area.clientHeight || 0) - padT - padB;
    const areaW = (area.clientWidth || 0) - padL - padR;
    const lineH = line.offsetHeight || 0;
    if (!lineH || !areaH) return 1;
    let widest = 0;
    if (line.children) for (const row of line.children) widest = Math.max(widest, row.offsetWidth || 0);
    if (line.querySelectorAll) {
        const rows = line.querySelectorAll('[data-overlap-fit-row]');
        for (const row of rows) widest = Math.max(widest, row.offsetWidth || 0);
    }
    const ratio = Math.min(areaH / lineH, widest > 0 && areaW > 0 ? areaW / widest : Infinity);
    if (!(ratio < 1)) return 1;
    return Math.max(MIN_FIT, ratio * FIT_SLACK);
}

// ---- 字号自适应（全曲统一）----
// 以前是逐行算：设计号按「容器宽 × 5.5%」，再拿本行的行数/最长行去压。但行数上限
// （rowsForLine 用 0.66H 反推）和字号预算（这里用 0.70H）共用同一套高度公式，代数上
// fitH ≈ 0.92×设计号 + 6.6，只要设计号 < 80px 就恒大于设计号——那段「只缩不涨」从
// 来没触发过，实测各种分辨率下字号恒为 70~72px。
// 现在改成先扫一遍全曲，取「最挤的那一句」（行数最多、最长行最宽）来定一个全局倍率，
// 整首歌共用一个字号：短句不会被单独放大，长句也不会显得小，句与句之间不忽大忽小。
// 只缩不涨，下限 42% 设计号；渲染完仍按真实几何复核一次兜底。
const FS_DESIGN_W = 0.055;
const FS_DESIGN_MIN = 40;
const FS_DESIGN_MAX = 72;
const ROW_EXTRA = 18;      // 每行除字高外的固定开销：padding .2rem×2 + marginBottom .6rem
const FS_FLOOR_K = 0.42;   // 最多缩到设计字号的 42%
const FS_FIT_SLACK = 0.94; // 留 6% 给行旋转、上抛越顶与字体重心偏移
// 整块文字的目标高度（× 容器高）。全曲最挤的那句按这个预算定字号，其余句子共用。
const FS_BLOCK_TARGET = 0.55;

let _songKey = '', _songRatio = 1;
// 注意：这是模块级函数，拿不到 mount 里的 ctx。全曲字幕必须由调用方传进来——
// 之前在模块顶层直接读 ctx.lines，游戏里会抛「ctx is not defined」，而探针页因为
// 把 ctx 放在全局词法作用域里，反而替它兜住了这个错误。
function songFontRatio(lines, W, H, fs0) {
    if (!Array.isArray(lines) || !lines.length) return 1;
    // 缓存键：尺寸、倍率、句数、总字数。全曲扫一遍是 O(句数)，但只在换尺寸/换设置时算。
    let sum = 0;
    for (let i = 0; i < lines.length; i++) {
        const ln = lines[i];
        if (!ln) continue;
        const t = ln.fullText || (Array.isArray(ln.words) ? ln.words.map(w => w.text).join('') : '');
        sum += t.length + (Array.isArray(ln.words) ? ln.words.length : 0) * 7;
    }
    const key = W + '|' + H + '|' + fs0 + '|' + lines.length + '|' + sum;
    if (key === _songKey) return _songRatio;

    const design = clamp(W * FS_DESIGN_W, FS_DESIGN_MIN, FS_DESIGN_MAX) * fs0;
    const availH = Math.max(60, H * FS_BLOCK_TARGET - 32) * FS_FIT_SLACK;
    const availW = Math.max(60, Math.min(W - 32, 1024)) * FS_FIT_SLACK;
    let ratio = 1;
    for (let i = 0; i < lines.length; i++) {
        const ln = lines[i];
        if (!ln) continue;
        const words = Array.isArray(ln.words) ? ln.words : null;
        const graphemes = Math.max(
            Array.from(String(ln.fullText || '').replace(/\s+/g, '')).length,
            words ? words.length : 1, 1
        );
        const rows = rowsForLine(graphemes, words ? words.length : graphemes, H, W);
        // chunkLine 把余量随机摊给各行，单行最多约 avg×1.5；按最挤的那行算宽度预算
        const widest = Math.min(graphemes, Math.max(1, Math.ceil(graphemes / rows * 1.5)));
        const fitH = (availH / rows - ROW_EXTRA) / GLOW_LINE_HEIGHT;
        const gaps = Math.max(0, widest - 1) * 12.8;   // WORD_GAP = 0.8rem
        const fitW = Math.max(12, availW - gaps - 16) / (widest * 1.06);
        const r = Math.min(1, fitH / design, fitW / design);
        if (r < ratio) ratio = r;
    }
    _songKey = key;
    _songRatio = Math.max(FS_FLOOR_K, ratio);
    return _songRatio;
}

function fontPlan(layout, W, H, fontScale, lines) {
    // 宿主没给 lyricsFontScale 时按 1 处理：以前直接乘 undefined 会得到 NaN，
    // font-size 写进去是非法值被忽略，字号就退化成继承值了。
    const fs0 = (Number.isFinite(fontScale) && fontScale > 0) ? fontScale : 1;
    const design = clamp(W * FS_DESIGN_W, FS_DESIGN_MIN, FS_DESIGN_MAX) * fs0;
    return Math.max(design * FS_FLOOR_K, design * songFontRatio(lines, W, H, fs0));
}

function computePartitaSpacing(layout) {
    return layout.rows.map(row => ({
        wordMargins: row.words.map(() => WORD_GAP),
        marginBottom: `${row.marginBottom != null ? row.marginBottom : 0.6}rem`,
    }));
}

let _rustTexUrl = '';

function rustTexUrl() {
    if (_rustTexUrl) return _rustTexUrl;
    try {
        const rand = mulberry32(4471), S = 192;
        const cv = document.createElement('canvas');
        cv.width = cv.height = S;
        const cx = cv.getContext('2d');
        const img = cx.createImageData(S, S), d = img.data;
        for (let i = 0; i < d.length; i += 4) {
            const n = rand(), n2 = rand(), v = Math.floor(34 + n * 54 + n2 * 22);
            d[i] = v + 18;
            d[i + 1] = Math.floor(v * .72);
            d[i + 2] = Math.floor(v * .54);
            d[i + 3] = Math.floor(52 + n * 96);
        }
        cx.putImageData(img, 0, 0);
        for (let b = 0; b < 46; b++) {
            const x = rand() * S, y = rand() * S, r = 5 + rand() * 24;
            const g = cx.createRadialGradient(x, y, 0, x, y, r);
            g.addColorStop(0, 'rgba(122,46,23,' + (.18 + rand() * .28).toFixed(3) + ')');
            g.addColorStop(.55, 'rgba(74,31,18,' + (.1 + rand() * .18).toFixed(3) + ')');
            g.addColorStop(1, 'rgba(20,17,14,0)');
            cx.fillStyle = g;
            cx.beginPath();
            cx.ellipse(x, y, r, r * (.35 + rand() * .55), rand() * Math.PI, 0, Math.PI * 2);
            cx.fill();
        }
        cx.globalCompositeOperation = 'screen';
        for (let k = 0; k < 64; k++) {
            const sx = rand() * S, sy = rand() * S, len = 8 + rand() * 58,
                ang = (rand() < .55 ? -8 : 6) * RAD + (rand() - .5) * .24;
            cx.strokeStyle = 'rgba(196,194,184,' + (.035 + rand() * .08).toFixed(3) + ')';
            cx.lineWidth = rand() < .75 ? .5 : 1;
            cx.beginPath();
            cx.moveTo(sx, sy);
            cx.lineTo(sx + Math.cos(ang) * len, sy + Math.sin(ang) * len);
            cx.stroke();
        }
        _rustTexUrl = cv.toDataURL('image/png');
    } catch (e) {
        _rustTexUrl = 'none';
    }
    return _rustTexUrl;
}

const FACE_BG = 'url("' + '__RUST__' + '"),repeating-linear-gradient(0deg,rgba(255,255,255,.09) 0 1px,rgba(0,0,0,.10) 1px 3px),linear-gradient(116deg,transparent 0 8%,rgba(255,255,255,.14) 14%,rgba(244,242,232,.62) 26%,rgba(255,255,255,.20) 34%,transparent 46%,transparent 58%,rgba(255,255,255,.36) 68%,rgba(86,86,82,.30) 80%,transparent 92%),linear-gradient(180deg,#F2F0E8 0%,#D2D0C6 24%,#A6A69C 50%,#5E5E58 74%,#CFCDBF 100%)';
const RUST_BG = 'url("' + '__RUST__' + '"),radial-gradient(ellipse at 38% 30%,rgba(150,60,26,.96),transparent 70%),radial-gradient(ellipse at 72% 74%,rgba(96,40,18,.92),transparent 64%),linear-gradient(165deg,#8A3818 0%,#6B2A10 42%,#7A2E17 68%,#4A1F12 100%)';

function mountForge(folium, container, ctx) {
    let disposed = false;
    let lyricTime = 0;
    const reduceMotion = () => !!S.reduce;
    const S = {...DEFAULTS};
    const readSettings = () => {
        const v = ctx.getSettings ? ctx.getSettings() : {};
        for (const k of Object.keys(DEFAULTS)) if (v[k] !== undefined) S[k] = v[k];
        palette = PALETTES[S.palette] || PALETTES.standard;
        lut = LUTS[S.palette] || LUTS.standard;
        lutRgb = LUTS_RGB[S.palette] || LUTS_RGB.standard;
    };
    let palette = PALETTES.standard, lut = LUTS.standard, lutRgb = LUTS_RGB.standard;
    readSettings();

    container.style.position = 'absolute';
    container.style.inset = '0';
    container.style.overflow = 'hidden';

    const surfaceInfo = () => {
        try {
            return (typeof ctx.getSurface === 'function' ? (ctx.getSurface() || {}) : {});
        } catch (e) {
            return {};
        }
    };

    const fx = document.createElement('canvas');
    fx.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;pointer-events:none;z-index:2';
    const fxctx = fx.getContext('2d');

    if (!fxctx) return () => {
    };
    const stage = document.createElement('div');
    stage.style.cssText = 'position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none;z-index:3;overflow:hidden';
    const vignette = document.createElement('div');
    vignette.style.cssText = 'position:absolute;inset:0;pointer-events:none;z-index:4';
    container.appendChild(fx);
    container.appendChild(stage);
    container.appendChild(vignette);

    let bloomCanvas = null, bloomCtx = null, bloomW = 1, bloomH = 1, bloomTick = 0;
    try {
        bloomCanvas = document.createElement('canvas');
        bloomCtx = bloomCanvas.getContext('2d');
    } catch (e) {
        bloomCanvas = null;
        bloomCtx = null;
    }

    let W = 0, H = 0, DPR = 1;
    // 容器相对视口的位置只在 resize 变化，缓存下来，避免每次击打都强制一次布局
    let containerRect = null;
    const hostOrigin = () => {
        if (!containerRect) {
            const r = container.getBoundingClientRect();
            containerRect = {left: r.left, top: r.top};
        }
        return containerRect;
    };

    let PX = 1;

    function resizeBloom() {
        if (!bloomCanvas) return;

        bloomW = Math.max(1, Math.round(W * DPR * BLOOM_SCALE));
        bloomH = Math.max(1, Math.round(H * DPR * BLOOM_SCALE));
        bloomCanvas.width = bloomW;
        bloomCanvas.height = bloomH;
    }

    function resize(withEntry) {
        clearDecay();

        updateVignette();
        W = Math.max(1, container.clientWidth || window.innerWidth);
        H = Math.max(1, container.clientHeight || window.innerHeight);
        containerRect = null;
        DPR = Math.min(window.devicePixelRatio || 1, 2);
        PX = clamp(Math.min(W / 1920, H / 1080), 0.6, 2.5);
        fx.width = Math.round(W * DPR);
        fx.height = Math.round(H * DPR);
        fxctx.setTransform(DPR, 0, 0, DPR, 0, 0);
        resizeBloom();
        layoutCache.clear();

        const lineIdx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex();
        finishing = false;
        pendingLineIndex = lineIdx;
        lastIndexSeen = lineIdx;
        shakeSpring.x = shakeSpring.y = shakeSpring.vx = shakeSpring.vy = 0;
        renderedLineIndex = -2;
        buildCurrent(!!withEntry);
        applyLift();

        syncLateLine(pausedAt || performance.now());
        staticPainted = -999;
    }

    const layoutCache = new Map();

    function getLayout(line, idx) {
        if (!line) return null;
        const theme = ctx.getTheme ? ctx.getTheme() : {animationIntensity: 'normal'};
        const key = layoutCacheKey(line, theme.animationIntensity, 20, 100, H, W);
        if (layoutCache.has(key)) return layoutCache.get(key);
        const dw = buildDisplayWords(line, folium.lyrics && folium.lyrics.segmentWords, folium);
        const layout = buildLayout(line, dw, theme.animationIntensity, 20, 100, H, hashSeed(ctx.seed || String(line.startTime)), W);
        layout._energy = lineEnergy(line, idx > 0 ? ctx.lines[idx - 1] : null);
        if (layoutCache.size >= LAYOUT_CACHE_MAX) layoutCache.delete(layoutCache.keys().next().value);
        layoutCache.set(key, layout);
        return layout;
    }

    const currentBox = document.createElement('div');
    currentBox.style.cssText = 'position:absolute;inset:0;display:flex;align-items:center;justify-content:center;pointer-events:none';
    stage.appendChild(currentBox);

    const debris = [];
    const CRACK_BG = (() => {
        const rand = mulberry32(hashSeed('iron-time-crack'));
        const paths = [];
        for (let i = 0; i < 18; i++) {
            let x = rand() * 100, y = rand() * 30;
            let d = `M${x.toFixed(1)},${y.toFixed(1)}`;
            const steps = 2 + (rand() * 3 | 0);
            for (let s = 0; s < steps; s++) {
                x += (rand() - 0.5) * 44;
                y += 16 + rand() * 34;
                d += `L${x.toFixed(1)},${y.toFixed(1)}`;
            }
            paths.push(`<path d="${d}" fill="none" stroke="rgba(16,6,3,.9)" stroke-width="${(0.6 + rand() * 1.3).toFixed(1)}"/>`);
        }
        const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" preserveAspectRatio="none">${paths.join('')}</svg>`;
        return 'url("data:image/svg+xml;utf8,' + encodeURIComponent(svg) + '")';
    })();

    let currentLayout = null, renderedLineIndex = -2;
    let currentLineDur = Infinity;
    // 本行 DOM 建好的时刻（秒）：字的「从下方升起」窗口以它为最早起点。
    // 换行门控让新行往往只比开唱早 0.1s 才建出来，用理论起点会切掉大半个窗口。
    let lineBuiltSec = 0;
    // 上一次真正重建文字层时的「排版签名」，onChange 里用来判断要不要推倒重来
    let paintSig = '';

    function paintSigOf(stack, weight) {
        const disp = ctx.getDisplay ? ctx.getDisplay() : {};
        const li = renderedLineIndex >= 0 && ctx.lines ? ctx.lines[renderedLineIndex] : null;
        const sKeys = Object.keys(DEFAULTS).map(k => S[k]).join(',');
        return [
            renderedLineIndex, li ? li.fullText : '', li ? li.startTime : '',
            disp.lyricsFontScale, disp.showText, themeForFont.animationIntensity,
            sKeys, weight, stack, W, H, ctx.seed,
        ].join('|');
    }

    let staticPainted = -999;
    const wordNodes = [];

    let themeForFont = ctx.getTheme ? ctx.getTheme() : {};

    const hostFontStack = (theme) => {
        try {
            if (folium.theme && typeof folium.theme.resolveFontStack === 'function') {
                const s = folium.theme.resolveFontStack(theme);
                if (typeof s === 'string' && s) return s;
            }
        } catch (e) {
        }
        return resolveFontStack(theme);
    };
    const hostFontWeight = (theme, fallback) => {
        try {
            if (folium.theme && typeof folium.theme.resolveFontWeight === 'function') {
                const w = folium.theme.resolveFontWeight(theme, fallback);
                if (typeof w === 'number' && Number.isFinite(w)) return w;
            }
        } catch (e) {
        }
        return resolveFontWeight(theme, fallback);
    };
    let fontStack = hostFontStack(themeForFont);
    let fontWeight = hostFontWeight(themeForFont, 700);

    stage.style.fontFamily = fontStack;

    // ---- 文字层复用池 ----
    // 换行时不再销毁重建 DOM：骨架 / 行 / 词槽都跨行复用，只更新文字、尺寸与状态。
    // 池只扩容不回收，槽位数跟随历史最长的一行。
    const sk = {box: null, area: null, line: null, column: null, inner: null, rows: []};

    function ensureSkeleton(box) {
        if (sk.area && sk.box === box) return;
        sk.box = box;
        sk.rows.length = 0;
        const area = sk.area = document.createElement('div');
        area.style.cssText = 'position:relative;width:100%;height:min(70vh,100%);display:flex;align-items:center;justify-content:center;padding:2rem;box-sizing:border-box;pointer-events:none';
        const line = sk.line = document.createElement('div');
        line.dataset && (line.dataset.overlapFitLine = '');
        line.style.cssText = 'display:flex;flex-direction:row-reverse;align-items:stretch;justify-content:center;width:100%;max-width:64rem;gap:2rem';
        const column = sk.column = document.createElement('div');
        column.style.cssText = 'position:relative;display:flex;align-items:center;justify-content:center;padding-left:.75rem;padding-right:.75rem;min-width:3.8rem';
        const inner = sk.inner = document.createElement('div');
        inner.style.cssText = 'position:relative;display:flex;flex-direction:column;align-items:center;justify-content:flex-start';
        area.appendChild(line);
        line.appendChild(column);
        column.appendChild(inner);
        box.appendChild(area);
        applyLift();
    }

    // 整块文字上移：area 本来就是 position:relative 的 flex 项，给个 top 只是把它画高一点，
    // 不参与布局计算（量高用的 clientHeight / offsetHeight 不变），也不会像 transform 那样
    // 新建层叠上下文——文字层里那些 mix-blend-mode:screen 的辉光还要和画布上的粒子混合。
    // 上移幅度按 area 上下留白封顶，避免整块文字被舞台裁掉。
    function applyLift() {
        if (!sk.area) return;
        const pct = clamp(typeof S.vlift === 'number' ? S.vlift : 0, -10, 20);
        const px = clamp(-H * pct / 100, -H * 0.13, H * 0.04);
        sk.area.style.top = Math.abs(px) < 0.5 ? '' : `${px.toFixed(1)}px`;
    }

    function ensureRow(ri) {
        let r = sk.rows[ri];
        if (r) return r;
        const el = document.createElement('div');
        el.dataset && (el.dataset.overlapFitRow = '');
        el.style.cssText = 'position:relative;display:inline-flex;flex-direction:row;align-items:center;justify-content:center;white-space:nowrap;line-height:1;min-width:auto;min-height:auto;padding:.2rem .5rem;transform-origin:center';
        sk.inner.appendChild(el);
        r = sk.rows[ri] = {el, cells: []};
        return r;
    }

    function makeCell(faceBg, rustBg) {
        const holder = document.createElement('span');
        holder.style.cssText = `position:relative;display:inline-block;white-space:nowrap;transition:none;transform-origin:center;will-change:transform;line-height:${GLOW_LINE_HEIGHT}`;
        const mk = css => {
            const s = document.createElement('span');
            s.style.cssText = css;
            return s;
        };
        const face = mk(`position:relative;display:block;white-space:pre;color:transparent;-webkit-text-fill-color:transparent;background-image:${faceBg};background-size:184px 184px,auto,auto,auto,auto;background-blend-mode:soft-light,overlay,screen,normal;-webkit-background-clip:text;background-clip:text;filter:drop-shadow(0 1px 0 rgba(0,0,0,.85));opacity:1;transition:none;z-index:1`);
        const rust = mk(`position:absolute;inset:0;white-space:pre;color:transparent;-webkit-text-fill-color:transparent;background-image:${rustBg};background-size:184px 184px,auto,auto,auto;background-blend-mode:overlay,normal,normal,normal;-webkit-background-clip:text;background-clip:text;opacity:.95;mix-blend-mode:normal;transition:none;z-index:2`);
        const edge = mk('position:absolute;inset:0;white-space:pre;color:#4A1F12;clip-path:inset(64% 0 0 0);opacity:0;mix-blend-mode:multiply;transition:none;z-index:3');
        const ghost = mk('position:absolute;inset:0;white-space:pre;color:#C4C2B8;opacity:0;transform:translate3d(-2px,1px,0);mix-blend-mode:screen;transition:none;z-index:4');
        const ghost2 = mk('position:absolute;inset:0;white-space:pre;color:#FFE9A8;opacity:0;transform:translate3d(2px,-1px,0);mix-blend-mode:screen;transition:none;z-index:5');
        const heat = mk(`position:absolute;inset:0;white-space:pre;color:${palette.hot};opacity:0;mix-blend-mode:screen;transition:none;z-index:6`);
        const glow = mk('position:absolute;inset:0;white-space:pre;color:transparent;opacity:0;mix-blend-mode:screen;transition:none;z-index:7');
        holder.appendChild(face);
        holder.appendChild(rust);
        holder.appendChild(edge);
        holder.appendChild(ghost);
        holder.appendChild(ghost2);
        holder.appendChild(heat);
        holder.appendChild(glow);
        return {
            holder, face, rust, edge, ghost, ghost2, heat, glow,
            text: null, fw: 0, glowShadow: '', fallCrack: null, shards: null, shardText: null,
        };
    }

    const GHOST1_AT = 'translate3d(-2px,1px,0)';
    const GHOST2_AT = 'translate3d(2px,-1px,0)';

    function bindCell(cell, w, fontSize, weight, margin, glowShadow) {
        if (cell.text !== w.text) {
            const t = w.text;
            cell.text = t;
            cell.face.textContent = t;
            cell.rust.textContent = t;
            cell.edge.textContent = t;
            cell.ghost.textContent = t;
            cell.ghost2.textContent = t;
            cell.heat.textContent = t;
            cell.glow.textContent = t;
            if (cell.fallCrack) cell.fallCrack.textContent = t;
            if (cell.shards) {
                for (let i = 0; i < cell.shards.length; i++) cell.shards[i].el.textContent = t;
                cell.shardText = t;
            }
        }
        const holder = cell.holder;
        holder.style.display = 'inline-block';
        holder.style.fontSize = `${fontSize}px`;
        if (cell.fw !== weight) {
            cell.fw = weight;
            holder.style.fontWeight = weight;
        }
        holder.style.marginInlineEnd = margin;
        if (cell.glowShadow !== glowShadow) {
            cell.glowShadow = glowShadow;
            cell.glow.style.textShadow = glowShadow;
        }
        // 上一行的落尽/碎裂状态必须清干净，否则新行会带着残影出现
        holder.style.opacity = '1';
        // 新词槽默认不出手前不可见，等抛掷窗口到了由 paintLyric 打开
        holder.style.visibility = 'hidden';
        cell.ghost.style.transform = GHOST1_AT;
        cell.ghost2.style.transform = GHOST2_AT;
        if (cell.fallCrack) cell.fallCrack.style.opacity = '0';
        if (cell.shards) {
            for (let i = 0; i < cell.shards.length; i++) cell.shards[i].el.style.opacity = '0';
        }
    }

    function renderLayout(layout, box, withEntry) {
        const nodes = [];
        ensureSkeleton(box);
        if (!layout) {
            for (let i = 0; i < sk.rows.length; i++) sk.rows[i].el.style.display = 'none';
            return nodes;
        }
        const fontScale = ctx.getDisplay ? ctx.getDisplay().lyricsFontScale : 1;
        const userScale = Number.isFinite(S.fscale) && S.fscale > 0 ? S.fscale : 1;
        const fontSize = fontPlan(layout, W, H, (Number.isFinite(fontScale) && fontScale > 0 ? fontScale : 1) * userScale, ctx.lines);
        const fontJitter = clamp(Number.isFinite(S.fjitter) ? S.fjitter : 0, 0, 0.5);
        const spacing = computePartitaSpacing(layout);
        const faceBg = FACE_BG.replace('__RUST__', rustTexUrl());
        const rustBg = RUST_BG.replace('__RUST__', rustTexUrl());
        const glowK = clamp(S.glow, 0.2, 2);
        const energy = layout._energy != null ? layout._energy : 1;
        const r1 = (3 * glowK * FX_GAIN).toFixed(1), r2 = (9 * glowK * FX_GAIN).toFixed(1),
            r3 = (20 * glowK * FX_GAIN * (0.6 + energy * 0.4)).toFixed(1);
        const glowShadow = `0 0 ${r1}px var(--heatColor),0 0 ${r2}px var(--heatColor),0 0 ${r3}px ${palette.red}`;
        sk.line.style.perspective = `${layout.perspective}px`;

        layout.rows.forEach((row, ri) => {
            const sp = spacing[ri] || {};
            const r = ensureRow(ri);
            const rowEl = r.el;
            const enter = withEntry && !reduceMotion();
            const entryY = enter ? (-30 - row.rowIndex * 6) * energy : 0;
            rowEl.style.display = 'inline-flex';
            rowEl.style.alignSelf = row.alignSelf || 'center';
            rowEl.style.marginBottom = sp.marginBottom || (row.marginBottom + 'rem');
            rowEl.style.transform = `translate3d(${row.rowX}px,${(row.rowY + entryY).toFixed(2)}px,0) rotate(${row.rowRotate}deg)`;

            row._el = rowEl;
            row._entrySpring = {x: entryY, v: 0, k: 180, c: 22};
            row._entryActive = enter;

            row.words.forEach((w, wi) => {
                let cell = r.cells[wi];
                if (!cell) {
                    cell = r.cells[wi] = makeCell(faceBg, rustBg);
                }
                if (cell.holder.parentNode !== rowEl) rowEl.appendChild(cell.holder);
                // 每个字的字号在「全曲统一基准」上再随机收一点：只往下抖（1-jitter ~ 1），
                // 所以整首歌不会因为随机而超出尺寸预算，看起来是手写错落而不是被放大。
                // 种子用开唱时刻，同一句重播、跳转回来都是同一个字号；乘 7919 是为了让相邻两字
                // 也差得开（直接乘 1000 时 sin 哈希在相邻值上会撞出几乎相同的数）。
                const jf = fontJitter > 0 ? 1 - fontJitter * fracRand(w.start * 7919 + 3.7, 17) : 1;
                const fsW = fontSize * jf;
                bindCell(cell, w, fsW, fontWeight, (sp.wordMargins && sp.wordMargins[wi]) || WORD_GAP, glowShadow);

                const ws = w.start * 1000;
                nodes.push({
                    w, cell,
                    holder: cell.holder, face: cell.face, rust: cell.rust, edge: cell.edge,
                    ghost: cell.ghost, ghost2: cell.ghost2, heat: cell.heat, glow: cell.glow,
                    scale: w.scale != null ? w.scale : 1,
                    fontPx: fsW,
                    fontJit: jf,
                    // 抛掷的个体差异：出手深度、越顶高度、横向漂移方向与自旋量
                    tv: {
                        d: 0.82 + fracRand(ws, 21) * 0.36,
                        a: 0.85 + fracRand(ws, 22) * 0.4,
                        x: (fracRand(ws, 23) > 0.5 ? 1 : -1) * (0.45 + fracRand(ws, 24) * 0.75),
                        rot: (fracRand(ws, 25) > 0.5 ? 1 : -1) * (4 + fracRand(ws, 26) * 9),
                    },
                    strain: makeSpring(200, 20),
                    lift: makeSpring(200, 20),
                    struck: false, strikeAt: 0, level: 1,
                    tossY: 0,
                    _cache: {},
                });
            });
            for (let i = row.words.length; i < r.cells.length; i++) r.cells[i].holder.style.display = 'none';
        });
        for (let i = layout.rows.length; i < sk.rows.length; i++) sk.rows[i].el.style.display = 'none';
        return nodes;
    }

    function stepRowEntries(dt) {
        if (reduceMotion()) return;
        if (!currentLayout || !currentLayout.rows) return;
        for (const row of currentLayout.rows) {
            if (!row._el || !row._entrySpring || !row._entryActive) continue;
            stepSpring(row._entrySpring, 0, dt);
            row._el.style.transform = `translate3d(${row.rowX}px,${(row.rowY + row._entrySpring.x).toFixed(2)}px,0) rotate(${row.rowRotate}deg)`;
            if (Math.abs(row._entrySpring.x) < 0.15 && Math.abs(row._entrySpring.v) < 0.15) {
                row._entryActive = false;
            }
        }
    }

    // ---- 上抛：一次成形的抛物线（切水果式抛掷）----
    // 旧写法是「开唱前缓动升起 + 开唱瞬间给一个上初速」两段拼接：缓动到位的速度是 0，
    // 紧接着第二段又从 -v0 起步，中间必然顿一下，看起来就是「原地蹦一下」。
    // 现在用一条抛物线同时穿过三个点：出手点（本位下方 D）、顶点（本位上方 A）、
    // 落点（本位，正好是开唱时刻），位置和速度全程连续。
    // 顶点在飞行进度 uA 处，由 A、D 决定：uA = r/(1+r)，r = sqrt(1+D/A)，
    // 于是升段占约 65%、落段 35%，和切水果里「慢慢升、快落下」的节奏同构。
    const TOSS_FLIGHT = 0.62;
    const TOSS_DEPTH = 2.0;   // 出手点在字下方多深（× 字号）
    const TOSS_APEX = 0.75;   // 越顶多高（× 字号）

    // 换行提前量：新行的 DOM 要在首字开唱前 TOSS_FLIGHT 秒建好，首字才有完整的抛掷弧线。
    // 触发换行到新行真正建好还有约 90ms 的收尾延迟，一并算进去。
    // 两句挨得紧（快歌）时提前量就取整个空隙，弧线自动变矮；空隙为 0 时首字直接落位。
    const SWITCH_LAT = 0.1;

    function switchLead(prevEnd, nextStart) {
        if (!isFinite(nextStart) || !(prevEnd > 0)) return 0.06;
        const gap = Math.max(0, nextStart - prevEnd);
        return Math.min(TOSS_FLIGHT + SWITCH_LAT, gap);
    }

    function lastSungEnd(line) {
        if (!line) return -1;

        let e = 0;
        if (Array.isArray(line.words)) {
            for (const w of line.words) {
                const we = typeof w.end === 'number' ? w.end
                    : (typeof w.endTime === 'number' ? w.endTime : 0);
                if (we > e) e = we;
            }
        }
        if (e <= 0 && typeof line.endTime === 'number' && isFinite(line.endTime)) e = line.endTime;
        return e;
    }

    function resolveLineIndex() {
        const hostIdx = ctx.getLineIndex();
        if (ctx.staticMode || !ctx.lines || !ctx.lines.length) return hostIdx;
        const t = lyricTime;
        if (!(t > 0)) return hostIdx;
        let pick = hostIdx;
        for (let i = hostIdx >= 0 ? hostIdx + 1 : 0; i < ctx.lines.length; i++) {
            const nx = ctx.lines[i];
            if (!nx || typeof nx.startTime !== 'number') break;
            if (t < nx.startTime) {
                const pe = lastSungEnd(ctx.lines[i - 1]);
                if (pe > 0) {
                    const lead = switchLead(pe, nx.startTime);
                    if (t >= Math.max(pe, nx.startTime - lead)) pick = i;
                }
                break;
            }
            pick = i;
        }
        return pick;
    }

    function buildCurrent(withEntry = true) {
        const idx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex();
        if (idx >= 0 && currentBox.style.visibility) currentBox.style.visibility = '';
        if (idx === renderedLineIndex) return;
        renderedLineIndex = idx;
        lineBuiltSec = ctx.staticMode ? -1e9 : lyricTime;
        let dur = Infinity;
        if (idx >= 0 && ctx.lines[idx]) {
            const ln = ctx.lines[idx];
            let s = typeof ln.startTime === 'number' ? ln.startTime : 0;
            let e = typeof ln.endTime === 'number' ? ln.endTime : 0;
            if (Array.isArray(ln.words)) {
                for (const w of ln.words) {
                    const we = typeof w.end === 'number' ? w.end : (typeof w.endTime === 'number' ? w.endTime : 0);
                    if (we > e) e = we;
                }
            }
            if (e > s) dur = e - s;
        }
        currentLineDur = dur;
        // 消逝窗口：本行最后一个词结束 → 下一行真正接管 DOM 还剩多久。
        // 接管时刻 = max(本行最后一个词唱完, 下一行开唱前 switchLead)，快歌衔接紧时窗口变小，
        // 锈烂/碎裂按比例压缩，不会碎到一半被下一行顶掉。
        if (idx >= 0 && ctx.lines && ctx.lines[idx]) {
            const ln = ctx.lines[idx];
            const nx = ctx.lines[idx + 1];
            const lastEnd = lastSungEnd(ln);
            const nxStart = nx && typeof nx.startTime === 'number' ? nx.startTime : Infinity;
            const switchAt = isFinite(nxStart) ? Math.max(lastEnd, nxStart - switchLead(lastEnd, nxStart)) : Infinity;
            const remain = (isFinite(switchAt) && lastEnd > 0)
                ? (switchAt - lastEnd) * 1000
                : Infinity;
            curDecay = decaySpan(remain);
        } else {
            curDecay = decaySpan(Infinity);
        }
        currentLayout = idx >= 0 ? getLayout(ctx.lines[idx], idx) : null;
        wordNodes.length = 0;
        if (!currentLayout) return;
        // 只渲染这一遍。以前为了「先量出要不要缩字号」会再建一整行 DOM（等于每换一句都全量
        // 重排两次），现在字号由 fontPlan 解析式给出，渲染完直接在已有节点上改 fontSize 复核。
        wordNodes.push(...renderLayout(currentLayout, currentBox, withEntry));
        if (wordNodes.length) {
            const area = currentBox.firstChild;
            const lineEl = area && area.querySelector ? area.querySelector('[data-overlap-fit-line]') : null;
            const need = (area && lineEl) ? measureOverlapFit(area, lineEl) : 1;
            if (need < 0.995) {
                // 兜底缩放要逐字各缩各的：每个字本来就带随机倍率，统一写一个值会把随机抹掉。
                for (let i = 0; i < wordNodes.length; i++) {
                    const n = wordNodes[i];
                    const fs1 = Math.max(10, (n.fontPx || 60) * need);
                    n.holder.style.fontSize = `${fs1.toFixed(2)}px`;
                    n.fontPx = fs1;
                }
            }
        }
        paintSig = paintSigOf(fontStack, fontWeight);
    }

    const RUST_HOLD = 0.28;
    const RUST_FALL = 0.55;
    const RUST_MAX = 0.92;
    const RUST_FACE_DARKEN = 0.6;

    const DECAY_MS = 1300;
    const SHARD_AT = 0.00, SHARD_SPAN = 0.36;
    const FALL_AT = 0.22, FALL_SPAN = 0.50;
    const DUST_AT = 0.60, DUST_SPAN = 0.40;

    // 消逝节奏：慢歌保留 2.13s 的厚重感；快歌按「本行最后一个词结束 → 下一行切换」的
    // 剩余时间等比压缩，避免碎裂动画跑到一半就被下一句顶掉。下限 350ms，保证碎裂仍成立。
    const FALL_START_MS = (RUST_HOLD + RUST_FALL) * 1000;
    const DECAY_TOTAL_MS = FALL_START_MS + DECAY_MS;
    const DECAY_MIN_MS = 350;
    const decaySpan = remainMs => {
        const total = isFinite(remainMs)
            ? clamp(remainMs * 0.9, DECAY_MIN_MS, DECAY_TOTAL_MS)
            : DECAY_TOTAL_MS;
        const k = total / DECAY_TOTAL_MS;
        return {
            total,
            hold: RUST_HOLD * 1000 * k,
            fall: RUST_FALL * 1000 * k,
            head: FALL_START_MS * k,
            tail: DECAY_MS * k,
        };
    };
    let curDecay = decaySpan(Infinity);

    const seg = (u, at, span) => clamp((u - at) / span, 0, 1);

    function fallPhases(sinceEndMs) {
        const u = clamp((sinceEndMs - curDecay.head) / curDecay.tail, 0, 1);
        return {
            u,
            shard: seg(u, SHARD_AT, SHARD_SPAN),
            fall: seg(u, FALL_AT, FALL_SPAN),
            dust: seg(u, DUST_AT, DUST_SPAN),
        };
    }

    function ensureFallCrack(n) {
        const cell = n.cell;
        if (cell.fallCrack) return cell.fallCrack;
        const cr = document.createElement('span');
        cr.textContent = n.w.text;
        cr.style.cssText = `position:absolute;inset:0;white-space:pre;color:transparent;-webkit-text-fill-color:transparent;background-image:${CRACK_BG};background-size:100% 100%;-webkit-background-clip:text;background-clip:text;opacity:0;transition:none;z-index:8`;
        n.holder.appendChild(cr);
        cell.fallCrack = cr;
        return cr;
    }

    const SHARD_PIECE = [
        'polygon(0% 0%, 46% 0%, 40% 44%, 0% 38%)',
        'polygon(46% 0%, 100% 0%, 100% 30%, 62% 40%, 40% 44%)',
        'polygon(0% 38%, 40% 44%, 48% 100%, 0% 100%)',
        'polygon(40% 44%, 62% 40%, 100% 30%, 100% 78%, 66% 100%, 48% 100%)',
        'polygon(62% 40%, 100% 78%, 66% 100%)',
    ];

    function ensureShards(n) {
        const cell = n.cell;
        if (cell.shards) {
            if (cell.shardText !== n.w.text) {
                cell.shardText = n.w.text;
                for (let i = 0; i < cell.shards.length; i++) cell.shards[i].el.textContent = n.w.text;
            }
            return cell.shards;
        }
        const faceBg = FACE_BG.replace('__RUST__', rustTexUrl());
        const rustBg = RUST_BG.replace('__RUST__', rustTexUrl());
        const rand = mulberry32(hashSeed(n.w.text + '|shard|' + (n.w.start || 0)));
        const shards = SHARD_PIECE.map(clip => {
            const sp = document.createElement('span');
            sp.textContent = n.w.text;
            sp.style.cssText = `position:absolute;inset:0;white-space:pre;color:transparent;-webkit-text-fill-color:transparent;background-image:${rustBg},${faceBg};background-size:184px 184px,184px 184px,auto,auto,auto,auto,auto,auto,auto;background-blend-mode:overlay,soft-light,overlay,screen,normal,overlay,normal,normal;-webkit-background-clip:text;background-clip:text;clip-path:${clip};opacity:0;transition:none;z-index:9;will-change:transform,opacity`;
            n.holder.appendChild(sp);
            return {
                el: sp,
                dx: (rand() - 0.5) * 16, dy: (rand() - 0.5) * 12,
                rot: (rand() - 0.5) * 26,
                rustBias: 0.9 + rand() * 0.1, seed: rand() * 1000,
            };
        });
        cell.shards = shards;
        cell.shardText = n.w.text;
        return shards;
    }

    function applyWordFall(n, sinceEndMs, now, paint) {
        const ph = fallPhases(sinceEndMs);

        const ss = (el, prop, val) => {
            if (!paint) return;
            el.style[prop] = val;
            if (prop === 'opacity' && n._cache) {
                const k = el === n.face ? 'fo' : el === n.rust ? 'ro' : el === n.edge ? 'eo'
                    : el === n.heat ? 'heo' : el === n.glow ? 'go' : null;
                if (k) n._cache[k] = val;
            }
        };
        const baseX = n.w.x || 0, baseY = (n.w.y || 0) + (n.lift ? n.lift.x : 0) + (n.tossY || 0);
        const baseScale = n.strain ? Math.max(0.5, n.strain.x) : 1;
        const baseRot = n.w.rotate || 0;

        if (ph.shard <= 0) {
            n.fallDebrisFired = false;
            n.fallDustFired = false;
            n.fallDustBurst2 = false;
            n.fallHidden = false;
            ss(n.holder, 'opacity', '1');
            ss(n.holder, 'transform', `translate3d(${baseX}px,${baseY}px,0) scale(${baseScale.toFixed(4)}) rotate(${baseRot}deg)`);
            if (n.cell.shards) n.cell.shards.forEach(s => {
                ss(s.el, 'opacity', '0');
            });
            if (n.cell.fallCrack) ss(n.cell.fallCrack, 'opacity', '0');
            return;
        }

        const traceFade = 1 - ph.fall;
        const cr = ensureFallCrack(n);
        ss(cr, 'opacity', (Math.min(1, ph.shard * 1.3) * 0.9 * traceFade).toFixed(3));
        ss(n.edge, 'opacity', (Math.max(parseFloat(n.edge.style.opacity) || 0, ph.shard * 0.45) * traceFade).toFixed(3));
        ss(n.holder, 'opacity', '1');
        ss(n.holder, 'transform', `translate3d(${baseX}px,${baseY}px,0) scale(${baseScale.toFixed(4)}) rotate(${baseRot}deg)`);

        const shards = ensureShards(n);
        const reveal = Math.min(1, ph.shard * 1.6);
        const wholeFade = 1 - reveal;
        const rustedFace = 0.55 + 0.45 - RUST_FACE_DARKEN;
        ss(n.face, 'opacity', (wholeFade * rustedFace).toFixed(3));
        ss(n.rust, 'opacity', (wholeFade * RUST_MAX).toFixed(3));
        ss(n.heat, 'opacity', '0');
        ss(n.glow, 'opacity', '0');

        shards.forEach(s => {
            const jitter = Math.sin(s.seed + now * 0.02) * (1 - ph.fall) * 2;
            const dx = s.dx * (0.35 + ph.fall * 1.6) + jitter;
            const dy = s.dy * (0.35 + ph.fall * 1.6) + ph.fall * ph.fall * (18 + (s.seed % 14));
            const rot = s.rot * (0.3 + ph.fall * 1.5);
            const shrink = 1 - ph.fall * 0.28 - ph.dust * 0.45;
            ss(s.el, 'transform', `translate3d(${dx.toFixed(2)}px,${dy.toFixed(2)}px,0) rotate(${rot.toFixed(2)}deg) scale(${Math.max(0.05, shrink).toFixed(3)})`);
            const rusten = (ph.fall * 0.35 + ph.dust * 0.5) * s.rustBias;
            ss(s.el, 'filter', rusten > 0.001 ? `brightness(${(1 - rusten * 0.45).toFixed(3)}) sepia(${Math.min(1, rusten).toFixed(3)}) saturate(${(1 + rusten * 0.5).toFixed(3)})` : 'none');
            ss(s.el, 'opacity', (reveal * (1 - ph.dust)).toFixed(3));
        });

        if (ph.fall >= FALL_AT && !n.fallDebrisFired) {
            n.fallDebrisFired = true;
            spawnDebris([{n, seed: n.fallSeed != null ? n.fallSeed : (n.fallSeed = Math.random() * 1000)}]);
        }
        if (ph.dust >= 0.15 && !n.fallDustFired) {
            n.fallDustFired = true;
            spawnFineDust(n, false, now);
        }
        if (ph.dust >= 0.55 && !n.fallDustBurst2) {
            n.fallDustBurst2 = true;
            spawnFineDust(n, true, now);
        }
        if (ph.dust >= 1 && !n.fallHidden) {
            n.fallHidden = true;
            ss(n.holder, 'opacity', '0');
            ss(n.face, 'opacity', '0');
            ss(n.rust, 'opacity', '0');
            ss(n.edge, 'opacity', '0');
            ss(n.heat, 'opacity', '0');
            ss(n.glow, 'opacity', '0');
            if (n.cell.fallCrack) ss(n.cell.fallCrack, 'opacity', '0');
            shards.forEach(s => {
                ss(s.el, 'opacity', '0');
            });
        }
    }

    function spawnFineDust(n, tail, now) {
        if (reduceMotion()) return;
        const rand = Math.random;
        const rustColors = [[150, 60, 26], [96, 34, 16], [58, 28, 20], [180, 74, 24]];
        const rect = n._rect || (n.holder.getBoundingClientRect && n.holder.getBoundingClientRect());
        const cr = hostOrigin();
        const cx = rect ? (rect.left - cr.left + rect.width / 2) : (W / 2 + (n.w.x || 0));
        const cy = rect ? (rect.top - cr.top + rect.height / 2) : (H / 2 + (n.w.y || 0));
        if (!tail && n.level >= 2 && S.shock > 0) {
            if (rect) {
                shocks.push({
                    x: cx,
                    y: rect.top - cr.top + rect.height - 2,
                    at: now != null ? now : performance.now(),
                    level: 1, punct: false,
                    rings: [{delay: 0, scale: 0.35, life: 260, tint: 0.5}],
                    energy: currentLayout && currentLayout._energy != null ? currentLayout._energy : 1,
                    seed: hashSeed('dust|' + (n.w.start || 0)) * 0.001,
                });
            }
        }
        const count = Math.round((tail ? 18 + rand() * 12 : 12 + rand() * 8) * DUST_GAIN);
        for (let k = 0; k < count; k++) {
            const ang = rand() * Math.PI * 2;
            const sp = (tail ? 8 + rand() * 30 : 18 + rand() * 70) * PX;
            debris.push({
                x: cx + (rand() - 0.5) * (tail ? 36 : 24) * PX, y: cy + (rand() - 0.5) * (tail ? 26 : 18) * PX,
                vx: Math.cos(ang) * sp, vy: Math.sin(ang) * sp - (tail ? 10 : 16) * PX,
                age: 0, life: tail ? 1.4 + rand() * 1.2 : 1.2 + rand() * 1.0,
                size: (tail ? 0.4 + rand() * 0.7 : 0.65 + rand() * 1.25) * PX,
                rot: rand() * 6.28, vr: (rand() - 0.5) * 7,
                color: rustColors[(rand() * rustColors.length) | 0],
                groundY: H * 0.92, dust: true,
            });
        }
    }

    function spawnDebris(nodeStates) {
        if (reduceMotion()) return;
        const rand = Math.random;
        const rustColors = [[150, 60, 26], [96, 34, 16], [58, 28, 20], [180, 74, 24]];
        const cr = hostOrigin();
        nodeStates.forEach(st => {
            const n = st.n;
            const rect = n._rect || (n.holder.getBoundingClientRect && n.holder.getBoundingClientRect());
            const cx = rect ? (rect.left - cr.left + rect.width / 2) : (W / 2 + (n.w.x || 0));
            const cy = rect ? (rect.top - cr.top + rect.height / 2) : (H / 2 + (n.w.y || 0));
            const count = 9 + (rand() * 7 | 0);
            for (let k = 0; k < count; k++) {
                const ang = rand() * Math.PI * 2;
                const sp = (30 + rand() * 96) * PX;
                debris.push({
                    x: cx + (rand() - 0.5) * 22 * PX, y: cy + (rand() - 0.5) * 18 * PX,
                    vx: Math.cos(ang) * sp, vy: Math.sin(ang) * sp - 36 * PX,
                    age: 0, life: 0.82 + rand() * 0.7,
                    size: (1.1 + rand() * 2.4) * PX, rot: rand() * 6.28, vr: (rand() - 0.5) * 7,
                    color: rustColors[(rand() * rustColors.length) | 0],
                    groundY: H * 0.92,
                });
            }
        });
    }

    function clearDecay() {
        debris.length = 0;

        particles.length = 0;
        shocks.length = 0;
        groundShockAt = 0;
    }

    const SETTLE_WINDOW_MS = 150;
    let pendingLineIndex = -2;
    let finishing = false;
    let finishStart = 0;
    let finishFromMs = 0;
    let finishTargetMs = 0;
    let finishSpeed = 1;

    let switchHardAt = 0;
    const HARD_SWITCH_MS = 180;
    const LATE_STRIKE = 0.24;

    function lineAnimEndMs(line) {
        if (!line) return -Infinity;
        let lastEnd = typeof line.endTime === 'number' ? line.endTime : 0;
        if (Array.isArray(line.words)) {
            for (const w of line.words) {
                const e = typeof w.end === 'number' ? w.end
                    : (typeof w.endTime === 'number' ? w.endTime : lastEnd);
                if (e > lastEnd) lastEnd = e;
            }
        }

        const ms = lastEnd * 1000 + FALL_START_MS + DECAY_MS;
        return isFinite(ms) ? ms : -Infinity;
    }

    function finishVirtualMs(now) {
        return finishFromMs + (now - finishStart) * finishSpeed;
    }

    function clearLineCallbacks() {
        wordNodes.length = 0;
        debris.length = 0;
    }

    function burnOutParticles(keepSec) {
        for (let i = 0; i < particles.length; i++) {
            const p = particles[i];
            if (p.ambient) continue;
            if (p.life > p.age + keepSec) p.life = p.age + keepSec;
        }
    }

    function syncLateLine(nowAt) {
        if (ctx.staticMode) return;
        const base = nowAt || performance.now();
        wordNodes.forEach(n => {
            if (lyricTime - n.w.start > LATE_STRIKE && !n.struck) {
                n.struck = true;
                n._queued = false;
                n.strikeAt = base - Math.max(0, (lyricTime - n.w.start) * 1000);
                n.fallDebrisFired = false;
                n.fallDustFired = false;
                n.fallDustBurst2 = false;
                n.fallHidden = false;
            }
        });
    }

    function requestLineSwitch(idx) {
        if (ctx.staticMode) {
            if (idx !== lastIndexSeen) {
                lastIndexSeen = idx;
                pendingLineIndex = idx;
                finishing = false;
                clearLineCallbacks();
                burnOutParticles(0.25);
                buildCurrent();
            }
            return;
        }
        if (idx === pendingLineIndex) return;
        pendingLineIndex = idx;
        if (idx === renderedLineIndex) {
            finishing = false;
            return;
        }

        const rush = !ctx.staticMode && idx > ctx.getLineIndex();
        finishFromMs = lyricTime * 1000;
        finishTargetMs = lineAnimEndMs(ctx.lines[renderedLineIndex]);

        if (finishTargetMs > finishFromMs) finishTargetMs = Math.min(finishTargetMs, finishFromMs + 4000);
        finishSpeed = Math.max(1, (finishTargetMs - finishFromMs) / (rush ? 90 : SETTLE_WINDOW_MS));
        finishStart = performance.now();
        if (!finishing) switchHardAt = finishStart + HARD_SWITCH_MS;
        finishing = true;
    }

    function tryLineSwitch(now) {
        if (!finishing) return;

        if (now < switchHardAt && finishVirtualMs(now) < finishTargetMs) return;
        finishing = false;
        if (pendingLineIndex === renderedLineIndex) return;
        clearLineCallbacks();
        burnOutParticles(0.25);
        lastIndexSeen = pendingLineIndex;
        buildCurrent();
        syncLateLine();
    }

    function paintTimeFor(now) {
        return finishing ? finishVirtualMs(now) / 1000 : lyricTime;
    }

    const particles = [], shocks = [];
    const SHAKE_K = 260, SHAKE_C = 22, SHAKE_IMP = 55;
    const shakeSpring = {x: 0, y: 0, vx: 0, vy: 0};
    let flashTimes = [], lastFrame = performance.now();
    let lastIndexSeen = -2;
    let lastPaused = false;
    let groundShockAt = 0, groundShockX = 0;

    function sparkRgb(t) {
        return lutRgb[clamp(Math.floor(t * 255), 0, 255)];
    }

    function durGain(dur) {
        return clamp(0.72 + clamp(dur / 0.30, 0.5, 1.8) * 0.30, 0.72, 1.26);
    }

    function groundFor() {
        return H * 0.9;
    }

    function spawnSecondary(p) {
        for (let i = 0, n = (2 + (p._rand() * 3 | 0)) * FX_GAIN; i < n && particles.length < MAX_PARTICLES; i++) {
            const ang = Math.PI / 2 + (p._rand() - 0.5) * 100 * RAD;
            const v = (60 + p._rand() * 120) * 0.9 * PX;
            particles.push({
                x: p.x, y: p.y - 1, vx: Math.cos(ang) * v, vy: Math.sin(ang) * v,
                age: 0, life: (0.22 + p._rand() * 0.28) * S.life,
                size: (0.7 + p._rand() * 0.7) * PX, layer: 0, shape: 'debris',
                rot: p._rand() * 6.28, vr: (p._rand() * 2 - 1) * 8,
                verts: [0.7, 1.1, 0.8], secondary: true, groundY: p.groundY, _rand: p._rand,
            });
        }
    }

    function spawnBranches(p) {
        const rnd = p._rand;
        const n = p.variant === 1 ? 3 + (rnd() < 0.5 ? 0 : 1) : 2;
        const baseAng = Math.atan2(p.vy, p.vx);
        const baseSpd = Math.hypot(p.vx, p.vy);
        const remain = Math.max(0.16, (p.life - p.age) * 1.2);
        for (let k = 0; k < n && particles.length < MAX_PARTICLES; k++) {
            const off = (k / (n - 1) - 0.5) * 2 * (0.22 + rnd() * 0.32);
            const ang = baseAng + off + (rnd() - 0.5) * 0.18;
            const spd = baseSpd * (0.80 + rnd() * 0.40);
            particles.push({
                x: p.x, y: p.y, vx: Math.cos(ang) * spd, vy: Math.sin(ang) * spd,
                age: 0, life: remain * (0.80 + rnd() * 0.35),
                g: p.g, size: p.size * (0.60 + rnd() * 0.28),
                layer: p.layer, shape: 'trail', rot: rnd() * 6.283, vr: (rnd() * 2 - 1) * 5,
                variant: 0, seed: rnd() * 1000, verts: [1, 1, 1],
                secondary: false, branched: true, groundY: p.groundY, _rand: p._rand,
            });
        }
        p.age = p.life;
    }

    function emitSparks(node, now, budget) {
        if (reduceMotion()) return;
        // r 由本帧开头的批量量测给出（见 paintLyric），没有才现场量
        const r = node._rect || node.holder.getBoundingClientRect();
        const cr = hostOrigin();
        const rand = mulberry32(hashSeed(String(node.w.start) + node.w.text));
        const dg = durGain(node.w.end - node.w.start);
        const groundY = groundFor();
        const ep = {
            x: r.left - cr.left + r.width * 0.56 + (rand() * 2 - 1) * 0.12 * r.width * (0.35 + S.asym * 0.65) + S.asym * 0.05 * r.width,
            y: r.top - cr.top + r.height * 0.82 + (rand() * 2 - 1) * 0.08 * r.height * (0.35 + S.asym * 0.65),
        };
        // 片头信息行这类短行一闪而过，粒子量打六折，避免 1.5 秒内堆到上限把首帧拖长
        const shortLine = isFinite(currentLineDur) && currentLineDur < 2;
        const mult = S.density * (0.75 + dg * 0.25) * FX_GAIN * (shortLine ? 0.6 : 1);
        const baseCount = node.level === 1 ? (8 + rand() * 6)
            : node.level === 2 ? (28 + rand() * 20)
                : (56 + rand() * 28);
        const count = Math.min(
            Math.max(0, Math.round(baseCount * mult * SPARK_GAIN * 0.81)),
            Math.max(0, (shortLine ? SHORT_LINE_PARTICLE_CAP : MAX_PARTICLES) - particles.length),
            budget === undefined ? Infinity : Math.max(0, Math.round(budget))
        );
        const lifeCap = isFinite(currentLineDur) ? Math.max(0.25, currentLineDur * 0.9) : Infinity;
        for (let i = 0; i < count; i++) {
            const lq = rand();
            const layer = lq < 0.3 ? 0 : lq < 0.85 ? 1 : 2;
            const shape = chooseShape(rand());

            const up = rand() < 0.75;
            let ang;
            if (up) ang = -Math.PI / 2 + (rand() * 2 - 1) * 60 * RAD;
            else if (rand() < 0.35) ang = (rand() < 0.5 ? 18 : 162) * RAD + (rand() - 0.5) * 18 * RAD;
            else ang = Math.PI / 2 + (rand() * 2 - 1) * 70 * RAD - (10 + rand() * 15) * RAD;
            const base = 180 + 340 * Math.pow(rand(), 1.8);
            const layerSpeed = layer === 0 ? 0.6 : layer === 2 ? 1.3 : 1;

            const solid = shape === 'debris' || shape === 'scale';

            const v = base * S.speed * layerSpeed * (up ? 3.2 : 1) * (solid ? 0.86 : 1) * PX;
            const size = (layer === 0 ? 0.6 + rand() * 0.6 : layer === 2 ? 2.5 + rand() * 1.5 : 1.2 + rand() * 1.3) * (solid ? 1.22 : 1) * PX;
            const vn = 3 + (rand() * 3 | 0), verts = [];
            for (let k = 0; k < vn; k++) verts.push(0.55 + rand() * 0.75);

            const vy0 = Math.sin(ang) * v;

            const variant = shape === 'cross'
                ? (rand() < 0.55 ? 2 : rand() < 0.5 ? 0 : 1)
                : (rand() < 0.70 ? 0 : 1);
            particles.push({
                x: ep.x, y: ep.y, vx: Math.cos(ang) * v, vy: vy0,
                age: 0,

                life: Math.min((0.35 + rand() * 0.75) * S.life * (layer === 0 ? 0.72 : 1) * (up ? 1.65 : 1.05), lifeCap),
                g: vy0 < 0 ? S.gravity * 3 * PX : null,
                size, layer, shape, rot: rand() * Math.PI * 2, vr: (rand() * 2 - 1) * (shape === 'scale' ? 4 : 8),
                variant, seed: rand() * 1000,
                verts, secondary: false, groundY, _rand: rand,
            });
        }
        if (S.shock > 0 && (node.level >= 2 || node.w.isLast)) {
            const anchorX = Math.round(ep.x);
            const anchorY = Math.round(ep.y + 8 - (node.tossY || 0));
            const rings = node.level === 3
                ? [{delay: 0, scale: 1.0, life: 240, tint: 0},
                    {delay: 0.04, scale: 2.6, life: 520, tint: 1}]
                : [{delay: 0, scale: 1.0, life: 320, tint: node.level === 2 ? 0 : 0.5}];
            shocks.push({
                x: anchorX, y: anchorY, at: now, level: node.level, punct: node.w.isLast,
                rings, energy: currentLayout && currentLayout._energy != null ? currentLayout._energy : 1,
                seed: hashSeed(String(node.w.start) + node.w.text) * 0.001,
            });
        }
        if (S.shake > 0) {
            const amp0 = node.level === 1 ? 0.8 : node.level === 2 ? 2.5 : 5;
            const amp = Math.max(0.8, amp0 * (0.7 + dg * 0.3)) * FX_GAIN;
            const jitter = (rand() * 2 - 1) * (0.4 + S.asym * 0.6);
            shakeSpring.vx += amp * S.shake * jitter * SHAKE_IMP * 0.76;
            shakeSpring.vy += amp * S.shake * -SHAKE_IMP;
            const sv = Math.hypot(shakeSpring.vx, shakeSpring.vy);
            if (sv > SHAKE_VMAX) {
                const k = SHAKE_VMAX / sv;
                shakeSpring.vx *= k;
                shakeSpring.vy *= k;
            }
        }
        if (node.level >= 2) {
            groundShockAt = now;
            groundShockX = ep.x;
        }
        if (S.peak > 0 && node.level >= 2) {
            flashTimes = flashTimes.filter(t => now - t < 1000);
            if (!(S.flashLimit && flashTimes.length >= 3)) {
                flashTimes.push(now);
            }
        }
    }

    function drawAmbientSpawn() {
        if (!S.ambient || reduceMotion() || particles.length >= MAX_PARTICLES) return;
        const ambientEnergy = currentLayout && currentLayout._energy != null ? currentLayout._energy : 1;
        if (Math.random() > 0.08 * ambientEnergy) return;
        const stops = AMBIENT_OVERRIDES[S.palette] || palette.stops;
        const cHex = stops[1 + (Math.random() * 3 | 0)];
        const rgb = [
            parseInt(cHex.slice(1, 3), 16),
            parseInt(cHex.slice(3, 5), 16),
            parseInt(cHex.slice(5, 7), 16),
        ];
        particles.push({
            x: Math.random() * W,
            y: H * (0.35 + Math.random() * 0.55),
            vx: (Math.random() - 0.5) * 10 * PX,
            vy: (-6 - Math.random() * 10) * PX,
            age: 0, life: 2.5 + Math.random() * 2.5,
            size: (0.4 + Math.random() * 0.5) * PX,
            layer: 0, shape: 'debris',
            rot: 0, vr: (Math.random() - 0.5) * 0.4,
            verts: [1, 1, 1], secondary: false,
            ambient: true, groundY: Infinity, color: rgb,
            _rand: Math.random,
        });
    }

    function drawGroundShock(now) {
        if (!groundShockAt) return;
        const gAge = now - groundShockAt;
        if (gAge > 380) {
            groundShockAt = 0;
            return;
        }
        const u = gAge / 380;
        const alpha = (1 - u) * 0.55;
        const y = H * 0.9;
        const r = 80 + u * 240;
        const grad = fxctx.createRadialGradient(0, 0, 0, 0, 0, r);
        grad.addColorStop(0, `rgba(255,190,110,${alpha.toFixed(3)})`);
        grad.addColorStop(0.5, `rgba(255,150,70,${(alpha * 0.4).toFixed(3)})`);
        grad.addColorStop(1, 'rgba(255,120,50,0)');
        fxctx.save();
        fxctx.translate(groundShockX, y);
        fxctx.scale(1, 0.15);
        fxctx.fillStyle = grad;
        fxctx.beginPath();
        fxctx.arc(0, 0, r, 0, Math.PI * 2);
        fxctx.fill();
        fxctx.restore();
    }

    function applyBloom(bx) {
        if (!S.bloom || !bloomCtx || reduceMotion()) return;
        if (!bloomW || !bloomH) return;
        if (++bloomTick % BLOOM_EVERY === 1) {
            bloomCtx.clearRect(0, 0, bloomW, bloomH);
            bloomCtx.filter = `blur(${(6 * DPR).toFixed(2)}px)`;
            bloomCtx.drawImage(fx, 0, 0, fx.width, fx.height, 0, 0, bloomW, bloomH);
            bloomCtx.filter = 'none';
        }
        fxctx.globalCompositeOperation = 'lighter';
        fxctx.globalAlpha = S.bloomStrength;
        // 只把 bloom 合成到本帧真有粒子的那块：整屏加色合成本身就是一次全屏填充，
        // 而粒子通常只占画面中间一小片。留 64px 余量吃掉 blur 的溢出。
        if (bx && bx.area < W * H * 0.9) {
            const m = 64;
            const x0 = Math.max(0, bx.x0 - m), y0 = Math.max(0, bx.y0 - m);
            const x1 = Math.min(W, bx.x1 + m), y1 = Math.min(H, bx.y1 + m);
            if (x1 > x0 && y1 > y0) {
                const kx = bloomW / W, ky = bloomH / H;
                fxctx.drawImage(
                    bloomCanvas,
                    x0 * kx, y0 * ky, (x1 - x0) * kx, (y1 - y0) * ky,
                    x0, y0, x1 - x0, y1 - y0
                );
            }
        } else {
            fxctx.drawImage(bloomCanvas, 0, 0, bloomW, bloomH, 0, 0, W, H);
        }
        fxctx.globalAlpha = 1;
        fxctx.globalCompositeOperation = 'source-over';
    }

    function drawFx(now, dt) {
        fxctx.clearRect(0, 0, W, H);
        // 本帧有内容的包围盒（CSS px），用于把 bloom 合成限制在这一块
        let bx0 = Infinity, by0 = Infinity, bx1 = -Infinity, by1 = -Infinity;
        drawAmbientSpawn();
        for (let i = particles.length - 1; i >= 0; i--) {
            const p = particles[i];
            p.age += dt;
            if (p.age >= p.life) {
                if ((p.shape === 'scale' || p.shape === 'debris') && !p.secondary && !p.ambient && p.y >= p.groundY - 12 && p._rand() < (p.shape === 'scale' ? 0.16 : 0.11)) spawnSecondary(p);
                particles.splice(i, 1);
                continue;
            }
            const drag = Math.pow(0.985, dt * 60);
            p.vx *= drag;
            p.vy *= drag;
            const g = p.ambient ? -8 * PX : (p.g != null ? p.g : S.gravity * PX);
            p.vy += g * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += (p.vr || 0) * dt;
            if (p.y > p.groundY) {
                p.y = p.groundY;
                p.vy *= -0.18;
                p.vx *= 0.62;
                p.vr *= 0.5;
            }
            const u = p.age / p.life;
            if (p.shape === 'cross' && p.variant !== 2 && !p.branched && u >= BRANCH_AT) {
                spawnBranches(p);
                continue;
            }

            const col = p.ambient ? p.color : sparkRgb(Math.pow(u, 1.1));
            const alpha = p.ambient
                ? Math.pow(1 - u, 1.5) * 0.5
                : clamp(Math.pow(1 - u, 1.1) * (p.layer === 0 ? 0.78 : 1) * 1.20, 0, 1);
            if (alpha > 0.01) {
                const m2 = p.size * 3 + 20 + Math.max(Math.abs(p.vx), Math.abs(p.vy)) * 0.09;
                if (p.x - m2 < bx0) bx0 = p.x - m2;
                if (p.x + m2 > bx1) bx1 = p.x + m2;
                if (p.y - m2 < by0) by0 = p.y - m2;
                if (p.y + m2 > by1) by1 = p.y + m2;
                const additive = p.shape === 'trail' || p.shape === 'cross';
                if (additive) fxctx.globalCompositeOperation = 'lighter';
                drawSparkShape(fxctx, p, u, col, alpha);
                if (additive) fxctx.globalCompositeOperation = 'source-over';
            }
        }
        for (let i = debris.length - 1; i >= 0; i--) {
            const p = debris[i];
            p.age += dt;
            if (p.age >= p.life) {
                debris.splice(i, 1);
                continue;
            }
            const drag = Math.pow(0.98, dt * 60);
            p.vx *= drag;
            p.vy = p.vy * drag + S.gravity * 0.6 * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.rot += p.vr * dt;
            if (p.y > p.groundY) {
                p.y = p.groundY;
                p.vy *= -0.15;
                p.vx *= 0.6;
            }
            const u = p.age / p.life;
            const a = Math.pow(1 - u, 1.2);
            const sz = p.size * (1 - u * 0.4);
            if (p.x - sz * 3 < bx0) bx0 = p.x - sz * 3;
            if (p.x + sz * 3 > bx1) bx1 = p.x + sz * 3;
            if (p.y - sz * 3 < by0) by0 = p.y - sz * 3;
            if (p.y + sz * 3 > by1) by1 = p.y + sz * 3;
            fxctx.save();
            fxctx.translate(p.x, p.y);
            fxctx.rotate(p.rot);
            if (p.dust) {
                fxctx.shadowBlur = 4;
                fxctx.shadowColor = rgbaOf(p.color, a * 0.6);
            }
            fxctx.fillStyle = rgbaOf(p.color, a);
            if (p.vr > 0) {
                fxctx.beginPath();
                fxctx.moveTo(-sz, -sz * 0.6);
                fxctx.lineTo(sz, -sz * 0.3);
                fxctx.lineTo(sz * 0.4, sz);
                fxctx.closePath();
                fxctx.fill();
            } else {
                fxctx.fillRect(-sz, -sz * 0.7, sz * 2, sz * 1.4);
            }
            fxctx.restore();
        }
        fxctx.globalAlpha = 1;
        drawGroundShock(now);

        const SHOCK_RING_N = 64;
        for (let i = shocks.length - 1; i >= 0; i--) {
            const sh = shocks[i];
            const age = now - sh.at;

            if (age >= 0 && age < 90) {
                const bu = age / 90;
                const coreK = sh.level === 3 ? 1.4 : sh.level === 2 ? 1.0 : 0.6;
                const br = (10 + bu * 30) * coreK;
                const bg = fxctx.createRadialGradient(sh.x, sh.y, 0, sh.x, sh.y, br);
                bg.addColorStop(0, `rgba(255,252,245,${((1 - bu) * coreK * 0.95).toFixed(3)})`);
                bg.addColorStop(0.45, `rgba(255,210,140,${((1 - bu) * coreK * 0.55).toFixed(3)})`);
                bg.addColorStop(1, 'rgba(255,140,50,0)');
                fxctx.fillStyle = bg;
                fxctx.beginPath();
                fxctx.arc(sh.x, sh.y, br, 0, Math.PI * 2);
                fxctx.fill();
                if (age < 60) {
                    const cu = age / 60;
                    const len = (18 + cu * 22) * coreK;
                    const ca = (1 - cu) * 0.9 * coreK;
                    fxctx.strokeStyle = `rgba(255,248,235,${ca.toFixed(3)})`;
                    fxctx.lineWidth = 2.2 * (1 - cu) + 0.6;
                    fxctx.beginPath();
                    fxctx.moveTo(sh.x - len, sh.y);
                    fxctx.lineTo(sh.x + len, sh.y);
                    fxctx.moveTo(sh.x, sh.y - len * 0.75);
                    fxctx.lineTo(sh.x, sh.y + len * 0.75);
                    fxctx.stroke();
                }
            }

            const maxR = Math.min(W, H) * SHOCK_MAX_R;
            const shEnergy = sh.energy != null ? sh.energy : 1;
            for (let k = 0; k < sh.rings.length; k++) {
                const ring = sh.rings[k];
                const local = age - ring.delay * 1000;
                if (local < 0 || local > ring.life) continue;

                const u = local / ring.life;
                const preU = Math.min(1, local / 30);
                const compression = 0.6 + 0.4 * (preU * preU * (3 - 2 * preU));
                const ease = 1 - Math.pow(1 - u, 2.4);
                const baseR = Math.min(maxR, (26 + wScale(sh.level) * 96 * S.shock) * SHOCK_GAIN * ring.scale * shEnergy);
                const rx = (8 + ease * baseR) * compression;
                const ry = (sh.punct ? rx / 1.7 : rx * 0.36) * (k === 0 ? 1 : 0.82);

                const pseed = (sh.seed || 0) + k * 1.7;
                fxctx.beginPath();
                for (let j = 0; j <= SHOCK_RING_N; j++) {
                    const th = j / SHOCK_RING_N * Math.PI * 2;
                    const perturb = 1 + 0.06 * Math.sin(3 * th + pseed) + 0.03 * Math.sin(7 * th + pseed * 1.3);
                    const px = sh.x + Math.cos(th) * rx * perturb;
                    const py = sh.y + Math.sin(th) * ry * perturb;
                    if (j === 0) fxctx.moveTo(px, py); else fxctx.lineTo(px, py);
                }
                fxctx.closePath();

                let col;
                if (ring.tint === 0) {
                    const tt = Math.min(1, u * 0.5);
                    col = [255, Math.round(248 - tt * 54), Math.round(231 - tt * 170)];
                } else if (ring.tint === 1) {
                    const tt = Math.min(1, u * 0.8);
                    col = [Math.round(255 - tt * 76), Math.round(194 - tt * 158), Math.round(61 - tt * 51)];
                } else {
                    col = sparkRgb(1 - Math.min(1, u * 0.4));
                }

                const fadeIn = Math.min(1, u * 7);
                const fadeOut = Math.pow(1 - u, 2.1);
                const a = fadeIn * fadeOut * (sh.level === 1 ? 0.32 : 0.78)
                    * clamp(S.glow, 0.2, 1.6) * (k === 0 ? 1 : 0.6);

                if (k > 0 && u > 0.5) {
                    const dash = 5 + u * 11;
                    fxctx.setLineDash([dash, 7 + (1 - u) * 22]);
                    fxctx.lineDashOffset = u * 60;
                } else {
                    fxctx.setLineDash([]);
                }

                fxctx.strokeStyle = `rgba(${col[0]},${col[1]},${col[2]},${a.toFixed(3)})`;
                fxctx.lineWidth = Math.max(0.5, (2.6 - u * 2.0) * (sh.level === 3 ? 1.3 : 1) * (k === 0 ? 1 : 0.7));
                fxctx.shadowBlur = k === 0 ? (14 * (1 - u) * (sh.level === 3 ? 1.6 : 1)) : (6 * (1 - u));
                fxctx.shadowColor = `rgba(${col[0]},${col[1]},${col[2]},${(a * 0.9).toFixed(3)})`;
                fxctx.stroke();
            }
            fxctx.setLineDash([]);
            fxctx.shadowBlur = 0;

            if (!sh.burst && age > 260 && sh.level >= 2) {
                sh.burst = true;
                const n = sh.level === 3 ? 14 : 8;
                const ringR = Math.min(maxR, (26 + wScale(sh.level) * 96 * S.shock) * SHOCK_GAIN * shEnergy);
                for (let k = 0; k < n && particles.length < MAX_PARTICLES; k++) {
                    const ang = (k / n) * Math.PI * 2 + Math.random() * 0.4;
                    const rr = ringR * 0.7;
                    particles.push({
                        x: sh.x + Math.cos(ang) * rr,
                        y: sh.y + Math.sin(ang) * rr * (sh.punct ? 0.6 : 0.36),
                        vx: Math.cos(ang) * (40 + Math.random() * 70),
                        vy: Math.sin(ang) * (40 + Math.random() * 70) - 30,
                        age: 0, life: 0.35 + Math.random() * 0.45,
                        size: 0.8 + Math.random() * 1.1, layer: 0, shape: 'debris',
                        rot: Math.random() * 6.28, vr: (Math.random() - 0.5) * 6,
                        verts: [0.7, 1.1, 0.8], secondary: true,
                        groundY: sh.y + 400, _rand: () => Math.random(),
                    });
                }
            }

            if (age > 560) shocks.splice(i, 1);
        }
        fxctx.globalAlpha = 1;

        let dt2 = Math.min(dt, 0.05);
        const steps = Math.max(1, Math.ceil(dt2 / 0.016));
        const h = dt2 / steps;
        for (let i = 0; i < steps; i++) {
            shakeSpring.vx += (-SHAKE_K * shakeSpring.x - SHAKE_C * shakeSpring.vx) * h;
            shakeSpring.vy += (-SHAKE_K * shakeSpring.y - SHAKE_C * shakeSpring.vy) * h;
            shakeSpring.x += shakeSpring.vx * h;
            shakeSpring.y += shakeSpring.vy * h;
        }
        if (reduceMotion()) {
            shakeSpring.x = shakeSpring.y = shakeSpring.vx = shakeSpring.vy = 0;
        }
        const shakeT = `translate3d(${shakeSpring.x.toFixed(2)}px,${shakeSpring.y.toFixed(2)}px,0)`;
        if (shakeT !== _lastShake) {
            _lastShake = shakeT;
            stage.style.transform = shakeT;
        }

        // 冲击波 / 地波会铺满画面，这种帧直接走整屏合成
        const wide = shocks.length > 0 || groundShockAt;
        const bx = wide || !(bx1 > bx0)
            ? null
            : {x0: bx0, y0: by0, x1: bx1, y1: by1, area: (bx1 - bx0) * (by1 - by0)};
        if (!bx && !wide) return;   // 这一帧什么都没画，连 bloom 都省了
        applyBloom(bx);
    }

    let _lastStageFilter = '';
    let _lastShake = '';
    let _lastShowText = '';
    let pausedAt = 0;

    let lastSeekProbe = 0;

    function paintLyric(timeSec, now, dt) {
        const paused = !!(ctx.isPaused && ctx.isPaused());

        if (paused && pausedAt && !ctx.staticMode) now = pausedAt;
        const showText = ctx.getDisplay ? ctx.getDisplay().showText : true;
        const showVal = showText ? '1' : '0';
        if (showVal !== _lastShowText) {
            _lastShowText = showVal;
            stage.style.opacity = showVal;
        }
        const paint = showText;

        if (!ctx.staticMode && Math.abs(lyricTime - lastSeekProbe) > 0.3) {
            wordNodes.forEach(n => {
                n._settled = false;
                n.fallDebrisFired = false;
                n.fallDustFired = false;
                n.fallDustBurst2 = false;
                n.fallHidden = false;
                const t = (timeSec - n.w.start) / Math.max(0.001, n.w.end - n.w.start);
                if (t >= 1) {
                    n.struck = true;
                    n.strikeAt = now - Math.max(0, (timeSec - n.w.start) * 1000);
                } else {
                    n.struck = false;
                    n.strikeAt = 0;
                    n.level = 1;
                }
            });
        }
        lastSeekProbe = lyricTime;

        if (paint && currentLayout && renderedLineIndex >= 0 && ctx.lines[renderedLineIndex]) {
            const line = ctx.lines[renderedLineIndex];
            const sinceLineStart = timeSec - line.startTime;
            let desired = '';
            if (sinceLineStart >= 0 && sinceLineStart < 0.32 && !reduceMotion()) {
                const u = sinceLineStart / 0.32;
                const pulse = Math.sin(u * Math.PI);
                // 量化到 0.02：这个 filter 加在整个文字层上，每改一次就是整层重新光栅化，
                // 半像素级的变化没必要写进去（19 次 → 8 次左右）。
                const q = Math.round((1 + pulse * 0.18) / 0.02) * 0.02;
                desired = q === 1 ? '' : `brightness(${q.toFixed(2)})`;
            }
            if (desired !== _lastStageFilter) {
                _lastStageFilter = desired;
                stage.style.filter = desired;
            }
        }

        const coolK = S.cool;
        let strikeN = 0;
        if (!paused) {
            for (const n of wordNodes) {
                if (n.struck) continue;
                const st = (timeSec - n.w.start) / Math.max(0.001, n.w.end - n.w.start);
                if (st > 0 && (st < 1 || timeSec - n.w.start < LATE_STRIKE)) strikeN++;
            }
        }

        // 击打量测前置：一帧最多 3 个词同时击打，若在写完本帧 transform 之后逐个
        // getBoundingClientRect，就是 3 次强制同步布局——而且正好落在粒子爆发这一帧。
        // 改成写样式之前一次性读完；量到的 rect 顺带留给锈烂阶段的碎屑/尘埃复用。
        if (!paused && paint && strikeN > 0) {
            let left = STRIKE_PER_FRAME, measured = 0;
            for (const n of wordNodes) {
                if (n.struck) continue;
                const st = (timeSec - n.w.start) / Math.max(0.001, n.w.end - n.w.start);
                const fresh = st > 0 && (st < 1 || timeSec - n.w.start < LATE_STRIKE);
                if (!fresh && !n._queued) continue;
                if (left <= 0) break;
                left--;
                const r = n.holder.getBoundingClientRect();
                if (!containerRect) containerRect = container.getBoundingClientRect();
                n._rect = {left: r.left, top: r.top, width: r.width, height: r.height};
            }
        }
        const frameBudget = (isFinite(currentLineDur) && currentLineDur < 2) ? 700 : FRAME_SPARK_BUDGET;
        const sparkBudget = strikeN > 1 ? frameBudget / Math.min(strikeN, STRIKE_PER_FRAME) : Infinity;
        let strikeLeft = STRIKE_PER_FRAME;

        wordNodes.forEach(n => {
            const {w} = n;
            // 稳态早退：字已经烧完、碎裂播完、弹簧归位之后，这一段每帧算的 30 多个量
            // 与写出的 10 个样式全是常量。直接跳过，CSS 侧一帧都不再碰。
            if (n._settled) return;
            const cache = n._cache || (n._cache = {});
            const setStyle = (el, prop, val, key) => {
                if (!paint || cache[key] === val) return;
                cache[key] = val;
                el.style[prop] = val;
            };
            const setVar = (el, name, val, key) => {
                if (!paint || cache[key] === val) return;
                cache[key] = val;
                el.style.setProperty(name, val);
            };

            const t = (timeSec - w.start) / Math.max(0.001, w.end - w.start);
            const active = t > 0 && t < 1;
            const passed = t >= 1;
            const fresh = t > 0 && (t < 1 || timeSec - w.start < LATE_STRIKE);

            if (fresh && !n.struck && !paused && strikeLeft <= 0) n._queued = true;
            if ((fresh || n._queued) && !n.struck && !paused && strikeLeft > 0) {
                strikeLeft--;
                n._queued = false;
                n.struck = true;
                n.strikeAt = now;
                const sens = clamp(S.rhythm, 0, 1);
                const t3 = 78 - sens * 16, t2 = 42 - sens * 8;
                const wt = w.weight || 0;
                if (w.isFirst || (wt >= t3 + 10)) n.level = 3;
                else if (w.strong || wt >= t2 || w.isLast || fracRand(w.start * 1000, 7) > 0.92 - sens * 0.25) n.level = 2;
                else n.level = 1;
                emitSparks(n, now, sparkBudget);
                const punch = n.level === 3 ? 1 : n.level === 2 ? 0.65 : 0.35;
                n.strain.v += punch * 2.2;
                n.lift.v += punch * 5.0;

                if (w.isFirst && !S.firstToss && !reduceMotion()) {
                    n.strain.x = n.scale * ACTIVE_SCALE * 0.86;
                    n.strain.v = 13;
                }
            }
            if (!active && t <= 0) {
                n.struck = false;
                n._queued = false;
            }

            const sinceStart = timeSec - w.start;

            const noToss = w.isFirst && !S.firstToss;
            const f0 = Math.max(w.start - TOSS_FLIGHT, lineBuiltSec + 0.01);
            const flySpan = w.start - f0;
            const flying = !noToss && !ctx.staticMode && !reduceMotion() && flySpan > 0.06;
            let tossY = 0, tossX = 0, tossRot = 0, born = true;
            if (flying) {
                // 建行太晚时窗口被压缩：出手深度与越顶高度同时按比例缩短，
                // 否则 0.1s 内要走完两百多像素，就成了一道残影。
                const k = clamp(flySpan / TOSS_FLIGHT, 0.42, 1);
                const fs = n.fontPx || 60;
                const tv = n.tv || {d: 1, a: 1, x: 0, rot: 0};
                const D = fs * TOSS_DEPTH * k * tv.d;
                const A = fs * TOSS_APEX * k * tv.a;
                const r = Math.sqrt(1 + D / A);
                const uA = r / (1 + r);
                const u = clamp((timeSec - f0) / flySpan, 0, 1);
                const q = (u - uA) / (1 - uA);
                tossY = -A + A * q * q;
                tossX = tv.x * fs * 0.42 * (1 - u);
                tossRot = tv.rot * (1 - u) * (1 - u);
                born = timeSec >= f0;
            }
            n.tossY = tossY;

            // 出手之前这个字不该被看见：换行时整行 DOM 是一次建出来的，后面的字常常要等
            // 好几秒才轮到，旧版本就让它们先在终点位置上待着，等抛掷窗口一到再瞬移下去——
            // 这也是「原地蹦一下」的来源之一。用 visibility 而非 display，行宽高保持稳定。
            if (paint) {
                const vis = born ? 'visible' : 'hidden';
                if (cache.vis !== vis) {
                    cache.vis = vis;
                    n.holder.style.visibility = vis;
                }
            }

            const baseScale = n.scale;

            const airborne = flying && sinceStart < 0;
            const targetScale = (active || airborne) ? baseScale * ACTIVE_SCALE : passed ? baseScale : 0.5;
            // 新建的节点（含换行后重建）弹簧从 0 起步，会在开唱那一帧先缩到 0.5 再涨回来。
            // 首帧直接对齐到当前目标值，之后才交给弹簧。
            if (!n.strainInit) {
                n.strainInit = true;
                n.strain.x = targetScale;
                n.strain.v = 0;
            }
            if (airborne && !n.riseSeeded) {
                n.strain.x = baseScale * ACTIVE_SCALE * 0.88;
                n.strain.v = 0;
                n.riseSeeded = true;
            } else if (!airborne) {
                n.riseSeeded = false;
            }
            stepSpring(n.strain, targetScale, dt);
            stepSpring(n.lift, active ? -2 : 0, dt);
            const liftScale = Math.max(0.5, n.strain.x);
            if (paint) {
                n.holder.style.transform = `translate3d(${(w.x + tossX).toFixed(2)}px,${(w.y + n.lift.x + (n.tossY || 0)).toFixed(2)}px,0) scale(${liftScale.toFixed(4)}) rotate(${(w.rotate + tossRot).toFixed(2)}deg)`;
            }

            const since = n.strikeAt ? now - n.strikeAt : -1e9;
            const faceRise = n.level === 1 ? 0.09 : n.level === 2 ? 0.16 : 0.26;
            const faceAge = since / 1000;
            const life = 2.0 / coolK;
            let specPos = 0, specBright = 1, specContrast = 1;
            if (since >= 0 && since < 260) {
                const su = since / 260;
                specPos = lerp(-140, 140, su);
                const pulse = Math.pow(1 - su, 2);
                specBright = 1 + pulse * (n.level === 3 ? 0.85 : n.level === 2 ? 0.55 : 0.3);
                specContrast = 1 + pulse * 0.35;
            }
            const sinceEnd = timeSec * 1000 - w.end * 1000;
            const rustU = passed && n.strikeAt ? clamp((sinceEnd - curDecay.hold) / Math.max(1, curDecay.fall), 0, 1) : 0;

            const faceForged = faceAge < 0 ? 0.55 : 0.55 + clamp(faceAge / faceRise, 0, 1) * 0.45;
            const face = faceForged - rustU * RUST_FACE_DARKEN;
            const rustBurned = faceAge < 0 ? 0.95 : 0.95 * (1 - clamp(faceAge / faceRise, 0, 1));
            const rustOpacity = Math.max(rustBurned, rustU * RUST_MAX);
            let edge = 0, heat = 0, glow = 0, ghost1 = 0, ghost2 = 0;
            let edgeColor = '#4A1F12';
            let heatColor = palette.hot;
            if (faceAge >= 0) {
                const coolU = clamp(faceAge / life, 0, 1);
                edge = coolU > 0.17 ? clamp((coolU - 0.17) * 0.5, 0, 0.28) : 0;
                edge = Math.max(edge, rustU * 0.5);
                let idx = coolU * 6;
                if (n.level === 1 || S.reduce) idx = Math.max(3, idx);
                heatColor = lut[clamp(Math.floor(idx / 6 * 255), 0, 255)];
                heat = Math.pow(1 - coolU, 1.35) * (n.level === 1 ? 0.34 : n.level === 3 ? 0.92 : 0.72) * S.peak;
                glow = heat * S.glow;
                if (since >= 0 && since < 90) {
                    const f = 1 - since / 90;

                    const core = since < 45 ? Math.pow(1 - since / 45, 1.4) : 0;
                    const boost = (n.level === 1 ? 0.6 : 1) * (0.7 + f * 0.9);
                    heat *= boost;
                    glow *= boost;
                    if (!S.reduce && n.level > 1) {
                        const flashIdx = since < 45 ? 0 : clamp((since - 45) / 45 * 4.8, 0, 4.8);
                        heatColor = lut[clamp(Math.floor(flashIdx / 6 * 255), 0, 255)];
                        if (core > 0) heatColor = palette.peak;
                        glow *= (1.15 + f * 0.65 + core * 0.8) * S.peak;
                        edgeColor = palette.red;
                        edge = Math.max(edge, f * 0.6 + core * 0.25);
                    }
                }
                const gh = Math.pow(1 - clamp(since / 56, 0, 1), 2);
                ghost1 = n.level >= 2 ? gh * 0.55 : 0;
                ghost2 = n.level === 3 ? gh * 0.42 : 0;
                const smear = gh * (n.level === 3 ? 5 : 3);
                if (paint) {
                    n.ghost.style.transform = `translate3d(${(-2 - smear).toFixed(2)}px,${(1 + smear * 0.4).toFixed(2)}px,0)`;
                    n.ghost2.style.transform = `translate3d(${(2 + smear).toFixed(2)}px,${(-1 - smear * 0.4).toFixed(2)}px,0)`;
                }
                if (rustU > 0) {
                    heatColor = lut[clamp(Math.floor((4.2 + rustU * 1.6) / 6 * 255), 0, 255)];
                    heat = Math.max(heat * (1 - rustU), rustU * 0.20 * S.peak);
                    glow = glow * (1 - rustU);
                    ghost1 = 0;
                    ghost2 = 0;
                }
            } else if (faceAge > -0.15) {
                const p = clamp(-faceAge / 0.15, 0, 1);
                heatColor = lut[clamp(Math.floor((3 + p * 3) / 6 * 255), 0, 255)];
                heat = p * 0.22;
                glow = heat * 0.5;
            }

            const shakeMag = Math.abs(shakeSpring.x) + Math.abs(shakeSpring.y);
            let highlightOffset = 0;
            if (shakeMag > 1.5) {
                const phase = (w.start * 113) % 200 - 100;
                highlightOffset = shakeSpring.x * 0.5 + phase * Math.min(1, shakeMag / 15);
            }

            setVar(n.holder, '--heatColor', heatColor, 'hc');
            setStyle(n.face, 'opacity', q2(face), 'fo');
            if (rustU > 0) {
                specPos = 0;
                specBright = 1;
                specContrast = 1;
            }
            const bgPos = `0 0, 0 0, ${Math.round((specPos + highlightOffset) / 6) * 6}px 0, 0 0`;
            const filterVal = `drop-shadow(0 1px 0 rgba(0,0,0,.85)) brightness(${q2(specBright)}) contrast(${q2(specContrast)})`;
            setStyle(n.face, 'backgroundPosition', bgPos, 'bg');
            setStyle(n.face, 'filter', filterVal, 'ft');
            setStyle(n.rust, 'opacity', q2(rustOpacity), 'ro');
            setStyle(n.edge, 'opacity', q2(edge), 'eo');
            setStyle(n.edge, 'color', edgeColor, 'ec');
            setStyle(n.ghost, 'opacity', q2(ghost1), 'g1');
            setStyle(n.ghost2, 'opacity', q2(ghost2), 'g2');
            setStyle(n.heat, 'color', heatColor, 'hec');
            setStyle(n.heat, 'opacity', q2(clamp(heat, 0, 1)), 'heo');
            setStyle(n.glow, 'opacity', q2(clamp(glow, 0, 1)), 'go');

            if (passed && n.strikeAt && !ctx.staticMode) applyWordFall(n, sinceEnd, now, paint);

            // 火烧完 + 碎裂播完 + 弹簧归位 → 打稳态标记，之后整帧跳过这个字
            if (paint && passed && !n._queued && sinceEnd > curDecay.head + curDecay.tail + 40
                && shakeMag <= 1.5
                && Math.abs(n.strain.x - baseScale) < 0.01 && Math.abs(n.strain.v) < 0.2
                && Math.abs(n.lift.x) < 0.02 && Math.abs(n.lift.v) < 0.2) {
                n._settled = true;
            }
        });
    }

    function updateVignette() {
        if (surfaceInfo().transparent) {
            vignette.style.background = 'none';
            vignette.style.transform = 'none';
            return;
        }
        const v = S.vig;
        vignette.style.background = `radial-gradient(ellipse ${85 - v * 25}% ${65 - v * 18}% at 50% 46%, transparent ${55 + v * 10}%, rgba(8,7,6,${(0.35 + v * 0.5).toFixed(2)}) 100%)`;
        vignette.style.transform = `scale(${1 + v * 0.012})`;
    }

    updateVignette();

    const readT = () => {
        const pick = (src) => {
            if (!src || typeof src.get !== 'function') return null;
            const v = src.get();
            return (typeof v === 'number' && isFinite(v)) ? v : null;
        };
        const a = pick(ctx.lyricTime);
        return a != null ? a : pick(ctx.currentTime);
    };
    lyricTime = readT() ?? 0;

    const onTimeTick = (t) => {
        if (disposed) return;
        if (typeof t === 'number' && isFinite(t)) lyricTime = t;
        if (ctx.staticMode) return;
        if (ctx.isPaused && ctx.isPaused()) return;
        const idx = resolveLineIndex();
        if (idx !== pendingLineIndex) requestLineSwitch(idx);
    };

    const subscribeTime = () => {
        const bind = (src) => {
            if (!src || typeof src.on !== 'function') return null;
            try {
                const off = src.on('change', () => onTimeTick(readT()));
                return typeof off === 'function' ? off : () => {
                };
            } catch (e) {
                return null;
            }
        };
        if (typeof ctx.onLyricTime === 'function') {
            const off = ctx.onLyricTime(onTimeTick);
            return typeof off === 'function' ? off : () => {
            };
        }
        return bind(ctx.lyricTime) || bind(ctx.currentTime) || (() => {
        });
    };
    const offTime = subscribeTime();

    // 宿主换行时也会回调 onChange，而此时这一行往往已经渲染好了（我们提前 switchLead 抢跑）。
    // 无脑重建会让整行 DOM 在建好的那一刻被推倒重来：多一次全量重排，还会把抛掷弹簧、
    // 击打状态、碎裂层全部重置——正是「每句开头顿一下」的来源之一。只在真正影响排版/配色的
    // 输入变化时才重建。
    const repaintStatic = () => {
        readSettings();
        themeForFont = ctx.getTheme ? ctx.getTheme() : {};
        const nextStack = hostFontStack(themeForFont);
        const nextWeight = hostFontWeight(themeForFont, 700);
        const sig = paintSigOf(nextStack, nextWeight);
        if (sig === paintSig) return;
        paintSig = sig;
        clearDecay();
        fontStack = nextStack;
        fontWeight = nextWeight;
        stage.style.fontFamily = fontStack;
        _lastStageFilter = '';
        stage.style.filter = '';
        updateVignette();
        layoutCache.clear();
        applyLift();
        renderedLineIndex = -2;
        buildCurrent(false);
        const now = performance.now();
        syncLateLine(pausedAt || now);
        paintLyric(lyricTime, now, 0.016);
        staticPainted = -999;
    };
    const onChangeFn = () => {
        if (disposed) return;
        const idx = resolveLineIndex();
        if (idx !== pendingLineIndex) requestLineSwitch(idx);
        else if (!finishing) repaintStatic();
    };
    const offChange = ctx.onChange ? ctx.onChange(onChangeFn)
        : (ctx.subscribe ? ctx.subscribe(onChangeFn) : () => {
        });

    const offResize = ctx.onResize ? ctx.onResize(() => {
        if (!disposed) resize(false);
    }) : () => {
    };

    function paintStaticFrame(now) {
        staticPainted = ctx.staticLineIndex;
        renderedLineIndex = -2;
        buildCurrent(false);
        const li = ctx.staticLineIndex;
        const t = (li != null && li >= 0 && ctx.lines[li]) ? ctx.lines[li].startTime + 0.3 : 0;
        wordNodes.forEach(n => {
            n.struck = true;
            n.strikeAt = now - 150;
            n.level = n.w.isFirst ? 3 : 2;
        });
        paintLyric(t, now, 0.016);
    }

    const frameFn = () => {
        if (disposed) return;
        const now = performance.now();
        const dt = Math.min(0.05, Math.max(0.001, (now - lastFrame) / 1000));
        lastFrame = now;

        if (ctx.staticMode) {
            if (staticPainted !== ctx.staticLineIndex) paintStaticFrame(now);
            return;
        }

        if (ctx.isPaused && ctx.isPaused()) {
            if (!lastPaused) {
                lastPaused = true;
                pausedAt = now;

                shakeSpring.x = shakeSpring.y = shakeSpring.vx = shakeSpring.vy = 0;
                stage.style.transform = 'translate3d(0,0,0)';
                _lastShake = 'translate3d(0,0,0)';
            }
            return;
        }
        if (lastPaused) {
            const pauseDur = now - pausedAt;
            if (pauseDur > 0) {
                for (const sh of shocks) sh.at += pauseDur;
                if (groundShockAt) groundShockAt += pauseDur;

                if (finishing) {
                    finishStart += pauseDur;

                    if (switchHardAt) switchHardAt += pauseDur;
                }
            }
        }
        lastPaused = false;
        pausedAt = 0;

        const tv = readT();
        if (tv != null) lyricTime = tv;
        const idx = resolveLineIndex();
        if (idx !== pendingLineIndex) requestLineSwitch(idx);
        tryLineSwitch(now);
        if (!ctx.staticMode && currentLayout && idx >= 0) {
            const end = ctx.lines[idx] ? ctx.lines[idx].endTime : Infinity;
            if (end - lyricTime < 1.2 && end - lyricTime > 0.18) getLayout(ctx.lines[idx + 1] || ctx.lines[idx], idx + 1);
        }
        stepRowEntries(dt);
        paintLyric(ctx.staticMode
            ? (ctx.staticLineIndex != null ? ctx.lines[ctx.staticLineIndex] ? ctx.lines[ctx.staticLineIndex].startTime + 0.2 : 0 : lyricTime)
            : paintTimeFor(now), now, dt);
        drawFx(now, dt);
    };

    let rafId = 0, frameAlive = true, offFrame;
    if (typeof ctx.onFrame === 'function') {
        offFrame = ctx.onFrame(frameFn) || (() => {
        });
    } else {
        const rafLoop = () => {
            if (!frameAlive) return;
            frameFn();
            rafId = requestAnimationFrame(rafLoop);
        };
        rafId = requestAnimationFrame(rafLoop);
        offFrame = () => {
            frameAlive = false;
            if (rafId) cancelAnimationFrame(rafId);
        };
    }

    resize(true);
    lastIndexSeen = resolveLineIndex();
    pendingLineIndex = lastIndexSeen;
    finishing = false;
    buildCurrent();
    // 第一句尚未来到时先把槽位建好：把 100ms 级的构建与首次布局留在挂载，
    // 而不是压在第一句出现的那一帧（片头「卡一下」的主要来源）。
    if (!ctx.staticMode && renderedLineIndex < 0 && ctx.lines && ctx.lines.length) {
        const firstLayout = getLayout(ctx.lines[0], 0);
        if (firstLayout) {
            renderLayout(firstLayout, currentBox, false);
            renderedLineIndex = -2;
            currentBox.style.visibility = 'hidden';
        }
    }
    paintLyric(lyricTime, performance.now(), 0.016);

    if (ctx.staticMode) paintStaticFrame(performance.now());

    if (typeof document !== 'undefined' && document.fonts && document.fonts.ready) {
        document.fonts.ready.then(() => {
            if (disposed) return;
            // 字体真正加载完成后字宽会变，重建一遍并按新几何复核字号
            renderedLineIndex = -2;
            const now = performance.now();
            buildCurrent(false);

            syncLateLine(pausedAt || now);
            paintLyric(paintTimeFor(now), now, 0.016);
            staticPainted = -999;
        }).catch(() => {
        });
    }

    return () => {
        disposed = true;
        clearDecay();
        offTime && offTime();
        offChange && offChange();
        offResize && offResize();
        offFrame && offFrame();
        if (bloomCanvas) {
            bloomCanvas.width = 0;
            bloomCanvas.height = 0;
            bloomCtx = null;
        }
        container.replaceChildren();

        container.style.position = '';
        container.style.inset = '';
        container.style.overflow = '';
    };
}

export default function activate(folium) {
    folium.registries.visualizers.register({
        id: 'iron-time',
        label: {'zh-CN': 'IronTime', en: 'IronTime'},
        order: 430,
        settings: SETTINGS,
        hostLayers: {subtitles: false},
        mount: (container, ctx) => mountForge(folium, container, ctx),
    });
}
