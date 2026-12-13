// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/expr.mjs
// Muci 场景表达式语言的浏览器端求值器：颜色（OKLCH）、数学、文本测量、弹簧跟随，
// 以及把 skin 的 `=表达式` 编译成可缓存的函数。

const clamp01 = (value) => Math.min(1, Math.max(0, value));
const finite = (value) => (typeof value === 'number' && Number.isFinite(value) ? value : 0);

// ---------------------------------------------------------------- 颜色

const srgbToLinear = (value) => (value <= 0.04045 ? value / 12.92 : Math.pow((value + 0.055) / 1.055, 2.4));
const linearToSrgb = (value) => (value <= 0.0031308 ? value * 12.92 : 1.055 * Math.pow(value, 1 / 2.4) - 0.055);

const linearSRGBToOKLab = (r, g, b) => {
    const l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
    const m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
    const s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
    return {
        l: 0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s,
        a: 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s,
        b: 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s,
    };
};

const oklabToLinearSRGB = (l, a, b) => {
    const l_ = l + 0.3963377774 * a + 0.2158037573 * b;
    const m_ = l - 0.1055613458 * a - 0.0638541728 * b;
    const s_ = l - 0.0894841775 * a - 1.291485548 * b;
    const L = l_ * l_ * l_;
    const M = m_ * m_ * m_;
    const S = s_ * s_ * s_;
    return {
        r: 4.0767416621 * L - 3.3077115913 * M + 0.2309699292 * S,
        g: -1.2684380046 * L + 2.6097574011 * M - 0.3413193965 * S,
        b: -0.0041960863 * L - 0.7034186147 * M + 1.707614701 * S,
    };
};

/** OKLCH 颜色：lightness 0..1、chroma、hue 0..1（内部单位）、alpha。 */
const makeColor = (lightness, chroma, hue, alpha = 1) => ({
    lightness: clamp01(lightness),
    chroma: Math.max(0, finite(chroma)),
    hue: hue == null || !Number.isFinite(hue) ? null : hue,
    alpha: clamp01(alpha),
});

const colorFromRGB = (r, g, b, alpha = 1) => {
    const lab = linearSRGBToOKLab(srgbToLinear(clamp01(r)), srgbToLinear(clamp01(g)), srgbToLinear(clamp01(b)));
    const chroma = Math.hypot(lab.a, lab.b);
    const hue = chroma > 1e-7 ? Math.atan2(lab.b, lab.a) / (Math.PI * 2) : null;
    return makeColor(lab.l, chroma, hue, alpha);
};

const parseColor = (value) => {
    if (value && typeof value === 'object' && typeof value.lightness === 'number') return value;
    const text = String(value ?? '').trim();
    const hex = /^#([0-9a-f]{3,8})$/i.exec(text);
    if (hex) {
        let digits = hex[1];
        if (digits.length === 3 || digits.length === 4) digits = Array.from(digits).map((d) => d + d).join('');
        if (digits.length === 6 || digits.length === 8) {
            const hasAlpha = digits.length === 8;
            const raw = parseInt(digits, 16);
            const r = ((raw >>> (hasAlpha ? 24 : 16)) & 0xff) / 255;
            const g = ((raw >>> (hasAlpha ? 16 : 8)) & 0xff) / 255;
            const b = ((raw >>> (hasAlpha ? 8 : 0)) & 0xff) / 255;
            const a = hasAlpha ? (raw & 0xff) / 255 : 1;
            return colorFromRGB(r, g, b, a);
        }
    }
    const rgb = /^rgba?\(([^)]+)\)$/i.exec(text);
    if (rgb) {
        const parts = rgb[1].split(/[,\s/]+/).filter(Boolean).map(Number);
        if (parts.length >= 3) return colorFromRGB(parts[0] / 255, parts[1] / 255, parts[2] / 255, parts.length > 3 ? parts[3] : 1);
    }
    return null;
};

/** 把 OKLCH 落到 sRGB；色域外时按 OKLCH 的做法降 chroma。 */
const resolveColor = (color) => {
    const lch = color || makeColor(0, 0, null, 1);
    const hue = lch.hue == null ? 0 : lch.hue * Math.PI * 2;
    let chroma = lch.hue == null ? 0 : lch.chroma;
    const toLinear = (c) => oklabToLinearSRGB(lch.lightness, Math.cos(hue) * c, Math.sin(hue) * c);
    let linear = toLinear(chroma);
    const inside = (v) => v.r >= -1e-5 && v.r <= 1 + 1e-5 && v.g >= -1e-5 && v.g <= 1 + 1e-5 && v.b >= -1e-5 && v.b <= 1 + 1e-5;
    if (!inside(linear) && chroma > 0) {
        let low = 0;
        let high = chroma;
        for (let i = 0; i < 16; i += 1) {
            const mid = (low + high) / 2;
            if (inside(toLinear(mid))) low = mid;
            else high = mid;
        }
        chroma = low;
        linear = toLinear(chroma);
    }
    return {
        r: clamp01(linearToSrgb(clamp01(linear.r))),
        g: clamp01(linearToSrgb(clamp01(linear.g))),
        b: clamp01(linearToSrgb(clamp01(linear.b))),
        a: lch.alpha,
    };
};

export const cssColor = (color, alphaScale = 1) => {
    const rgb = resolveColor(color);
    const alpha = clamp01(rgb.a * alphaScale);
    return `rgba(${Math.round(rgb.r * 255)}, ${Math.round(rgb.g * 255)}, ${Math.round(rgb.b * 255)}, ${alpha.toFixed(4)})`;
};

const mixColor = (a, b, amount) => {
    const t = clamp01(amount);
    const lhs = oklchToLab(a);
    const rhs = oklchToLab(b);
    const l = lhs.l + (rhs.l - lhs.l) * t;
    const aa = lhs.a + (rhs.a - lhs.a) * t;
    const bb = lhs.b + (rhs.b - lhs.b) * t;
    const chroma = Math.hypot(aa, bb);
    const hue = chroma > 0.0005 ? Math.atan2(bb, aa) / (Math.PI * 2) : (a.hue ?? b.hue);
    return makeColor(l, chroma, hue, a.alpha + (b.alpha - a.alpha) * t);
};

const oklchToLab = (color) => {
    const hue = color.hue == null ? 0 : color.hue * Math.PI * 2;
    const chroma = color.hue == null ? 0 : color.chroma;
    return {l: color.lightness, a: Math.cos(hue) * chroma, b: Math.sin(hue) * chroma};
};

const adjustColor = (color, {lightness = 0, chromaScale = 1, hueDegrees = 0}) => makeColor(
    clamp01(color.lightness + lightness),
    Math.max(0, color.chroma * chromaScale),
    color.hue == null ? null : color.hue + hueDegrees / 360,
    color.alpha,
);

export const withLightness = (color, lightness) => makeColor(lightness, color.chroma, color.hue, color.alpha);

export const saturate = (color, scale) => adjustColor(color, {chromaScale: Math.max(0, scale)});

export {makeColor, parseColor, mixColor, adjustColor};

// ---------------------------------------------------------------- 弹簧

/**
 * Muci 的 springTo(t, duration, bounce)：SwiftUI 的 Spring(duration:bounce:) 解析解，从 0 到 1。
 * bounce >= 0 时阻尼比 1 - bounce，bounce < 0 时 1 / (1 + bounce)；自然频率 2π/duration。
 */
export const springValue = (t, duration, bounce) => {
    if (!(t > 0)) return 0;
    const durationSafe = Math.min(10, Math.max(0.05, finite(duration) || 0.5));
    const bounceSafe = Math.min(0.9, Math.max(-0.9, finite(bounce)));
    const omega = (Math.PI * 2) / durationSafe;
    const zeta = bounceSafe >= 0 ? 1 - bounceSafe : 1 / (1 + bounceSafe);
    if (zeta < 1) {
        const omegaD = omega * Math.sqrt(1 - zeta * zeta);
        const decay = Math.exp(-zeta * omega * t);
        return 1 - decay * (Math.cos(omegaD * t) + ((zeta * omega) / omegaD) * Math.sin(omegaD * t));
    }
    if (Math.abs(zeta - 1) < 1e-6) {
        return 1 - Math.exp(-omega * t) * (1 + omega * t);
    }
    const root = Math.sqrt(zeta * zeta - 1);
    const r1 = -omega * (zeta - root);
    const r2 = -omega * (zeta + root);
    const c2 = (1 + r1 / (r2 - r1)) / 1;
    const c1 = 1 - c2;
    return 1 + c1 * Math.exp(r1 * t) + c2 * Math.exp(r2 * t);
};

/** 弹簧的解析推进：从当前 (value, velocity) 追 target，步进 dt 秒。 */
const stepSpring = (state, target, duration, bounce, dt) => {
    const durationSafe = Math.min(10, Math.max(0.05, finite(duration) || 0.5));
    const bounceSafe = Math.min(0.9, Math.max(-0.9, finite(bounce)));
    const omega = (Math.PI * 2) / durationSafe;
    const zeta = bounceSafe >= 0 ? 1 - bounceSafe : 1 / (1 + bounceSafe);
    const delta = state.value - target;
    const velocity = state.velocity;
    if (!(dt > 0)) return state.value;
    if (zeta < 1) {
        const omegaD = omega * Math.sqrt(1 - zeta * zeta);
        const decay = Math.exp(-zeta * omega * dt);
        const cos = Math.cos(omegaD * dt);
        const sin = Math.sin(omegaD * dt);
        const b = (velocity + zeta * omega * delta) / omegaD;
        const nextValue = target + decay * (delta * cos + b * sin);
        const nextVelocity = decay * ((b * omegaD - zeta * omega * delta) * cos - (delta * omegaD + zeta * omega * b) * sin);
        state.value = nextValue;
        state.velocity = nextVelocity;
        return nextValue;
    }
    if (Math.abs(zeta - 1) < 1e-6) {
        const decay = Math.exp(-omega * dt);
        const b = velocity + omega * delta;
        const nextValue = target + decay * (delta + b * dt);
        const nextVelocity = decay * (velocity - omega * b * dt);
        state.value = nextValue;
        state.velocity = nextVelocity;
        return nextValue;
    }
    const root = Math.sqrt(zeta * zeta - 1);
    const r1 = -omega * (zeta - root);
    const r2 = -omega * (zeta + root);
    const c2 = (velocity - r1 * delta) / (r2 - r1);
    const c1 = delta - c2;
    const nextValue = target + c1 * Math.exp(r1 * dt) + c2 * Math.exp(r2 * dt);
    const nextVelocity = r1 * c1 * Math.exp(r1 * dt) + r2 * c2 * Math.exp(r2 * dt);
    state.value = nextValue;
    state.velocity = nextVelocity;
    return nextValue;
};

// ---------------------------------------------------------------- 求值器

/** `random(x)`：与 director.js 相同的 64 位混合，0..<1。 */
const bits = new Float64Array(1);
const words = new BigUint64Array(bits.buffer);
const MASK = (1n << 64n) - 1n;
export const hash01 = (value) => {
    const scaled = finite(value) * 1000;
    bits[0] = Math.sign(scaled) * Math.round(Math.abs(scaled));
    let x = words[0];
    x = ((x ^ (x >> 30n)) * 0xbf58476d1ce4e5b9n) & MASK;
    x = ((x ^ (x >> 27n)) * 0x94d049bb133111ebn) & MASK;
    x ^= x >> 31n;
    return Number(x % 1000000n) / 1000000;
};

const valueNoise = (value) => {
    const i = Math.floor(value);
    const f = value - i;
    const u = f * f * (3 - 2 * f);
    return hash01(i) + (hash01(i + 1) - hash01(i)) * u;
};

const EASINGS = {
    easeIn: (t) => {
        const x = clamp01(t);
        return x * x * x;
    },
    easeOut: (t) => {
        const x = 1 - clamp01(t);
        return 1 - x * x * x;
    },
    easeInOut: (t) => {
        const x = clamp01(t);
        return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
    },
};

/**
 * skin 的 `let` 块：每个作用域一个 bag，表达式按帧缓存；用 Proxy 暴露成 `let.x`。
 */
export class LetBag {
    constructor(runtime, definitions, scope, scopeKey = 'main') {
        this.runtime = runtime;
        this.definitions = definitions;
        this.scope = scope;
        this.scopeKey = scopeKey;
        this.values = new Map();
        this.frame = -1;
        const bag = this;
        this.proxy = new Proxy({}, {
            get(_target, key) {
                return bag.get(String(key));
            },
            has(_target, key) {
                return Object.prototype.hasOwnProperty.call(bag.definitions, key);
            },
        });
    }

    get(key) {
        if (this.frame !== this.runtime.frame) {
            this.values.clear();
            this.frame = this.runtime.frame;
        }
        if (this.values.has(key)) return this.values.get(key);
        const source = this.definitions[key];
        if (typeof source !== 'string') return undefined;
        const compiled = this.runtime.compile(source);
        compiled.id = compiled.id ?? ExpressionRuntime.nextId();
        this.runtime.exprId = compiled.id;
        this.runtime.scopeKey = this.scopeKey;
        const value = this.runtime.evaluate(compiled, this.scope);
        this.values.set(key, value);
        return value;
    }
}

/**
 * 求值器：编译 `=表达式`，提供 Muci 的函数表；follow/spring 的状态挂在实例上，
 * 每帧由宿主推进 dt 并递增 frame，`let` 值按帧缓存。
 */
export class ExpressionRuntime {
    static counter = 0;

    static nextId() {
        ExpressionRuntime.counter += 1;
        return ExpressionRuntime.counter;
    }

    constructor({measureText, textHeight, fonts}) {
        this.measureText = measureText;
        this.textHeight = textHeight;
        this.fonts = fonts || {latin: '', cjk: ''};
        this.follows = new Map();
        this.shared = new Map();
        this.dt = 1 / 60;
        this.frame = 0;
        this.motionSpeed = 1;
        this.duration = 0;
        this.scripts = null;
        this.tokens = {};
        this.compileCache = new Map();
        this.startFrame = () => {
            this.frame += 1;
        };
        this.helpers = this.buildHelpers();
    }

    setDelta(dt) {
        this.dt = Math.min(0.1, Math.max(0.001, finite(dt)));
    }

    /** 解析表达式源码（带 `=` 前缀）为函数，按源码缓存。 */
    compile(source, extraHelpers = null) {
        const key = extraHelpers ? null : source;
        if (key && this.compileCache.has(key)) return this.compileCache.get(key);
        let body = source.startsWith('=') ? source.slice(1) : source;
        const sites = [];
        body = body.replace(/(?<![\w.$])followVelocity\(/g, () => {
            sites.push('v');
            return `__followV(${sites.length - 1}, `;
        });
        body = body.replace(/(?<![\w.$])followShared\(/g, () => {
            sites.push('s');
            return '__followShared(';
        });
        body = body.replace(/(?<![\w.$])follow\(/g, () => {
            sites.push('f');
            return `__follow(${sites.length - 1}, `;
        });
        const fn = new Function('__s', `with (__s) { return (${body}); }`);
        const compiled = {fn, sites, source};
        if (key) this.compileCache.set(key, compiled);
        return compiled;
    }

    /** 直接求值一条表达式（组件里的属性），scopeKey 用来区分 follow 的调用点。 */
    evalSource(source, scope, scopeKey = 'main') {
        if (typeof source !== 'string') return source;
        const compiled = this.compile(source);
        compiled.id = compiled.id ?? ExpressionRuntime.nextId();
        this.exprId = compiled.id;
        this.scopeKey = scopeKey;
        return this.evaluate(compiled, scope);
    }

    /** 在作用域里求值；scope 需带 let、state 等数据。 */
    evaluate(compiled, scope) {
        if (!compiled || typeof compiled.fn !== 'function') return compiled;
        const previous = this.exprId;
        this.exprId = compiled.id;
        try {
            return compiled.fn(scope);
        } catch (error) {
            if (!compiled.warned) {
                compiled.warned = true;
                console.warn('[字潮] 表达式求值失败', compiled.source, error);
            }
            return undefined;
        } finally {
            this.exprId = previous;
        }
    }

    buildHelpers() {
        const runtime = this;
        const number = (value) => finite(typeof value === 'boolean' ? (value ? 1 : 0) : Number(value));
        const text = (value) => (value == null ? '' : String(value));
        const color = (value) => parseColor(value) || makeColor(0, 0, null, 1);

        const followSpec = (curve, ease) => {
            if (curve && typeof curve === 'object' && !Array.isArray(curve)) {
                if (typeof curve.duration === 'number') return {duration: curve.duration, bounce: finite(curve.bounce)};
                if (typeof curve.token === 'string') return runtime.tokens[curve.token] || {duration: 1, bounce: 0};
                return {duration: 1, bounce: 0};
            }
            if (typeof curve === 'string') return runtime.tokens[curve] || {duration: 1, bounce: 0};
            return {duration: 1, bounce: 0};
        };

        const helpers = {
            // 数学
            abs: Math.abs,
            floor: Math.floor,
            ceil: Math.ceil,
            round: (value, step) => (step > 0 ? Math.round(value / step) * step : Math.round(value)),
            sqrt: (value) => Math.sqrt(Math.max(0, value)),
            exp: Math.exp,
            log: (value) => Math.log(Math.max(1e-12, value)),
            log2: (value) => Math.log2(Math.max(1e-12, value)),
            log10: (value) => Math.log10(Math.max(1e-12, value)),
            sin: Math.sin,
            cos: Math.cos,
            tan: Math.tan,
            asin: (value) => Math.asin(Math.min(1, Math.max(-1, value))),
            acos: (value) => Math.acos(Math.min(1, Math.max(-1, value))),
            atan: Math.atan,
            atan2: Math.atan2,
            pow: Math.pow,
            mod: (a, b) => (b === 0 ? 0 : a - b * Math.floor(a / b)),
            step: (edge, value) => (value < edge ? 0 : 1),
            sign: (value) => (value > 0 ? 1 : (value < 0 ? -1 : 0)),
            fract: (value) => value - Math.floor(value),
            deg: (value) => (value * 180) / Math.PI,
            rad: (value) => (value * Math.PI) / 180,
            min: (...args) => Math.min(...args.map(number)),
            max: (...args) => Math.max(...args.map(number)),
            clamp: (value, lo, hi) => Math.min(hi, Math.max(lo, value)),
            smoothstep: (edge0, edge1, value) => {
                const range = edge1 - edge0;
                if (range === 0) return value < edge0 ? 0 : 1;
                const t = clamp01((value - edge0) / range);
                return t * t * (3 - 2 * t);
            },
            remap: (value, inLo, inHi, outLo, outHi, clampIt) => {
                const range = inHi - inLo;
                let t = range === 0 ? 0 : (value - inLo) / range;
                if (clampIt) t = clamp01(t);
                return outLo + (outHi - outLo) * t;
            },
            backOut: (value, overshoot) => {
                const t = clamp01(value) - 1;
                const s = overshoot == null ? 1.70158 : overshoot;
                return 1 + (s + 1) * t * t * t + s * t * t;
            },
            ...EASINGS,
            random: (value) => hash01(value),
            noise: (value) => valueNoise(value),
            mix: (a, b, t) => {
                if ((a && typeof a === 'object' && a.lightness != null) || (b && typeof b === 'object' && b.lightness != null)) {
                    return mixColor(color(a), color(b), number(t));
                }
                const av = number(a);
                const bv = number(b);
                return av + (bv - av) * number(t);
            },
            lerp: undefined,
            // 时间
            spin: (rpm, phase) => ((runtime.time * number(rpm) * 6 + number(phase)) % 360),
            oscillate: (period, phase) => 0.5 + 0.5 * Math.sin((runtime.time / Math.max(0.001, number(period)) + number(phase)) * Math.PI * 2),
            pulse: (period) => (runtime.time / Math.max(0.001, number(period))) % 1,
            spring: (token, t, third) => {
                if (typeof token === 'number') {
                    const freq = Math.max(0.01, number(t));
                    const damping = third == null ? 6 : Math.max(0, number(third));
                    return Math.exp(-damping * Math.max(0, token)) * Math.cos(2 * Math.PI * freq * Math.max(0, token));
                }
                const spec = followSpec(token, null);
                return springValue(t, spec.duration, spec.bounce);
            },
            springTo: (t, duration, bounce) => (number(t) > 0 ? springValue(number(t), number(duration), number(bounce)) : 0),
            // 颜色
            rgb: (r, g, b, a) => colorFromRGB(r, g, b, a == null ? 1 : a),
            rgba: (r, g, b, a) => colorFromRGB(r, g, b, a == null ? 1 : a),
            oklch: (l, c, h, a) => makeColor(l, c, (number(h) / 360), a == null ? 1 : a),
            hex: (value) => color(text(value)),
            alpha: (value, a) => {
                const c = color(value);
                return {...c, alpha: clamp01(number(a))};
            },
            opacity: (value, a) => {
                const c = color(value);
                return {...c, alpha: clamp01(c.alpha * number(a))};
            },
            lighten: (value, delta) => adjustColor(color(value), {lightness: number(delta)}),
            darken: (value, delta) => adjustColor(color(value), {lightness: -number(delta)}),
            saturate: (value, scale) => adjustColor(color(value), {chromaScale: Math.max(0, number(scale))}),
            desaturate: (value, amount) => adjustColor(color(value), {chromaScale: Math.max(0, 1 - number(amount))}),
            rotateHue: (value, degrees) => adjustColor(color(value), {hueDegrees: number(degrees)}),
            withLightness: (value, lightness) => {
                const c = color(value);
                return makeColor(lightness, c.chroma, c.hue, c.alpha);
            },
            withChroma: (value, chroma) => {
                const c = color(value);
                return makeColor(c.lightness, Math.max(0, number(chroma)), c.hue, c.alpha);
            },
            lightness: (value) => color(value).lightness,
            chroma: (value) => color(value).chroma,
            hue: (value) => (color(value).hue == null ? 0 : color(value).hue * 360),
            // 文本与列表
            upper: (value) => text(value).toUpperCase(),
            lower: (value) => text(value).toLowerCase(),
            trim: (value) => text(value).trim(),
            str: (value) => text(value),
            concat: (...args) => args.map(text).join(''),
            format: (value, digits) => number(value).toFixed(Math.min(6, Math.max(0, Math.round(number(digits))))),
            replace: (value, from, to) => text(value).split(text(from)).join(text(to)),
            substring: (value, start, length) => {
                const chars = Array.from(text(value));
                const from = Math.min(chars.length, Math.max(0, Math.round(number(start))));
                const count = length == null ? chars.length - from : Math.max(0, Math.round(number(length)));
                return chars.slice(from, from + count).join('');
            },
            contains: (value, needle) => text(value).includes(text(needle)),
            split: (value, separator) => text(value).split(text(separator)),
            join: (list, separator) => (Array.isArray(list) ? list.map(text).join(text(separator)) : ''),
            count: (value) => {
                if (Array.isArray(value)) return value.length;
                if (value && typeof value === 'object') return Object.keys(value).length;
                return Array.from(text(value)).length;
            },
            length: undefined,
            at: (list, index) => (Array.isArray(list) ? list[Math.round(number(index))] : undefined),
            first: (list) => (Array.isArray(list) ? list[0] : undefined),
            last: (list) => (Array.isArray(list) ? list[list.length - 1] : undefined),
            slice: (list, start, count) => {
                const items = Array.isArray(list) ? list : [];
                const from = Math.min(items.length, Math.max(0, Math.round(number(start))));
                const end = count == null ? items.length : Math.min(items.length, from + Math.max(0, Math.round(number(count))));
                return items.slice(from, end);
            },
            reverse: (list) => (Array.isArray(list) ? [...list].reverse() : []),
            range: (a, b, step) => {
                const start = b == null ? 0 : number(a);
                const end = b == null ? number(a) : number(b);
                const by = step == null ? 1 : number(step);
                const out = [];
                if (!by) return out;
                for (let value = start; (by > 0 ? value < end : value > end) && out.length < 1024; value += by) out.push(value);
                return out;
            },
            sum: (list) => (Array.isArray(list) ? list.reduce((total, item) => total + number(item), 0) : 0),
            average: (list) => (Array.isArray(list) && list.length ? list.reduce((total, item) => total + number(item), 0) / list.length : 0),
            maxOf: (list) => (Array.isArray(list) ? Math.max(...list.map(number)) : 0),
            minOf: (list) => (Array.isArray(list) ? Math.min(...list.map(number)) : 0),
            indexOf: (list, value) => (Array.isArray(list) ? list.findIndex((item) => item === value) : -1),
            keys: (record) => (record && typeof record === 'object' ? Object.keys(record).sort() : []),
            pluck: (list, key) => (Array.isArray(list) ? list.map((item) => (item == null ? undefined : item[key])) : []),
            argmax: (list) => {
                if (!Array.isArray(list) || !list.length) return -1;
                let best = 0;
                list.forEach((item, index) => {
                    if (number(item) > number(list[best])) best = index;
                });
                return best;
            },
            argmin: (list) => {
                if (!Array.isArray(list) || !list.length) return -1;
                let best = 0;
                list.forEach((item, index) => {
                    if (number(item) < number(list[best])) best = index;
                });
                return best;
            },
            cumsum: (list) => {
                let total = 0;
                return (Array.isArray(list) ? list : []).map((item) => {
                    total += number(item);
                    return total;
                });
            },
            offsets: (list, gap) => {
                let total = 0;
                return (Array.isArray(list) ? list : []).map((item) => {
                    const at = total;
                    total += number(item) + (gap == null ? 0 : number(gap));
                    return at;
                });
            },
            addEach: (list, value) => (Array.isArray(list) ? list.map((item, index) => number(item) + (Array.isArray(value) ? number(value[index]) : number(value))) : []),
            mulEach: (list, value) => (Array.isArray(list) ? list.map((item, index) => number(item) * (Array.isArray(value) ? number(value[index]) : number(value))) : []),
            // 逻辑
            if: (condition, a, b) => (condition ? a : b),
            isNull: (value) => value == null,
            default: (value, fallback) => (value == null ? fallback : value),
            has: () => false,
            // 测量
            measureText: (value, size, weight, font) => runtime.measureText(text(value), number(size), text(weight), text(font)),
            textHeight: (value, size, width, weight, font, lineSpacing, lineLimit) => runtime.textHeight(
                text(value), number(size), number(width), text(weight), text(font), lineSpacing == null ? 0 : number(lineSpacing), lineLimit == null ? 0 : number(lineLimit),
            ),
            measureEach: (list, size, weight, font) => (Array.isArray(list) ? list : []).map((item) => runtime.measureText(
                item && typeof item === 'object' ? text(item.text) : text(item), number(size), text(weight), text(font),
            )),
            // 视口单位
            vw: (value) => (number(value) / 100) * (runtime.viewport ? runtime.viewport.width : 0),
            vh: (value) => (number(value) / 100) * (runtime.viewport ? runtime.viewport.height : 0),
            vmin: (value) => (number(value) / 100) * (runtime.viewport ? runtime.viewport.min : 0),
            vmax: (value) => (number(value) / 100) * (runtime.viewport ? runtime.viewport.max : 0),
            // 脚本
            script: (name, ...args) => (runtime.scripts ? runtime.scripts(name, args) : null),
            lyricProgress: (index) => (runtime.lyricProgress ? runtime.lyricProgress(Math.round(number(index))) : 0),
            lyricAt: (index) => (runtime.lyricLineAt ? runtime.lyricLineAt(Math.round(number(index))) : null),
            lyricLine: (offset) => (runtime.lyricLine ? runtime.lyricLine(Math.round(number(offset))) : null),
            // 弹簧跟随
            __follow: (site, target, curve, ease) => {
                const spec = followSpec(curve, ease);
                const key = `${runtime.scopeKey}|${runtime.exprId}|${site}`;
                let state = runtime.follows.get(key);
                if (!state) {
                    state = {value: number(target), velocity: 0};
                    runtime.follows.set(key, state);
                    return state.value;
                }
                return stepSpring(state, number(target), spec.duration, spec.bounce, runtime.dt);
            },
            __followShared: (name, target, tokenName) => {
                const spec = followSpec(tokenName, null);
                const key = `shared|${text(name)}`;
                let state = runtime.shared.get(key);
                if (!state) {
                    state = {value: number(target), velocity: 0};
                    runtime.shared.set(key, state);
                    return state.value;
                }
                return stepSpring(state, number(target), spec.duration, spec.bounce, runtime.dt);
            },
            __followV: (site) => {
                const key = `${runtime.scopeKey}|${runtime.exprId}|${site}`;
                const state = runtime.follows.get(key);
                return state ? state.velocity : 0;
            },
        };
        helpers.lerp = helpers.mix;
        helpers.length = helpers.count;
        return helpers;
    }
}
