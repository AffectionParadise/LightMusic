/**
 * 文闪独立入口（移植用，不在 Zilux2 应用外壳里加载）。
 *
 * 把 createWenflashScene 包成一个只依赖宿主容器的舞台：设置、主题、歌词都由调用方给，
 * 场景仍然走 Zilux2 自己的 Tempera glyphsOnly 管线，画面与 Zilux2 内一致。
 * seed 只用来让同一份预览/截图可复现；不传时保持 Zilux2 的随机行为。
 */
// 必须是第一条：引擎模块在求值时就会读 localStorage，这里先把内存实现装好。
import './wenflashStorageShim';
import {createWenflashScene} from './ui/overlapScene';
import {
    currentWenflashSettings,
    defaultWenflashSettings,
    previewWenflashSettings,
    wenflashLayout,
    type WenflashSettings,
} from './ui/wenflashSettings';
import {
    OVERLAP_DEFAULTS,
    overlapSettings,
    overlapStyleOf,
    setOverlapFx,
    type OverlapSettings,
} from './ui/overlapSettings';
import type {LumiereSongInput} from './ui/lumiere';
import type {Theme} from './ui/lumiere-folia/types';

export interface WenflashEngineOptions {
    song: LumiereSongInput | null;
    theme: Theme;
    settings?: Partial<WenflashSettings>;
    overlap?: Partial<OverlapSettings>;
    /** 封面取色，对应 Zilux2 的 setPalette（没有封面时留空）。 */
    palette?: string[];
    /** 固定随机种子，仅用于可复现的预览与截图。 */
    seed?: number;
    /** 渲染清晰度（Zilux2 的 textureResolution，默认 1.5）；乘上宿主画布画质后传给 Pixi。 */
    textureResolution?: number;
    onPainted?: () => void;
    onError?: (error: unknown) => void;
}

const mulberry32 = (seed: number) => {
    let a = seed >>> 0;
    return () => {
        a = (a + 0x6d2b79f5) >>> 0;
        let t = Math.imul(a ^ (a >>> 15), 1 | a);
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
};

const withSeed = <T>(seed: number | undefined, run: () => T): T => {
    if (seed === undefined) return run();
    const target = globalThis.crypto;
    const original = target.getRandomValues;
    const random = mulberry32(seed);
    target.getRandomValues = function getRandomValues<T extends ArrayBufferView>(array: T): T {
        const view = new Uint8Array(array.buffer, array.byteOffset, array.byteLength);
        for (let i = 0; i < view.length; i += 4) {
            const value = Math.floor(random() * 4294967296);
            for (let k = 0; k < 4 && i + k < view.length; k += 1) view[i + k] = (value >>> (k * 8)) & 0xff;
        }
        return array;
    } as typeof original;
    try {
        return run();
    } finally {
        target.getRandomValues = original;
    }
};

export function createWenflashEngine(host: HTMLElement, options: WenflashEngineOptions) {
    previewWenflashSettings({...defaultWenflashSettings(), ...options.settings});
    setOverlapFx({...OVERLAP_DEFAULTS, ...options.overlap});

    // 与 Zilux2 文闪设置面板的实况刷新同一套：先把值写进模块级设置，再把重合样式折算回场景。
    let textureResolutionValue = options.textureResolution ?? 1.5;
    const styleOf = () => {
        const value = overlapSettings();
        const layout = wenflashLayout();
        const win = currentWenflashSettings();
        return {
            ...overlapStyleOf({...value, splitLyrics: layout !== 'whole'}),
            wenflashLayout: layout,
            textureResolution: textureResolutionValue,
            postProcessLensDistortion: win.lensDistortion,
            postProcessRgbShift: win.rgbShift,
            postProcessGrain: win.grain,
            postProcessContrast: win.contrast,
            postProcessVignette: win.vignette,
        };
    };

    const scene = withSeed(options.seed, () => createWenflashScene(
        () => options.onPainted?.(),
        (error) => options.onError?.(error),
    ));
    host.appendChild(scene.root);
    scene.setTheme(options.theme);
    if (options.palette && options.palette.length) scene.setPalette(options.palette);
    scene.setStyle(styleOf() as never);
    if (options.song) withSeed(options.seed, () => scene.setSong(options.song));

    return {
        root: scene.root,
        ready: () => scene.ready(),
        update: (positionMs: number) => scene.update(positionMs),
        resize: () => scene.resize(),
        setTheme: (theme: Theme) => scene.setTheme(theme),
        setPalette: (colors: string[]) => scene.setPalette(colors),
        /** 换歌；同一个 seed 时随机选择不变，方便截图对比。 */
        setSong: (song: LumiereSongInput | null) => withSeed(options.seed, () => scene.setSong(song)),
        /** 设置面板改了参数：写回 Zilux2 的全局设置。 */
        setConfig: (next: Partial<WenflashSettings>, options2?: { restyle?: boolean }) => {
            // 与 Zilux2 面板一致：apply() 只在结构类参数变化时自己派发 WENFLASH_SPLIT_EVENT，
            // 场景收到后重排；普通滑杆只改 getter 读的实时值，不重编译整首歌。
            previewWenflashSettings({...defaultWenflashSettings(), ...next});
            // 结构变化时内部 refreshSplit 会用不带 textureResolution 的样式重设一次，
            // 这里补回自己的样式（同帧内的两次 invalidate 会合并成一次编译）。
            if (options2?.restyle) scene.setStyle(styleOf() as never);
        },
        /** 只改渲染清晰度：原地 resize，不重建 Pixi、不重编译整首。 */
        setResolution: (value: number) => {
            textureResolutionValue = Math.max(0.5, Math.min(3, value));
            (scene as unknown as {
                setTextureResolution?: (next: number) => void
            }).setTextureResolution?.(textureResolutionValue);
        },
        dispose: () => scene.dispose(),
    };
}

export type WenflashEngine = ReturnType<typeof createWenflashEngine>;
