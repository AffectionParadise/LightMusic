/**
 * 文闪 Wenflash：Zilux2 的「文闪」播放效果（KaFuuChino2006/Zilux2，MIT），按 Folium 歌词样式接入。
 *
 * 画面完全交给 vendor/wenflash-engine.mjs —— 那是 Zilux2 自己的 Tempera glyphsOnly 管线
 * （湿墨、镜头、链式排版、闪烁、绘线、印刷滤镜都在里面），这里只做四件事：
 * Folium 的歌词/主题翻成 Zilux2 的输入、按歌词时钟驱动 update、把设置面板的值写回引擎、封装挂载与清理。
 * 因为渲染代码就是 Zilux2 的那一份，默认参数下画面与 Zilux2 的文闪一致。
 */
import {createWenflashEngine} from './vendor/wenflash-engine.mjs';
import {coverColorsOfUrl, fallbackColors} from './palette.mjs';
import {SETTINGS} from './settings.mjs';

const DEFAULTS = {
    backgroundColor: '#09090b',
    primaryColor: '#f6f2ea',
    accentColor: '#e6c184',
    secondaryColor: '#8f939b',
};

/**
 * Zilux2 的 apply() 只有这些参数变化时会派发重排事件（wenflashSettings.ts 的 structureChanged 列表）；
 * 其它滑杆只改实时读的 getter，不重编译整首歌。这里留着同一份列表，决定改完要不要补回样式。
 */
const STRUCTURE_KEYS = [
    'splitLyrics', 'mixedLyrics', 'phraseSize', 'entryRotation', 'lineRotation', 'order', 'arrangement',
    'graphicShape', 'linePlacement', 'lineDirection', 'lineDirectionMode', 'textColorMode', 'textColor',
    'textColorChance', 'textColorCount', 'invertDark', 'invertLight', 'ghostLayers', 'backdropMode',
    'backdropColor', 'lensDistortion', 'rgbShift', 'grain', 'contrast', 'vignette', 'glowChance',
];

/**
 * 设置表里的「歌词显示」对应 Zilux2 的 splitLyrics + mixedLyrics 两个字段；
 * 「渲染清晰度」不进 WenflashSettings，单独作为舞台清晰度传给引擎。其余键同名同单位直接透传。
 */
const engineSettings = (values) => {
    const {
        layout,
        textureResolution,
        fullscreen,
        curveX1, curveY1, curveX2, curveY2,
        cameraCurveX1, cameraCurveY1, cameraCurveX2, cameraCurveY2,
        cameraZoomCurveX1, cameraZoomCurveY1, cameraZoomCurveX2, cameraZoomCurveY2,
        ...rest
    } = values || {};
    const axis = (value, fallback) => (Number.isFinite(Number(value)) ? Number(value) : fallback);
    // 背景只有两档：半透明（默认，舞台自己铺一层半透明白纱）和完全透明。
    const semi = (values?.backdropMode ?? 'semi') !== 'clear';
    return {
        ...rest,
        // 两种情况引擎的根节点都透明，底色由 stageColor() 画在 host 上。
        backdropMode: 'cover',
        splitLyrics: layout !== 'whole',
        mixedLyrics: layout === 'mixed',
        curve: [axis(curveX1, 0), axis(curveY1, 0), axis(curveX2, 1), axis(curveY2, 1)],
        cameraCurve: [axis(cameraCurveX1, 0), axis(cameraCurveY1, 0), axis(cameraCurveX2, 1), axis(cameraCurveY2, 1)],
        cameraZoomCurve: [axis(cameraZoomCurveX1, 0), axis(cameraZoomCurveY1, 0), axis(cameraZoomCurveX2, 1), axis(cameraZoomCurveY2, 1)],
        // 半透明档保留「视角变窄 + 左右晃」的黑边与镜头；全屏开关打开、或选完全透明时压到 0。
        letterboxPercent: semi && fullscreen === false ? axis(rest.letterboxPercent, 25) : 0,
    };
};

const structureChanged = (before, after) => STRUCTURE_KEYS.some(
    (key) => JSON.stringify(before[key]) !== JSON.stringify(after[key]),
);

/** 渲染清晰度：Zilux2 的 textureResolution（默认 1.5）乘上 Folia 的全局歌词画布画质。 */
const textureResolution = (values, hostScale) => {
    const base = Number(values?.textureResolution);
    const scale = Number(hostScale);
    const value = (Number.isFinite(base) && base > 0 ? base : 1.5) * (Number.isFinite(scale) && scale > 0 ? scale : 1);
    return Math.max(0.5, Math.min(3, value));
};

/** 舞台底色：半透明档铺一层半透明白纱（宿主背景透出来），完全透明档不铺。 */
const stageColor = (values) => {
    if (values?.backdropMode === 'clear') return 'transparent';
    return 'rgba(255, 255, 255, 0.55)';
};

const read = (fn, fallback) => {
    try {
        const value = fn();
        return value === undefined || value === null ? fallback : value;
    } catch {
        return fallback;
    }
};

/** 封面取色最多等这么久；超时就先用兜底色板，颜色回来再补。 */
const withTimeout = (promise, ms) => Promise.race([
    promise,
    new Promise((resolve) => {
        setTimeout(() => resolve(null), ms);
    }),
]);

const hashSeed = (value) => {
    let hash = 2166136261;
    const text = String(value ?? '');
    for (let index = 0; index < text.length; index += 1) {
        hash ^= text.charCodeAt(index);
        hash = Math.imul(hash, 16777619);
    }
    return hash >>> 0;
};

/**
 * FoliumWord -> Zilux2 词模型。Folia 的词文字带尾随空格，Zilux2 用 spaceBefore 表示词前空格；
 * 时间统一换成毫秒，空词只把空格留给下一个词。
 */
const toZiluxWords = (words) => {
    const result = [];
    let pendingSpace = false;
    for (const word of words || []) {
        const raw = String(word.text ?? '');
        const trimmed = raw.replace(/^\s+/u, '').replace(/\s+$/u, '');
        if (!trimmed) {
            if (raw.length > 0) pendingSpace = true;
            continue;
        }
        const startMs = Math.max(0, Number(word.startTime) * 1000);
        const endMs = Math.max(startMs + 1, Number(word.endTime) * 1000);
        result.push({text: trimmed, startMs, endMs, spaceBefore: pendingSpace || /^\s/.test(raw)});
        pendingSpace = /\s+$/u.test(raw);
    }
    return result;
};

/** 静态模式只画 staticLineIndex 这一句；其它情况给整首。 */
const toZiluxSong = (ctx, staticIndex = -1) => {
    const song = ctx.song || {};
    const all = Array.isArray(ctx.lines) ? ctx.lines : [];
    const lines = staticIndex >= 0 && all[staticIndex] ? [all[staticIndex]] : all;
    return {
        trackKey: String(song.id ?? song.trackKey ?? song.title ?? ctx.seed ?? 'wenflash'),
        title: String(song.title ?? ''),
        artist: String(song.artist ?? ''),
        album: String(song.album ?? ''),
        coverUrl: read(() => ctx.getCoverUrl(), null) || undefined,
        durationMs: Math.max(0, Math.round(read(() => ctx.getDuration(), 0) * 1000)),
        // Folium 的歌词时钟已经把用户偏移算进去了，这里不再二次偏移。
        lyricOffsetMs: 0,
        lines: lines.map((line) => {
            const start = Math.max(0, Number(line.startTime) || 0) * 1000;
            const end = Math.max(start + 20, (Number(line.endTime) || 0) * 1000);
            return {
                timeMs: start,
                durationMs: end - start,
                text: String(line.fullText ?? ''),
                translation: String(line.translation ?? ''),
                words: toZiluxWords(line.words),
            };
        }),
    };
};

/**
 * Zilux2 的文闪不从宿主主题拿颜色，而是用封面色板重算一套（src/ui/lumiere.ts 的
 * lumiereThemeForCover，「自动渐变」档）：accent 取板首、primary 取板中、secondary 取板尾，
 * 底色固定在 Zilux2 自己的午夜墨色上。字体仍然跟宿主的歌词字体设置走。
 */
const themeForPalette = (palette, ctx) => {
    const host = read(() => ctx.getTheme(), null) || {};
    const at = (t) => palette[Math.min(palette.length - 1, Math.max(0, Math.round(t * (palette.length - 1))))];
    return {
        name: 'Zilux Cover Gradient',
        backgroundColor: DEFAULTS.backgroundColor,
        accentColor: at(0) || DEFAULTS.accentColor,
        primaryColor: at(0.5) || DEFAULTS.primaryColor,
        secondaryColor: at(1) || DEFAULTS.secondaryColor,
        fontStyle: host.fontStyle || 'sans',
        fontFamily: host.fontFamily,
        fontFamilyStack: Array.isArray(host.fontFamilyStack) ? host.fontFamilyStack : undefined,
        fontWeight: typeof host.fontWeight === 'number' ? host.fontWeight : undefined,
        animationIntensity: host.animationIntensity || 'normal',
        wordColors: [],
        isDaylight: Boolean(host.isDaylight),
    };
};

const sameTheme = (a, b) => JSON.stringify(a) === JSON.stringify(b);

const settingsOf = (ctx) => {
    const value = read(() => ctx.getSettings(), null);
    return value && typeof value === 'object' ? value : {};
};

const hostScaleOf = (folium) => {
    const quality = read(() => folium.visualizer?.getRenderQuality?.(), null);
    const scale = Number(quality?.scale);
    return Number.isFinite(scale) && scale > 0 ? scale : 1;
};

const mountWenflash = async (folium, container, ctx) => {
    const host = document.createElement('div');
    host.style.cssText = 'position:absolute;inset:0;overflow:hidden;';
    // 引擎的反色闪烁只切 .is-invert-flipped，样式在 Zilux2 的 app.css 里，这里补上。
    const style = document.createElement('style');
    style.textContent = '.zl-flow-scene.is-invert-flipped{filter:invert(1);}';
    host.appendChild(style);
    container.appendChild(host);

    const staticIndex = ctx.staticMode && Number.isInteger(ctx.staticLineIndex) ? Number(ctx.staticLineIndex) : -1;
    const song = toZiluxSong(ctx, staticIndex);
    const staticMs = staticIndex >= 0 && song.lines[0]
        ? Math.max(0, song.lines[0].timeMs + song.lines[0].durationMs - 50)
        : 0;
    const meta = read(() => ctx.song, null) || {};
    const metaSeed = `${meta.title ?? ''}|${meta.artist ?? ''}`;
    const seed = hashSeed(ctx.seed ?? ctx.song?.id ?? 'wenflash');
    let coverUrl = read(() => ctx.getCoverUrl(), null);
    let values = settingsOf(ctx);
    let settingsKey = JSON.stringify(values);
    let resolutionScale = hostScaleOf(folium);
    let visible = read(() => ctx.getDisplay()?.showText, true) !== false;
    // 透明表面（OBS、透明导出）不铺底色，和内置样式一样让画面透明。
    const transparentSurface = Boolean(read(() => ctx.getSurface(), null)?.transparent);
    const stageValues = () => (transparentSurface ? {...values, backdropMode: 'clear'} : values);

    // 与 Zilux2 的 applyTextTint 一样：先按「歌名|歌手」散列出兜底色板；封面取色能等到就等，
    // 拿不到再退回兜底（Zilux2 也是拿到封面色才建舞台，避免整首编译两次、颜色跳一下）。
    const pendingPalette = coverUrl ? coverColorsOfUrl(coverUrl) : Promise.resolve(null);
    const colors = await withTimeout(pendingPalette, 1200);
    let palette = colors?.palette ?? fallbackColors(metaSeed).palette;
    let theme = themeForPalette(palette, ctx);

    let disposed = false;
    let engine = null;
    let lastMs = -1;
    let forceUntil = 0;
    let paletteToken = 0;

    host.style.visibility = visible ? '' : 'hidden';

    const createEngine = () => {
        host.style.background = stageColor(stageValues());
        try {
            engine = createWenflashEngine(host, {
                song,
                theme,
                palette,
                seed,
                settings: engineSettings(stageValues()),
                textureResolution: textureResolution(values, resolutionScale),
                onError: (error) => folium.log.error('[wenflash] render failed', error),
            });
        } catch (error) {
            folium.log.error('[wenflash] engine failed to start', error);
        }
        lastMs = -1;
        forceUntil = performance.now() + 250;
    };
    createEngine();

    // 暂停 / 静态模式下歌词时钟不动：同一毫秒不重绘，省掉静止画面的整帧合成；
    // 窗口缩放后强制画一小段，等 Pixi 自己把画布尺寸跟上来。
    const draw = (force = false) => {
        if (disposed || !engine || !visible) return;
        const ms = staticIndex >= 0 ? staticMs : Math.max(0, read(() => ctx.lyricTime.get(), 0) * 1000);
        if (!force && ms === lastMs && performance.now() > forceUntil) return;
        lastMs = ms;
        engine.update(ms);
    };

    const offFrame = ctx.onFrame(() => draw());
    const offResize = ctx.onResize(() => {
        lastMs = -1;
        forceUntil = performance.now() + 300;
    });

    const applyPalette = async () => {
        const token = ++paletteToken;
        const url = coverUrl;
        const next = url ? await coverColorsOfUrl(url) : null;
        if (disposed || token !== paletteToken) return;
        palette = next?.palette ?? fallbackColors(metaSeed).palette;
        theme = themeForPalette(palette, ctx);
        engine?.setPalette(palette);
        engine?.setTheme(theme);
    };
    if (!colors) void applyPalette();

    const offChange = ctx.onChange(() => {
        if (disposed) return;

        const nextVisible = read(() => ctx.getDisplay()?.showText, true) !== false;
        if (nextVisible !== visible) {
            visible = nextVisible;
            host.style.visibility = visible ? '' : 'hidden';
            if (visible) {
                lastMs = -1;
                forceUntil = performance.now() + 300;
            }
        }

        const nextCover = read(() => ctx.getCoverUrl(), null);
        if (nextCover !== coverUrl) {
            coverUrl = nextCover;
            void applyPalette();
        }

        const nextValues = settingsOf(ctx);
        const nextKey = JSON.stringify(nextValues);
        if (nextKey !== settingsKey) {
            const previous = engineSettings(stageValues());
            const previousResolution = textureResolution(values, resolutionScale);
            settingsKey = nextKey;
            values = nextValues;
            const next = engineSettings(stageValues());
            host.style.background = stageColor(stageValues());
            engine?.setConfig(next, {restyle: structureChanged(previous, next)});
            // 清晰度是引擎的 textureResolution：原地 resize，不重建 Pixi。
            if (textureResolution(values, resolutionScale) !== previousResolution) {
                engine?.setResolution?.(textureResolution(values, resolutionScale));
            }
            // 引擎的 update() 才会真正画一帧；暂停/静态时同一毫秒会被 draw() 跳过，这里强制补一帧，
            // 和 Zilux2 设置面板每次 sync() 末尾 paint() 一样。
            draw(true);
        }

        const nextTheme = themeForPalette(palette, ctx);
        if (sameTheme(nextTheme, theme)) return;
        theme = nextTheme;
        engine?.setTheme(theme);
    });

    // Folia 的全局歌词画布画质改了：和改「渲染清晰度」一样原地 resize。
    const offQuality = read(() => folium.events.on('visualizer.renderQualityChanged', () => {
        const next = hostScaleOf(folium);
        if (next === resolutionScale) return;
        resolutionScale = next;
        engine?.setResolution?.(textureResolution(values, resolutionScale));
        lastMs = -1;
        draw(true);
    }), null);

    return () => {
        disposed = true;
        offFrame();
        offResize();
        offChange();
        if (typeof offQuality === 'function') offQuality();
        engine?.dispose();
        engine = null;
        host.remove();
    };
};

export default function activate(folium) {
    folium.registries.visualizers.register({
        id: 'wenflash',
        label: {'zh-CN': '文闪', en: 'Wenflash'},
        order: 450,
        hostLayers: {background: true, subtitles: false},
        settings: SETTINGS,
        mount: (container, ctx) => mountWenflash(folium, container, ctx),
    });
}
