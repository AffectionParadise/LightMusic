/**
 * VisualizerBase.js
 * 歌词视觉渲染器基类 (Visualizer Base Class)
 * 提供标准化生命周期接口与通用工具函数
 */
class VisualizerBase {
    /**
     * @param {HTMLElement} container 挂载容器
     * @param {Object} [options] 配置项
     */
    constructor(container, options = {}) {
        this.container = container || null;
        this.options = options;
        this.viewContainer = null;
        this.lines = [];
        this.activeLineIndex = -1;
        this.aiData = {};
        this.settings = {};
        this.themeColor = '#E8BE6A';
        this.isRunning = false;
        this.rafId = null;
    }

    /**
     * 初始化 DOM 结构
     * @param {HTMLElement} [container]
     */
    init(container) {
        if (container) this.container = container;
        if (!this.container) return this;

        // 创建或复用根视口
        let view = this.container.querySelector(`.visualizer-stage-${this.getModeId()}`);
        if (!view) {
            view = document.createElement('div');
            view.className = `visualizer-stage visualizer-stage-${this.getModeId()}`;
            this.container.appendChild(view);
        }
        this.viewContainer = view;
        this.viewContainer.innerHTML = '';
        this.viewContainer.style.display = 'block';

        this.onInit();
        this.handleResize();

        return this;
    }

    /**
     * 模式唯一标识 (子类必须实现)
     * @returns {string}
     */
    getModeId() {
        return 'base';
    }

    /**
     * 子类自定义初始化生命周期
     */
    onInit() {
    }

    /**
     * 装载歌词与情绪数据
     * @param {Array} lines 标准歌词行数组
     * @param {Object} [aiData] AI 情绪分析数据
     */
    setLyrics(lines = [], aiData = {}) {
        this.lines = Array.isArray(lines) ? lines : [];
        this.aiData = aiData || {};
        this.activeLineIndex = -1;
        this.themeColor = aiData.accent_color || this.settings.themeColor || '#E8BE6A';
        /* ★ RTL 检测（阿拉伯/希伯来语系歌词）：容器挂 vis-rtl 类，由 CSS 把各视图
           版心 direction 翻为 rtl——逐字点亮元素按字符串序创建，bidi 重排后视觉上
           自然「从右往左」点亮，无需改各视图的高亮推进逻辑（PV 同款思路）。
           检测范围与 PVRendering 的 pv-is-rtl 一致。 */
        this.isRtlLyrics = this.lines.some(l =>
            /[\u0590-\u05ff\u0600-\u06ff\u0750-\u077f\u08a0-\u08ff\ufb1d-\ufbff\ufb50-\ufdff\ufe70-\ufeff]/.test(
                String(l.original || l.text || '')));
        if (this.viewContainer) {
            this.viewContainer.classList.toggle('vis-rtl', this.isRtlLyrics);
        }
        this.onLyricsLoaded();
    }

    /**
     * 子类歌词装载完成回调
     */
    onLyricsLoaded() {
    }

    /**
     * 逐帧时钟推进
     * @param {number} currentTimeSec 当前播放秒数
     */
    update(currentTimeSec = 0) {
        if (!this.lines || this.lines.length === 0) return;
        const timeMs = currentTimeSec * 1000;

        // 二分或线性查找当前歌词行
        let activeIdx = -1;
        for (let i = 0; i < this.lines.length; i++) {
            const line = this.lines[i];
            const start = line.start !== undefined ? line.start : line.time || 0;
            const end = line.end !== undefined ? line.end : (start + (line.duration || 5000));
            if (timeMs >= start && timeMs < end) {
                activeIdx = i;
                break;
            }
            if (timeMs >= start) {
                activeIdx = i;
            }
        }
        if (activeIdx === -1 && this.lines.length > 0 && timeMs >= (this.lines[0].start || 0)) {
            activeIdx = 0;
        }

        const changed = activeIdx !== this.activeLineIndex;
        if (changed && activeIdx >= 0) {
            this.activeLineIndex = activeIdx;
            this.onLineChange(activeIdx, this.lines[activeIdx]);
        }

        this.onUpdate(timeMs, currentTimeSec, activeIdx);
    }

    /**
     * 歌词行切换回调
     * @param {number} lineIndex
     * @param {Object} lineData
     */
    onLineChange(lineIndex, lineData) {
    }

    /**
     * 逐帧更新回调 (子类实现)
     * @param {number} timeMs
     * @param {number} timeSec
     * @param {number} activeIndex
     */
    onUpdate(timeMs, timeSec, activeIndex) {
    }

    /**
     * 启动动画循环
     */
    start() {
        this.isRunning = true;
    }

    /**
     * 暂停动画循环
     */
    stop() {
        this.isRunning = false;
        if (this.rafId) {
            cancelAnimationFrame(this.rafId);
            this.rafId = null;
        }
    }

    /**
     * 应用外观参数
     * @param {Object} settings
     */
    applySettings(settings = {}) {
        this.settings = Object.assign({}, this.settings, settings);
        if (this.viewContainer) {
            if (settings.themeColor) {
                this.themeColor = settings.themeColor;
                this.viewContainer.style.setProperty('--vis-theme-color', settings.themeColor);
            }
            if (settings.highlightColor) {
                this.viewContainer.style.setProperty('--vis-highlight-color', settings.highlightColor);
            }
            if (settings.fontSize) {
                this.viewContainer.style.setProperty('--vis-font-size', `${settings.fontSize}px`);
            }
            if (settings.fontFamily !== undefined) {
                const fk = settings.fontFamily;
                if (!fk || fk === 'default' || fk === 'inherit') {
                    this.viewContainer.style.removeProperty('--vis-font-family');
                } else {
                    const resolved = (typeof window !== 'undefined' && typeof window.resolveFontFamily === 'function')
                        ? window.resolveFontFamily(fk)
                        : fk;
                    this.viewContainer.style.setProperty('--vis-font-family', resolved);
                }
            }
            if (settings.emotionGlow !== undefined) {
                this.viewContainer.style.setProperty('--emotion-glow', `${parseFloat(settings.emotionGlow) || 10}px`);
            }
        }
        this.onApplySettings(settings);
    }

    /**
     * 子类自定义参数应用
     */
    onApplySettings(settings) {
    }

    /**
     * 视口尺寸变化响应
     */
    handleResize() {
        if (!this.viewContainer) return;
        const rect = this.viewContainer.getBoundingClientRect();
        this.width = rect.width || window.innerWidth || 800;
        this.height = rect.height || window.innerHeight || 600;
        this.onResize(this.width, this.height);
    }

    onResize(width, height) {
    }

    /**
     * 销毁与资源释放（含强制回收所有子 Canvas 与 WebGL 上下文，避免 ANGLE D3D11 GPU 进程残留数百 MB 显存/内存）
     */
    destroy() {
        this.stop();
        if (this.viewContainer) {
            try {
                const canvases = typeof this.viewContainer.querySelectorAll === 'function'
                    ? this.viewContainer.querySelectorAll('canvas')
                    : [];
                for (let i = 0; i < canvases.length; i++) {
                    const c = canvases[i];
                    if (!c) continue;
                    try {
                        const gl = c.getContext && (c.getContext('webgl2') || c.getContext('webgl'));
                        if (gl && typeof gl.getExtension === 'function') {
                            const ext = gl.getExtension('WEBGL_lose_context');
                            if (ext && typeof ext.loseContext === 'function') ext.loseContext();
                        }
                    } catch (_e) { /* 非 WebGL 画布忽略 */
                    }
                    c.width = 0;
                    c.height = 0;
                }
            } catch (_e) { /* 兜底忽略 */
            }
            if (this.viewContainer.parentNode) {
                this.viewContainer.parentNode.removeChild(this.viewContainer);
            }
        }
        this.viewContainer = null;
        this.lines = [];
    }
}

/**
 * lyricSceneGrouper.js — 歌词「分句/分组器」（对齐 参考实现 sonnetProgram 的段落/镜头划分）
 *
 * 哪几句可以"在一起"，由 4 条规则决定：
 * 1. 时间间隙：行间间隙 ≥ 自适应阈值（中位数×2.5，钳制 1.25~3.5s）→ 新段落
 * 2. 段落标记：歌词自带的段落标记（(Chorus)/(副歌)/(主歌)/(间奏)... 或 flag 字段）变化 → 新段落
 * 3. 超大段落：> 6 行 或 总时长 > 18s → 在行间间隙最大处拆开
 * 4. 段内镜组：≤ maxLines 行 且 组内跨度 ≤ maxSpanSec → 同一镜/场景（上游参考项目 ≤4 行 ≤6s）
 * 段落类型 classify：chorus / break / outro / breath / lift / verse，供上层排版微调节奏。
 */

/** @type {(v:number, lo:number, hi:number) => number} */
const clampVal = (v, lo, hi) => Math.min(hi, Math.max(lo, v));

/** 行开始时间（ms）：兼容 start / time 字段 */
/** @param {any} line @returns {number} */
const lineStartOf = (line) => {
    if (!line) return 0;
    if (line.start !== undefined) return Number(line.start) || 0;
    if (line.time !== undefined) return Number(line.time) || 0;
    return 0;
};

/** 行结束时间（ms）：end 优先，否则 start + duration，兜底 3s */
/** @param {any} line @returns {number} */
const lineEndOf = (line) => {
    if (!line) return 3000;
    if (line.end !== undefined) return Math.max(Number(line.end) || 0, lineStartOf(line));
    const s = lineStartOf(line);
    const dur = line.duration !== undefined ? Number(line.duration) : 3000;
    return s + Math.max(dur, 200);
};

/** 视觉尾端：不越过下一行开始（上游参考项目 renderEndTime），重叠行至少等于自身结束 */
/**
 * @param {any} line
 * @param {number} index
 * @param {any[]} lines
 * @returns {number}
 */
const renderEndOf = (line, index, lines) => {
    const e = lineEndOf(line);
    const next = lines[index + 1];
    if (!next) return e;
    const ns = lineStartOf(next);
    return ns > e ? e : Math.max(e, ns);
};

/** 提取行内段落标记：[(Chorus)] / (副歌) / (间奏) 等，或歌词对象自带 flag */
/** @param {any} line @returns {string} */
const tagOf = (line) => {
    if (!line) return '';
    if (line.flag && String(line.flag).trim()) return String(line.flag).trim().toLowerCase();
    if (line.songPart && String(line.songPart).trim()) return String(line.songPart).trim().toLowerCase();
    const text = String(line.original || line.text || '');
    const m = text.match(/[\(（\[]\s*([^\)）\]]+)\s*[\)）\]]/);
    if (m) {
        const t = (/** @type {string} */ (m[1])).trim().toLowerCase();
        return /chorus|副歌|hook|间奏|bridge|break|主歌|verse|前奏|intro|尾声|outro|尾奏/i.test(t) ? t : '';
    }
    return '';
};

/** @param {number[]} values @returns {number} */
const median = (values) => {
    if (values.length === 0) return 0;
    const sorted = [...values].sort((a, b) => a - b);
    const mid = Math.floor(sorted.length / 2);
    const hi = /** @type {number} */ (sorted[mid]);
    return sorted.length % 2 === 0 ? (/** @type {number} */ (sorted[mid - 1]) + hi) / 2 : hi;
};

/** 行间间隙（s），重叠行按 0 */
/**
 * @param {any} prev
 * @param {any} next
 * @returns {number}
 */
const gapSecondsOf = (prev, next) => Math.max(0, (lineStartOf(next) - lineEndOf(prev)) / 1000);

/** 自适应段落间隙阈值（s）：median(正间隙)×2.5，钳制 1.25~3.5 */
/** @param {any[]} lines @returns {number} */
function resolveGapThreshold(lines) {
    const gaps = [];
    for (let i = 1; i < lines.length; i++) {
        const g = gapSecondsOf(lines[i - 1], lines[i]);
        if (g > 0) gaps.push(g);
    }
    return clampVal(median(gaps) * 2.5, 1.25, 3.5);
}

/** 段落类型（上游参考项目 classifyParagraph）：chorus/break/outro/breath/lift/verse */
/**
 * @param {any[]} lines
 * @param {number} index
 * @param {number} total
 * @returns {string}
 */
function classifyScene(lines, index, total) {
    const tags = lines.map(tagOf).join(' ');
    if (/chorus|副歌|hook|chorus/i.test(tags)) return 'chorus';
    if (/bridge|break|间奏|ブリッジ|衔接/i.test(tags)) return 'break';
    if (index === total - 1) return 'outro';
    const start = lineStartOf(lines[0]);
    const end = lineEndOf(lines[lines.length - 1]);
    const duration = (end - start) / 1000;
    const joined = lines.map(l => String(l.original || l.text || '')).join('');
    const punctCount = (joined.match(/[!?！？…]/g) || []).length;
    /* ★ 语言归一化字密度（用户反馈：英文歌在活字/PV 大多白纸——lift 判据按
       「去空格字符数」算密度，英文行字符数天然是中文的 3~5 倍，几乎全部误判成
       lift（白亮纸）→ 纸色/构图分布失真。改为等效视觉单元：CJK 每字 1 单元、
       拉丁/西文连续串（词）计 1 单元——一个英文词 ≈ 一个汉字的信息量，
       中英歌的 kind 分布从此一致，纸色变化对英文歌恢复正常。 */
    const cjkCount = (joined.match(/[\u2e80-\u9fff\u3040-\u30ff\uac00-\ud7af]/g) || []).length;
    const latinWords = (joined.match(/[A-Za-z0-9\u00c0-\u024f\u0370-\u03ff\u0400-\u04ff]+/g) || []).length;
    const unitCount = cjkCount + latinWords;
    if (duration <= 3.5 || unitCount <= 6) return 'breath';
    if (punctCount >= 2 || unitCount / Math.max(duration, 1) > 2.5) return 'lift';
    return 'verse';
}

/** 超大段落拆分：>8 行 或 总跨度 >18s → 在行间最大间隙处切
 *  ★ 原 >6 行即拆：PV 用户反馈句子被切太碎、上游参考项目 长句更连贯，放宽到 8 行 */
/** @param {any[]} lines @returns {any[]} */
function splitOversizedDraft(lines) {
    const output = [];
    let remaining = lines;
    let guard = 0;
    while (remaining.length > 8 || (remaining.length > 1 && (lineEndOf(remaining[remaining.length - 1]) - lineStartOf(remaining[0])) > 18000)) {
        if (guard++ > 1000) break;
        const candidates = [];
        for (let i = 2; i < remaining.length - 1; i++) {
            candidates.push({index: i, gap: gapSecondsOf(remaining[i - 1], remaining[i])});
        }
        candidates.sort((a, b) => b.gap - a.gap);
        const raw = candidates.length ? (/** @type {{index:number}} */ (candidates[0])).index : Math.min(4, remaining.length - 1);
        const splitIndex = Math.max(1, raw);
        output.push(remaining.slice(0, splitIndex));
        remaining = remaining.slice(splitIndex);
    }
    output.push(remaining);
    return output;
}

/**
 * ★ 主入口：把歌词行划为「镜组/场景」列表
 * @param {Array<any>} lines 歌词行对象（start/end 或 time/duration + original/text）
 * @param {Object} [opts]
 * @param {number} [opts.maxLines=4] 每组最多行数（上游参考项目 4；蒙德里安传 2 快节奏）
 * @param {number} [opts.maxSpanSec=6.5] 每组时间跨度上限（秒）
 * @param {number} [opts.gapThresholdSec] 段落间隙阈值（秒）；缺省按歌词自适应
 * @returns {Array<{lines:Array<any>, kind:string, start:number, end:number, boundary:string}>}
 */
function buildSceneGroups(lines = [], opts = {}) {
    if (!Array.isArray(lines) || lines.length === 0) return [];
    /* ★ maxLines 上限放开到 8：PV 用户反馈句子切太碎、上游参考项目 长句更连贯 */
    const maxLines = Math.max(1, Math.min(8, opts.maxLines || 4));
    const maxSpanMs = Math.max(2000, (opts.maxSpanSec != null ? opts.maxSpanSec : 6.5) * 1000);
    const thresholdSec = (opts.gapThresholdSec != null) ? opts.gapThresholdSec : resolveGapThreshold(lines);

    // 1. 段落 draft：间隙阈值 / 段落标记变化 → 边界
    const drafts = [];
    /** @type {any[]} */
    let current = [];
    /** @type {any[]} */ (lines).forEach((line, i) => {
        const prev = lines[i - 1];
        const gapSec = prev ? gapSecondsOf(prev, line) : 0;
        const tag = tagOf(line);
        const prevTag = prev ? tagOf(prev) : '';
        const markBoundary = tag && prevTag && tag !== prevTag;
        const timeBoundary = prev && gapSec >= thresholdSec;
        if (current.length > 0 && (markBoundary || timeBoundary)) {
            drafts.push(...splitOversizedDraft(current));
            current = [];
        }
        current.push(line);
    });
    if (current.length > 0) drafts.push(...splitOversizedDraft(current));

    // 2. 段内镜组：≤maxLines 行且跨度 ≤maxSpanMs
    /** @type {any[]} */
    const scenes = [];
    drafts.forEach((draft) => {
        /** @type {any[]} */
        let group = [];
        let groupStart = 0;
        /** @type {any[]} */ (draft).forEach((line, i) => {
            if (group.length === 0) {
                group = [line];
                groupStart = lineStartOf(line);
                return;
            }
            const spanMs = renderEndOf(line, i, draft) - groupStart;
            if (group.length < maxLines && spanMs <= maxSpanMs) {
                group.push(line);
            } else {
                scenes.push(group);
                group = [line];
                groupStart = lineStartOf(line);
            }
        });
        if (group.length > 0) scenes.push(group);
    });

    // 3. 附 kind 与时间信息
    return scenes.map((group, index) => ({
        lines: group,
        kind: classifyScene(group, index, scenes.length),
        start: lineStartOf(group[0]),
        end: lineEndOf(group[group.length - 1]),
        boundary: 'mixed'
    }));
}

/**
 * LetterpressVisualizer.js
 * 「活字 Letterpress」歌词视觉 v3：可移动的铅字（活板）如何变成一页印品。
 *
 * 叙事（v3 起强化到肉眼可辨）：
 *   字盘里的**反字铅字** → 唱到哪个字，那枚字模在字盘里落印（翻转 + 压印）
 *   → 版面（色纸）上对应的字被压上墨 → 整句唱完，纸页翻过，下一句继续排版。
 *
 * 关键实现约定：
 * - 巨物（hero 词）**随每一行**更换（取该行最重的词），不再一段不变
 * - 版心逐字吃真实时间轴：优先 line.words（yrcParser 产出的词元 start/end），
 *   无数据才按行区间均分
 * - 每帧只切换 class，**绝不重建 innerHTML**（重建会打断过渡、逐帧掉帧）
 * - 纸页切换用 A/B 双张交叉淡入淡出，中间没有空白瞬间
 */

/* 段落 kind → 纸色变体数组（同 kind 内按段序轮换，告别单调单色） */
const PAPER_BY_KIND = {
    chorus: [
        {cls: 'lp-paper-bright', ink: 'dark'},
        {cls: 'lp-paper-bright2', ink: 'dark'},
        {cls: 'lp-paper-bright3', ink: 'dark'},
    ],
    lift: [
        {cls: 'lp-paper-bright3', ink: 'dark'},
        {cls: 'lp-paper-bright', ink: 'dark'},
    ],
    verse: [
        {cls: 'lp-paper-neutral', ink: 'light'},
        {cls: 'lp-paper-neutral2', ink: 'light'},
        {cls: 'lp-paper-neutral3', ink: 'light'},
        {cls: 'lp-paper-neutral4', ink: 'light'},
    ],
    break: [
        {cls: 'lp-paper-dark', ink: 'light'},
        {cls: 'lp-paper-dark2', ink: 'light'},
    ],
    breath: [
        {cls: 'lp-paper-dark2', ink: 'light'},
        {cls: 'lp-paper-dark3', ink: 'light'},
    ],
    outro: [
        {cls: 'lp-paper-dark3', ink: 'light'},
    ],
};

/* 版式池：30 款，按段序确定性轮换（gi % 30）。
   设计语言（上游参考项目）：非对称、大留白、电影宽幅一族、角落极端构图、
   少量 ±1.6° 斜置（rotate 走独立属性，不与入场 transform 冲突）。
   巨物锚点在九宫格六位（tl/tr/ml/mr/bl/br）间随版式轮换。 */
const LAYOUTS = [
    {cls: 'lp-layout-duo', giantAnchor: 'tr'},
    {cls: 'lp-layout-poster', giantAnchor: 'bl'},
    {cls: 'lp-layout-note', giantAnchor: 'tr'},
    {cls: 'lp-layout-banner', giantAnchor: 'br'},
    {cls: 'lp-layout-banner-high', giantAnchor: 'tl'},
    {cls: 'lp-layout-banner-low', giantAnchor: 'bl'},
    {cls: 'lp-layout-ribbon', giantAnchor: 'tr'},
    {cls: 'lp-layout-strip', giantAnchor: 'bl'},
    {cls: 'lp-layout-poster-wide', giantAnchor: 'br'},
    {cls: 'lp-layout-poster-right', giantAnchor: 'bl'},
    {cls: 'lp-layout-canvas', giantAnchor: 'ml'},
    {cls: 'lp-layout-note-left', giantAnchor: 'br'},
    {cls: 'lp-layout-card', giantAnchor: 'tr'},
    {cls: 'lp-layout-ticket', giantAnchor: 'bl'},
    {cls: 'lp-layout-pillar-left', giantAnchor: 'br'},
    {cls: 'lp-layout-pillar-right', giantAnchor: 'bl'},
    {cls: 'lp-layout-pillar-center', giantAnchor: 'mr'},
    {cls: 'lp-layout-cinema-scope', giantAnchor: 'tl'},
    {cls: 'lp-layout-cinema-upper', giantAnchor: 'bl'},
    {cls: 'lp-layout-cinema-lower', giantAnchor: 'tl'},
    {cls: 'lp-layout-tilt-l', giantAnchor: 'br'},
    {cls: 'lp-layout-tilt-r', giantAnchor: 'bl'},
    {cls: 'lp-layout-tilt-poster', giantAnchor: 'tr'},
    {cls: 'lp-layout-corner-tl', giantAnchor: 'br'},
    {cls: 'lp-layout-corner-tr', giantAnchor: 'bl'},
    {cls: 'lp-layout-corner-bl', giantAnchor: 'tr'},
    {cls: 'lp-layout-corner-br', giantAnchor: 'tl'},
    {cls: 'lp-layout-offset-band', giantAnchor: 'tr'},
    {cls: 'lp-layout-half-l', giantAnchor: 'br'},
    {cls: 'lp-layout-half-r', giantAnchor: 'bl'},
];

const isCjkCh = (ch) => /[\u2e80-\u9fff\u3040-\u30ff\uac00-\ud7af]/.test(ch);

/* 单元切分：CJK 每字一单元，拉丁整词一单元，空格独立（保词距，上游 §8.5） */
function splitUnits(text) {
    const out = [];
    let buf = '';
    const flush = () => {
        if (buf) {
            out.push({t: buf, w: buf.length});
            buf = '';
        }
    };
    for (const ch of String(text || '')) {
        if (isCjkCh(ch)) {
            flush();
            out.push({t: ch, w: 1});
        } else if (ch === ' ') {
            flush();
            out.push({t: ' ', w: 0.35});
        } else buf += ch;
    }
    flush();
    return out;
}

/* 把一行拆成「上墨单元」：优先真实词元时间（line.words），无则按区间均分 */
function buildUnits(line) {
    const text = String(line.original || line.text || '').trim();
    const lineStart = line.start !== undefined ? line.start : line.time || 0;
    const lineEnd = line.end !== undefined ? line.end : lineStart + (line.duration || 5000);
    const units = [];
    const words = Array.isArray(line.words) ? line.words.filter(w => w && w.text) : [];
    const pushSplit = (str, ws, we) => {
        const subs = splitUnits(str);
        const tw = subs.reduce((s, x) => s + x.w, 0) || 1;
        let acc = 0;
        for (const su of subs) {
            const s0 = ws + (we - ws) * (acc / tw);
            const s1 = ws + (we - ws) * ((acc + su.w) / tw);
            acc += su.w;
            units.push({t: su.t, s: s0, e: s1});
        }
    };
    if (words.length) {
        /* ★ 词间空格修复：部分源（网易 YRC 三参排布、预览合成词元）的词元文本
           不携带空格，直接拼接会吃掉单词间距（预览实测踩坑）。
           以原文为基准推进游标对齐：词元之间被吞掉的空白补成空格单元；
           词元自带的前后空白一律剥离，空格只由 gap 统一供给（避免双空格）。 */
        let cursor = 0;
        let prevEnd = -1;
        for (const w of words) {
            const raw = String(w.text);
            const wtxt = raw.trim();
            const ws = typeof w.start === 'number' ? w.start : lineStart;
            const we = typeof w.end === 'number' ? w.end : ws + 200;
            if (wtxt && cursor < text.length) {
                const idx = text.indexOf(wtxt, cursor);
                if (idx >= 0) {
                    const gap = text.slice(cursor, idx);
                    if (gap && !/\S/.test(gap) && prevEnd >= 0 && units.length) {
                        const gs = Math.min(prevEnd, ws);
                        const ge = Math.max(prevEnd, ws);
                        units.push({t: ' ', s: gs, e: Math.max(ge, gs + 60)});
                    }
                    cursor = idx + wtxt.length;
                }
                /* idx<0：词元与原文对不上（元数据清洗差异），游标不动、不补空格——兜底安全 */
            }
            if (wtxt) pushSplit(wtxt, ws, Math.max(we, ws + 1));
            prevEnd = Math.max(we, ws + 1);
        }
    } else {
        pushSplit(text, lineStart, lineEnd);
    }
    /* 单调性兜底（无零长区间：60ms ≈ 2 帧，1ms 在 timeupdate 频率下来不及上墨） */
    for (let i = 0; i < units.length; i++) {
        if (units[i].e <= units[i].s) units[i].e = units[i].s + 60;
        if (i > 0 && units[i].s < units[i - 1].e) units[i].s = units[i - 1].e;
    }
    return units;
}

/* 一行里的 hero 词：AI 情感词命中优先，其次最长的 CJK 片段，纯拉丁行取最长词 */
function heroOfLine(line, aiData) {
    const text = String(line.original || line.text || '').trim();
    const emoWords = (aiData && Array.isArray(aiData.emotion_words))
        ? aiData.emotion_words.map(w => (typeof w === 'string' ? w : (w && w.word) || '')).filter(Boolean)
        : [];
    for (const w of emoWords) {
        if (w.length >= 2 && text.includes(w)) {
            /* CJK 词可截 4 字；拉丁词绝不腰斩（"story" 截成 "stor" 的教训） */
            return isCjkCh(w[0]) ? w.slice(0, 4) : w;
        }
    }
    let best = '';
    for (const seg of text.split(/\s+/)) {
        const cjk = Array.from(seg).filter(isCjkCh).join('');
        if (cjk.length > best.length) best = cjk;
    }
    if (best) return best.slice(0, 4);
    /* ★ 纯拉丁行（英文歌等）：取最长词的前 6 字符做店招——此前返回空串，
       英文歌整首没有店招巨物（用户反馈：活字英文歌观感单薄、纸色还白）。 */
    let bestWord = '';
    for (const seg of text.split(/\s+/)) {
        const w = seg.replace(/[^\p{L}\p{N}]/gu, '');
        if (w.length > bestWord.length) bestWord = w;
    }
    return bestWord.slice(0, 6);
}

class LetterpressVisualizer extends VisualizerBase {
    constructor(container, options = {}) {
        super(container, options);
        this.sections = [];
        this.lineSection = [];
        this.currentPage = -1;
        this.activeSlot = 0;
        this.charEls = [];
        this.giantChars = [];
        this._curLine = null;
        this._caseW = 0;
        this._caseH = 0;
        this._ro = null;
        this._resizeTimer = 0;
        this._onWinResize = null;
    }

    getModeId() {
        return 'letterpress';
    }

    /* 字号：外观面板的滑杆是乘数（0.5~2.0x）；若历史数据是 px（≥8）则按基准 56 归一 */
    onApplySettings(settings = {}) {
        const fs = parseFloat(settings.fontSize);
        if (fs > 0 && this.viewContainer) {
            const scale = fs >= 8 ? fs / 56 : fs;
            this.viewContainer.style.setProperty('--lp-font-scale', scale.toFixed(3));
        }
        /* 翻译开关：默认开（undefined 视为显示，与其它模式一致） */
        this.showTranslation = settings.showTranslation !== false;
    }

    onInit() {
        this.viewContainer.classList.add('lp-stage');
        /* A/B 双张纸页：交叉淡入淡出，换段时中间不留空白
           ★ v4：纸页之下铺一面「字盘」——本曲用到的字全部铸成反字铅字排满舞台，
             唱到哪个字，字盘里对应的那枚就被「拣出」亮起（活字叙事的第一幕） */
        this.viewContainer.innerHTML = `
      <div class="lp-case" aria-hidden="true"></div>
      <div class="lp-paper lp-paper-a"></div>
      <div class="lp-paper lp-paper-b"></div>`;
        this._caseEl = this.viewContainer.querySelector('.lp-case');
        this._caseMap = new Map();
        this.slots = [
            this.viewContainer.querySelector('.lp-paper-a'),
            this.viewContainer.querySelector('.lp-paper-b'),
        ];
        this.buildSlot(this.slots[0]);
        this.buildSlot(this.slots[1]);
        this.slots[0].classList.add('is-active');
        /* ★ 隐藏测量层：预计算下一页 fit 字号用——绝不写纸槽（写槽与挂起激活/自愈
           竞态，会把下一页内容写进当前可见画面）。visibility:hidden + 独立定位。 */
        const mea = document.createElement('div');
        mea.className = 'lp-paper lp-mea';
        this.viewContainer.appendChild(mea);
        this._meaEl = mea;
        this._preFit = null;
        /* ★ 字体加载完成 → 立刻重算适配（FOUT 根治）：自定义字体异步加载，
           首行先用回退字体排版，真字体到达后重新折行——版心居中布局会"突然上跳"，
           且用回退字体量出的尺寸对宽字体必然偏小（溢出纸页）。
           监听 loadingdone + fonts.ready，对当前纸页重跑 fitBody。 */
        this._refit = () => {
            const slot = this.slots[this.activeSlot];
            if (slot) this.fitBody(slot);
        };
        document.fonts.addEventListener?.('loadingdone', this._refit);
        document.fonts.ready?.then(this._refit);

        /* ★ 2026-11-19：监听舞台尺寸变化（窗口缩放/最大化/还原），重算背景铅字字盘矩阵与版心适配 */
        const scheduleResize = () => {
            if (this._resizeTimer) clearTimeout(this._resizeTimer);
            this._resizeTimer = setTimeout(() => {
                this._resizeTimer = 0;
                this.handleResize();
            }, 90);
        };
        if (typeof ResizeObserver !== 'undefined') {
            this._ro = new ResizeObserver((entries) => {
                for (const entry of entries) {
                    const cr = entry.contentRect;
                    if (cr && cr.width >= 40 && cr.height >= 40) {
                        scheduleResize();
                        break;
                    }
                }
            });
            this._ro.observe(this.viewContainer);
        }
        this._onWinResize = () => scheduleResize();
        if (typeof window !== 'undefined') {
            window.addEventListener('resize', this._onWinResize);
        }
    }

    /* 每张纸页内部结构（一次建好，后续只改内容与 class） */
    buildSlot(slot) {
        slot.innerHTML = `
      <div class="lp-specks" aria-hidden="true"></div>
      <div class="lp-marks" aria-hidden="true">
        <i class="lp-reg lp-reg-tl"></i><i class="lp-reg lp-reg-tr"></i>
        <i class="lp-reg lp-reg-bl"></i><i class="lp-reg lp-reg-br"></i>
      </div>
      <div class="lp-folio" aria-hidden="true"><span class="lp-folio-no"></span><span class="lp-folio-kind"></span></div>
      <div class="lp-colorbar" aria-hidden="true"><i></i><i></i><i></i><i></i></div>
      <div class="lp-seal" aria-hidden="true"></div>
      <div class="lp-giant"></div>
      <div class="lp-roller"></div>
      <div class="lp-body">
        <div class="lp-main"></div>
        <div class="lp-trans"></div>
      </div>`;
        slot._giant = slot.querySelector('.lp-giant');
        slot._roller = slot.querySelector('.lp-roller');
        slot._main = slot.querySelector('.lp-main');
        slot._trans = slot.querySelector('.lp-trans');
        slot._specks = slot.querySelector('.lp-specks');
        slot._folioNo = slot.querySelector('.lp-folio-no');
        slot._folioKind = slot.querySelector('.lp-folio-kind');
        slot._seal = slot.querySelector('.lp-seal');
    }

    /* 纸面印刷附件：页码 / 段落标签 / 钤印 / 墨点（按段序确定性生成，换页才刷新） */
    decorateSlot(slot, sec, line) {
        if (!slot || !slot._folioNo) return;
        const KIND_LABEL = {
            chorus: 'CHORUS',
            lift: 'PRE-CHORUS',
            verse: 'VERSE',
            break: 'INTERLUDE',
            breath: 'BREATH',
            outro: 'CODA'
        };
        slot._folioNo.textContent = 'No.' + String(sec.gi + 1).padStart(2, '0');
        slot._folioKind.textContent = KIND_LABEL[sec.kind] || 'VERSE';
        const hero = heroOfLine(line, this.aiData) || String(line.original || line.text || '').trim();
        slot._seal.textContent = Array.from(hero)[0] || '';
        /* 墨点：漏墨/飞白的小斑点，6~11 个，位置由 gi 决定 */
        let s = (sec.gi + 1) * 2654435761 >>> 0;
        const rnd = () => {
            s = (s * 1664525 + 1013904223) >>> 0;
            return s / 0xffffffff;
        };
        const n = 6 + Math.floor(rnd() * 6);
        let html = '';
        for (let i = 0; i < n; i++) {
            const size = (rnd() < 0.8 ? 2 + rnd() * 4 : 8 + rnd() * 10).toFixed(1);
            html += `<i style="left:${(rnd() * 96 + 2).toFixed(1)}%;top:${(rnd() * 94 + 3).toFixed(1)}%;width:${size}px;height:${size}px;opacity:${(0.10 + rnd() * 0.22).toFixed(2)}"></i>`;
        }
        slot._specks.innerHTML = html;
    }

    /* 字盘：本曲去重后的字铸成反字铅字，按当前舞台尺寸自适应铺满（repeat(N, 1fr) 拖动期零黑边） */
    buildCase(optW, optH) {
        const el = this._caseEl;
        if (!el || !this.viewContainer) return;
        const w = (optW && optW >= 40) ? optW : (this.viewContainer.clientWidth || 1280);
        const h = (optH && optH >= 40) ? optH : (this.viewContainer.clientHeight || 720);
        if (w < 40 || h < 40) return;
        this._caseW = w;
        this._caseH = h;

        this._caseMap = new Map();
        const seen = new Set();
        const chars = [];
        for (const ln of (this.lines || [])) {
            for (const ch of String(ln.original || ln.text || '')) {
                if (!/[\p{L}\p{N}]/u.test(ch) || seen.has(ch)) continue;
                seen.add(ch);
                chars.push(ch);
                if (chars.length >= 400) break;
            }
            if (chars.length >= 400) break;
        }
        if (!chars.length) chars.push(...'LETTERPRESS'.split(''));

        const targetCell = Math.max(46, Math.min(72, Math.min(w * 0.052, h * 0.088)));
        const cols = Math.max(4, Math.round(w / targetCell));
        const rows = Math.max(4, Math.round(h / targetCell));
        const effCell = Math.min(w / cols, h / rows);
        el.style.setProperty('--lp-case-cell', effCell.toFixed(1) + 'px');
        el.style.gridTemplateColumns = `repeat(${cols}, 1fr)`;
        el.style.gridTemplateRows = `repeat(${rows}, 1fr)`;
        const frag = document.createDocumentFragment();
        const total = Math.min(cols * rows, 420);
        for (let i = 0; i < total; i++) {
            const ch = chars[(i * 7 + Math.floor(i / cols) * 3) % chars.length];
            const sp = document.createElement('span');
            sp.className = 'lp-sort';
            sp.textContent = ch;
            frag.appendChild(sp);
            if (!this._caseMap.has(ch)) this._caseMap.set(ch, []);
            this._caseMap.get(ch).push(sp);
        }
        el.innerHTML = '';
        el.appendChild(frag);
    }

    onResize(width, height) {
        if (!this.viewContainer) return;
        const w = width || this.viewContainer.clientWidth || 0;
        const h = height || this.viewContainer.clientHeight || 0;
        if (w < 40 || h < 40) return;
        if (Math.abs(w - this._caseW) > 6 || Math.abs(h - this._caseH) > 6) {
            try {
                this.buildCase(w, h);
            } catch (_e) { /* 字盘重排降级忽略 */
            }
        }
        this._preFit = null;
        const slot = this.slots && this.slots[this.activeSlot];
        if (slot && slot._main) {
            this.fitBody(slot);
        }
    }

    /* 唱到某字：字盘里拣出一枚同字铅字（零同步 offsetWidth 强排，异步 rAF 重启动画） */
    pickSort(ch) {
        const list = this._caseMap && this._caseMap.get(ch);
        if (!list || !list.length) return;
        list._k = ((list._k || 0) + 1) % list.length;
        const sp = list[list._k];
        if (sp.classList.contains('lp-picked')) {
            sp.classList.remove('lp-picked');
            requestAnimationFrame(() => {
                if (sp.isConnected) sp.classList.add('lp-picked');
            });
        } else {
            sp.classList.add('lp-picked');
        }
    }

    onLyricsLoaded() {
        /* ★ 纯音乐（无歌词）：合成一页「纯音乐 请欣赏」，走正常渲染流程 */
        if (!this.lines || !this.lines.length) {
            this.lines = [{original: '纯音乐', start: 0, end: 3600000, translation: '请欣赏'}];
        }
        const groups = buildSceneGroups(this.lines, {maxLines: 6, maxSpanSec: 7}) || [];
        this.sections = groups.map((g, gi) => {
            const kind = g.kind || 'verse';
            const lineIdx = [];
            for (const ln of g.lines) {
                const i = this.lines.indexOf(ln);
                if (i >= 0) lineIdx.push(i);
            }
            const papers = PAPER_BY_KIND[kind] || PAPER_BY_KIND.verse;
            return {
                gi, kind,
                paper: papers[gi % papers.length],
                layout: LAYOUTS[gi % LAYOUTS.length],
                lineIdx,
            };
        });
        this.lineSection = [];
        for (const s of this.sections) for (const i of s.lineIdx) this.lineSection[i] = s;
        this.currentPage = -1;
        this._preGi = null;        /* 新歌词：预排缓存失效 */
        this._pendingApply = null;
        try {
            this.buildCase();
        } catch (_e) { /* 字盘是装饰层，失败不影响歌词主体 */
        }
    }

    onLineChange(activeIdx, line) {
        /* ★ 字体未就绪：保留当前画面，整次换行挂起，就绪后应用**最新**行。
           FOUT 期间渲染必然"先按回退字体排版→真字体到达重新折行→版面上跳"，
           用户要求预计算、不显示调整过程——挂起是唯一根治法。 */
        if (!this._fontsReady) {
            this._pendingApply = {activeIdx, line};
            /* ★ 冲刷必须自带出口（置 _fontsReady=true + 1.2s 超时兜底）：
               否则 fonts.ready 若在挂起后才 resolve，flush 会再次进挂起分支 →
               无限微任务循环 → 渲染进程崩溃（探针实测踩坑） */
            let fired = false;
            const flush = () => {
                if (fired) return;
                fired = true;
                this._fontsReady = true;
                const p = this._pendingApply;
                if (p) {
                    this._pendingApply = null;
                    this.onLineChange(p.activeIdx, p.line);
                }
            };
            document.fonts.ready?.then(flush);
            setTimeout(flush, 1200);
            return;
        }
        const sec = this.lineSection[activeIdx] || this.sections.find(s => s.lineIdx.includes(activeIdx));
        if (!sec) return;
        this._activeIdx = activeIdx;
        this._curGi = sec.gi;
        this._curLine = line;
        if (this.currentPage !== sec.gi) {
            this.currentPage = sec.gi;
            this.swapPaper(sec, line);
        } else {
            this.renderLine(line);
        }
    }

    /* 纸页切换（提前计算版）：
       1) 内容先填到**非活动槽**（离屏，用户不可见）；
       2) 等字体就绪（或 800ms 兜底）后同步跑 renderLine+fitBody——尺寸算好；
       3) 最后一步才交叉上屏。全程无可见的调整过程。 */
    swapPaper(sec, line) {
        const outgoing = this.slots[this.activeSlot];
        const incoming = this.slots[1 - this.activeSlot];
        incoming.className = `lp-paper lp-paper-${(1 - this.activeSlot) === 1 ? 'b' : 'a'} ${sec.paper.cls} ${sec.layout.cls}`;
        incoming.dataset.ink = sec.paper.ink;
        incoming._giant.className = `lp-giant lp-giant-${sec.layout.giantAnchor}`;
        incoming._giant.textContent = '';
        incoming._main.innerHTML = '';
        incoming._trans.textContent = '';
        try {
            this.decorateSlot(incoming, sec, line);
        } catch (_e) { /* 装饰失败不阻断换页 */
        }
        this._renderSlot = incoming;
        const activate = () => {
            /* ★ 防御：真实歌词数据触发 renderLine 异常时，降级为无 fit 的直接显示，
               绝不让整页空白（用户反馈"活字什么东西都没了"的可能来源之一） */
            try {
                this.renderLine(line, incoming);            /* 填充 + fitBody 同步完成 */
            } catch (e) {
                try {
                    incoming._main.innerHTML = '';
                    const span = document.createElement('span');
                    span.className = 'lp-char lp-sung';
                    span.textContent = String(line.original || line.text || '');
                    incoming._main.appendChild(span);
                    incoming._trans.textContent = String(line.trans || line.translation || '');
                } catch (e2) { /* 保底失败也只能放弃 */
                }
            }
            incoming._roller.classList.remove('lp-inking');
            requestAnimationFrame(() => {
                if (incoming._roller && incoming._roller.isConnected) incoming._roller.classList.add('lp-inking');
            });
            outgoing.classList.remove('is-active');
            incoming.classList.add('is-active');
            if (this.activeSlot !== 1 - this.activeSlot) this.activeSlot = 1 - this.activeSlot;
            this._renderSlot = null;
        };
        this.whenSettled(activate);
    }

    /* 字体就绪门：就绪（或 800ms 兜底）才执行 fn——保证上屏前完成排版计算 */
    whenSettled(fn) {
        if (this._fontsReady) {
            fn();
            return;
        }
        let done = false;
        const once = () => {
            if (done) return;
            done = true;
            this._fontsReady = true;
            fn();
        };
        document.fonts.ready?.then(once);
        setTimeout(once, 800);
    }

    /* 渲染一行：版心逐字 + 字盘字模 + 巨物（本行 hero 词） */
    renderLine(line, slot = this._renderSlot || this.slots[this.activeSlot]) {
        const units = buildUnits(line);

        /* ① 版心（预缓存时间与状态，onUpdate 零 dataset 解析、零全表 classList 抖动） */
        this.charEls = [];
        this._charItems = [];
        this._lastGiantLit = -1;
        slot._main.innerHTML = '';
        const mainFrag = document.createDocumentFragment();
        for (const u of units) {
            const span = document.createElement('span');
            const isSpace = u.t === ' ';
            span.className = 'lp-char' + (isSpace ? ' lp-space' : '');
            span.textContent = u.t;
            const s = Math.round(u.s);
            const e = Math.round(u.e);
            span.dataset.start = String(s);
            span.dataset.end = String(e);
            span.style.setProperty('--char-tilt', (((this.charEls.length % 3) - 1) * 0.5).toFixed(2) + 'deg');
            mainFrag.appendChild(span);
            this.charEls.push(span);
            this._charItems.push({
                el: span,
                s,
                e,
                isSpace,
                firstCh: isSpace ? '' : (Array.from(u.t)[0] || ''),
                state: 0,
            });
        }
        slot._main.appendChild(mainFrag);

        /* ② 钢印标记：情感词命中 → 唱响时用强调色；每个字带确定性墨量（手压不匀） */
        const full = units.map(u => u.t).join('');
        const emoHits = [];
        const emoWords = (this.aiData && Array.isArray(this.aiData.emotion_words))
            ? this.aiData.emotion_words.map(w => (typeof w === 'string' ? w : (w && w.word) || '')).filter(w => w && w.length)
            : [];
        for (const ew of emoWords) {
            let from = 0;
            while (emoHits.length < 400) {
                const i = full.indexOf(ew, from);
                if (i < 0) break;
                emoHits.push([i, i + ew.length]);
                from = i + ew.length;
            }
        }
        let off = 0;
        units.forEach((u, ui) => {
            const isEmo = emoHits.some(([a, b]) => off < b && (off + u.t.length) > a);
            if (isEmo) this.charEls[ui].classList.add('lp-emotion');
            const ink = 0.9 + ((ui * 37) % 11) / 100;
            this.charEls[ui].style.setProperty('--char-ink', ink.toFixed(2));
            off += u.t.length;
        });

        /* ③ 巨物：本行 hero 词（逐行更换）；span 一次建好，之后只切 class */
        const hero = heroOfLine(line, this.aiData) || '';
        slot._giant.dataset.hero = hero;
        slot._giant.innerHTML = '';
        this.giantChars = [];
        const giantFrag = document.createDocumentFragment();
        for (const ch of Array.from(hero)) {
            const s = document.createElement('span');
            s.className = 'lp-giant-ch';
            s.textContent = ch;
            giantFrag.appendChild(s);
            this.giantChars.push(s);
        }
        slot._giant.appendChild(giantFrag);

        /* ④ 巨物自适应：一次比例估算收敛（1-2 次布局，取代 10 次逐级强制回流） */
        slot._giant.style.fontSize = '';
        const slotW = slot.clientWidth;
        if (slotW > 0 && hero) {
            const gw = slot._giant.scrollWidth;
            if (gw > slotW * 0.94) {
                const cur = parseFloat(getComputedStyle(slot._giant).fontSize) || 100;
                const nextFs = cur * Math.max(0.25, (slotW * 0.90) / gw);
                slot._giant.style.fontSize = nextFs.toFixed(1) + 'px';
            }
        }

        /* ⑤ 翻译：按设置开关显隐 */
        const trans = String(line.trans || line.translation || '');
        slot._trans.textContent = trans;
        slot._trans.style.display = (this.showTranslation && trans) ? '' : 'none';
        /* ★ 落印：零同步 offsetWidth 强排 */
        slot._giant.classList.remove('lp-giant-press');
        if (hero) {
            requestAnimationFrame(() => {
                if (slot._giant && slot._giant.isConnected) slot._giant.classList.add('lp-giant-press');
            });
        }
        this.fitBody(slot, this._curGi != null ? this._curGi : null);
        this._schedulePreRenderNext();
    }

    destroy() {
        if (this._resizeTimer) {
            clearTimeout(this._resizeTimer);
            this._resizeTimer = 0;
        }
        if (this._preFitTimer) {
            clearTimeout(this._preFitTimer);
            this._preFitTimer = 0;
        }
        if (this._ro) {
            this._ro.disconnect();
            this._ro = null;
        }
        if (this._onWinResize && typeof window !== 'undefined') {
            window.removeEventListener('resize', this._onWinResize);
            this._onWinResize = null;
        }
        if (this._refit) document.fonts.removeEventListener?.('loadingdone', this._refit);
        super.destroy();
    }

    /* 版心字号自适应：按宽高比直接收敛（1-3 次布局取代旧 16 次连续强制同步重排） */
    fitBody(slot, gi = null) {
        if (!slot || !slot._main) return;
        const pre = (gi != null && this._preFit && this._preFit.gi === gi) ? this._preFit.size : null;
        if (pre) {
            slot.style.fontSize = pre;
            this._preFit = null;
        } else slot.style.fontSize = '';
        const body = slot._body || (slot._body = slot.querySelector('.lp-body'));
        if (!body) return;
        const maxH = slot.clientHeight * 0.60;
        const maxW = slot.clientWidth;
        if (maxH <= 0 || maxW <= 0) return;
        let cur = 0;
        for (let guard = 0; guard < 5; guard++) {
            const bh = body.scrollHeight;
            const bw = body.scrollWidth;
            if (bh <= maxH && bw <= maxW) break;
            if (!cur) cur = parseFloat(slot.style.fontSize) || parseFloat(getComputedStyle(slot).fontSize) || 48;
            const rH = bh > maxH ? Math.sqrt(maxH / bh) : 1;
            const rW = bw > maxW ? (maxW / bw) : 1;
            const factor = Math.max(0.32, Math.min(0.88, Math.min(rH, rW) * 0.96));
            cur = cur * factor;
            slot.style.fontSize = cur.toFixed(1) + 'px';
        }
    }

    /* 溢出自愈：仅由外部/resize/字体加载按需调用，严禁在每帧 onUpdate 中执行 getBoundingClientRect */
    checkOverflow() {
        const slot = this.slots[this.activeSlot];
        if (!slot || !slot._main) return;
        const body = slot._body || (slot._body = slot.querySelector('.lp-body'));
        if (!body) return;
        const pr = slot.getBoundingClientRect();
        const br = body.getBoundingClientRect();
        if (br.bottom > pr.bottom + 1 || br.right > pr.right + 1 || br.top < pr.top - 1) {
            this.fitBody(slot);
        }
    }

    _schedulePreRenderNext() {
        if (this._preFitTimer) clearTimeout(this._preFitTimer);
        this._preFitTimer = setTimeout(() => {
            this._preFitTimer = 0;
            if (this.viewContainer && this.viewContainer.isConnected) {
                this.maybePreRenderNext();
            }
        }, 80);
    }

    /* ★ 后台预计算下一页 fit 字号（仅切行后空闲触发一次，每帧零布局开销） */
    maybePreRenderNext() {
        if (!this._fontsReady || !this._curLine) return;
        if (!this.lines || !this.lines.length || !this._meaEl) return;
        const nextIdx = (this._activeIdx != null ? this._activeIdx : -1) + 1;
        const nextLine = this.lines[nextIdx];
        if (!nextLine) return;
        const nextSec = this.lineSection[nextIdx];
        if (!nextSec) return;
        if (this._preFit && this._preFit.gi === nextSec.gi) return;
        const mea = this._meaEl;
        mea.className = `lp-paper lp-mea ${nextSec.paper.cls} ${nextSec.layout.cls}`;
        mea.style.fontSize = '';
        const savedMain = mea.querySelector('.lp-main');
        if (savedMain) savedMain.innerHTML = '';
        const units = buildUnits(nextLine);
        if (savedMain && units) {
            const frag = document.createDocumentFragment();
            for (const u of units) {
                const sp = document.createElement('span');
                sp.className = 'lp-char' + (u.t === ' ' ? ' lp-space' : '');
                sp.textContent = u.t;
                frag.appendChild(sp);
            }
            savedMain.appendChild(frag);
            const trans = mea.querySelector('.lp-trans');
            if (trans) trans.textContent = String(nextLine.trans || nextLine.translation || '');
            const meaBody = mea.querySelector('.lp-body');
            const maxH = mea.clientHeight * 0.60;
            const maxW = mea.clientWidth;
            if (meaBody && maxH > 0 && maxW > 0) {
                let cur = 0;
                for (let guard = 0; guard < 5; guard++) {
                    const bh = meaBody.scrollHeight;
                    const bw = meaBody.scrollWidth;
                    if (bh <= maxH && bw <= maxW) break;
                    if (!cur) cur = parseFloat(getComputedStyle(mea).fontSize) || 48;
                    const rH = bh > maxH ? Math.sqrt(maxH / bh) : 1;
                    const rW = bw > maxW ? (maxW / bw) : 1;
                    cur = cur * Math.max(0.32, Math.min(0.88, Math.min(rH, rW) * 0.96));
                    mea.style.fontSize = cur.toFixed(1) + 'px';
                }
            }
            this._preFit = {gi: nextSec.gi, size: mea.style.fontSize};
        }
    }

    /* 每帧只对状态真正变化的单字切 class（零回流、零 dataset 解析、零冗余样式失效） */
    onUpdate(timeMs) {
        const items = this._charItems;
        if (items && items.length) {
            for (let i = 0; i < items.length; i++) {
                const it = items[i];
                const want = timeMs >= it.e ? 2 : (timeMs >= it.s ? 1 : 0);
                if (want === it.state) continue;
                const prev = it.state;
                it.state = want;
                const cl = it.el.classList;
                if (want === 2) {
                    if (prev === 0) cl.add('lp-sung');
                    if (prev === 1) cl.remove('lp-active');
                } else if (want === 1) {
                    if (!it.isSpace && it.firstCh) this.pickSort(it.firstCh);
                    cl.add('lp-sung', 'lp-active');
                } else {
                    cl.remove('lp-sung', 'lp-active');
                }
            }
        }
        /* 巨物跟着唱到哪一字上墨（仅 lit 数量变化时写 class） */
        const line = this._curLine;
        if (line && this.giantChars.length) {
            const ls = line.start !== undefined ? line.start : line.time || 0;
            const le = line.end !== undefined ? line.end : ls + (line.duration || 5000);
            const p = Math.max(0, Math.min(1, (timeMs - ls) / Math.max(1, le - ls)));
            const lit = Math.floor(p * this.giantChars.length);
            if (lit !== this._lastGiantLit) {
                this._lastGiantLit = lit;
                for (let i = 0; i < this.giantChars.length; i++) {
                    this.giantChars[i].classList.toggle('lp-giant-sung', i < lit);
                }
            }
        }
    }

    /**
     * 海报抓帧前将活字(letterpress)整句全部上墨显形，避免暂停或句中只亮半句。
     * @param {number} [targetLineIndex]
     * @returns {(() => void)|null}
     */
    stageForPoster(targetLineIndex) {
        if (!this.viewContainer) return null;
        const prevIdx = this._curIdx;
        const lines = Array.isArray(this.lines) ? this.lines : [];
        const targetIdx = (Number.isInteger(targetLineIndex) && targetLineIndex >= 0 && targetLineIndex < lines.length)
            ? targetLineIndex
            : -1;
        if (targetIdx >= 0 && targetIdx !== prevIdx && lines[targetIdx]) {
            this.onLineChange(targetIdx, lines[targetIdx]);
        }
        const charRestore = this.charEls.map((sp) => [sp, sp.classList.contains('lp-sung'), sp.classList.contains('lp-active')]);
        const giantRestore = this.giantChars.map((ch) => [ch, ch.classList.contains('lp-giant-sung')]);
        for (const sp of this.charEls) {
            sp.classList.add('lp-sung');
            sp.classList.remove('lp-active');
        }
        for (const ch of this.giantChars) ch.classList.add('lp-giant-sung');
        return () => {
            for (const [sp, wasS, wasA] of charRestore) {
                sp.classList.toggle('lp-sung', wasS);
                sp.classList.toggle('lp-active', wasA);
            }
            for (const [ch, wasG] of giantRestore) {
                ch.classList.toggle('lp-giant-sung', wasG);
            }
            if (targetIdx >= 0 && prevIdx !== targetIdx && prevIdx >= 0 && lines[prevIdx]) {
                this.onLineChange(prevIdx, lines[prevIdx]);
            }
        };
    }
}

export {LetterpressVisualizer};
