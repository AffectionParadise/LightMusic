// Modified for LightMusic on 2026-12-08. See README.md and the retained Folia license.
import {readFile} from 'node:fs/promises';
import {join} from 'node:path';
import {fileURLToPath, pathToFileURL} from 'node:url';

const source = process.cwd();
const outDir = process.argv[2];
const vite = await import(pathToFileURL(join(source, 'node_modules/vite/dist/node/index.js')).href);
const nebbiaStrokesDisabled = ['off', '0', 'false'].includes((process.env.FOLIA_NEBBIA_STROKES ?? '').toLowerCase());
const pixi52HzLicense = await readFile(join(source, 'mods/visualizer52hz/vendor/PIXI-LICENSE'));
const ironTimeClient = fileURLToPath(new URL('./iron-time/client.mjs', import.meta.url));
const ironTimeLicense = await readFile(new URL('./iron-time/LICENSE', import.meta.url));

// 上游实现变化时让构建报错，以免丢失与播放器的适配
function replaceRendererSource(code, target, replacement) {
    if (!code.includes(target)) throw new Error(`Folia renderer changed around ${target}`);
    return code.replace(target, replacement);
}

await vite.build({
    root: source,
    configFile: join(source, 'vite.config.ts'),
    build: {outDir},
    plugins: [{
        name: 'lightmusic-lyrics',
        enforce: 'pre',
        // 将仓库内的 IronTime 源码接入固定的 Folia 上游快照
        resolveId(id) {
            if (id === 'lightmusic:iron-time') return ironTimeClient;
        },
        // 保留内置模组的许可，离线雾笺使用 Folia 自带的字体骨架笔画
        generateBundle() {
            if (nebbiaStrokesDisabled) this.emitFile({type: 'asset', fileName: 'nebbia-strokes.json', source: 'null'});
            this.emitFile({type: 'asset', fileName: 'licenses/pixi-52hz.txt', source: pixi52HzLicense});
            this.emitFile({type: 'asset', fileName: 'licenses/iron-time.txt', source: ironTimeLicense});
        },
        // 适配 Folia 的歌词渲染和透明背景
        transform(code, id) {
            const path = id.replaceAll('\\', '/');
            if (path.endsWith('/obs/ObsBrowserSourceApp.tsx')) {
                // 通过 Folium 原生注册表按需加载随包提供的歌词模组
                let obs = replaceRendererSource(code, "import VisualizerRenderer from '../visualizer/VisualizerRenderer';",
                    "import BaseVisualizerRenderer from '../visualizer/VisualizerRenderer';");
                obs = replaceRendererSource(obs, 'const ObsBrowserSourceApp: React.FC = () => {',
                    `type VisualizerDefinition = import('../../mods/folium/contract').FoliumVisualizerDef;
type BundledVisualizerApi = {
    env: { context: 'export' };
    registries: { visualizers: { register: (definition: VisualizerDefinition) => void } };
    theme: typeof import('../../mods/folium/sharedHelpers').FOLIUM_THEME_HELPERS;
    lyrics: typeof import('../../mods/folium/sharedHelpers').FOLIUM_LYRICS_HELPERS;
};

// Each bundled module registers once, when its style is selected for the first time.
const loadBundledRenderer = (modId: string, load: () => Promise<{ default: (api: BundledVisualizerApi) => void }>) => React.lazy(async () => {
    const [{ default: activate }, { visualizersRegistry }, { FOLIUM_THEME_HELPERS, FOLIUM_LYRICS_HELPERS }] = await Promise.all([
        load(),
        import('../../mods/folium/registries/visualizers'),
        import('../../mods/folium/sharedHelpers'),
    ]);
    activate({
        env: { context: 'export' },
        registries: {
            visualizers: {
                register: definition => { visualizersRegistry.register(modId, definition); },
            },
        },
        theme: FOLIUM_THEME_HELPERS,
        lyrics: FOLIUM_LYRICS_HELPERS,
    });
    return { default: BaseVisualizerRenderer };
});

const bundledRenderers = new Map([
    ['mod:visualizer52hz:rings', loadBundledRenderer('visualizer52hz', () => import('../../../mods/visualizer52hz/client.mjs'))],
    ['mod:iron-time:iron-time', loadBundledRenderer('iron-time', () => import('lightmusic:iron-time'))],
]);

const VisualizerRenderer: typeof BaseVisualizerRenderer = (props) => {
    const BundledRenderer = bundledRenderers.get(props.mode);
    if (!BundledRenderer) return <BaseVisualizerRenderer {...props} />;
    return (
        <React.Suspense fallback={null}>
            <BundledRenderer {...props} />
        </React.Suspense>
    );
};

const ObsBrowserSourceApp: React.FC = () => {`);
                // 等待界面字体加载后再启动画布排版，避免按后备字体测量歌词
                obs = replaceRendererSource(obs, '    const [connected, setConnected] = useState(false);',
                    `    const [connected, setConnected] = useState(false);
    const [uiFontReady, setUiFontReady] = useState(() => !document.getElementById('lightmusic-ui-font'));`);
                obs = replaceRendererSource(obs, '    useObsSourceLanguage(config?.language);',
                    `    useEffect(() => {
        const font = document.getElementById('lightmusic-ui-font')?.dataset.family;
        if (!font) return;
        let active = true;
        const finishLoading = () => {
            if (active) setUiFontReady(true);
        };
        void document.fonts.load('16px "' + font + '"').then(finishLoading, finishLoading);
        return () => { active = false; };
    }, []);

    useObsSourceLanguage(config?.language);`);
                return replaceRendererSource(obs, '    if (!config) {', '    if (!config || !uiFontReady) {');
            }
            if (path === ironTimeClient.replaceAll('\\', '/')) {
                // 暂停拖动进度时按新时间重绘，保留正常暂停时的画面
                let iron = replaceRendererSource(code,
                    'function resolveLineIndex() {\n    const hostIdx = ctx.getLineIndex();',
                    'function resolveLineIndex(hostIdx = ctx.getLineIndex()) {');
                iron = replaceRendererSource(iron,
                    'function buildCurrent(withEntry = true) {\n    const idx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex();',
                    'function buildCurrent(withEntry = true, idx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex()) {');
                iron = replaceRendererSource(iron, '  let pausedAt = 0;',
                    '  let pausedAt = 0;\n  let pausedLyricTime = 0;');
                return replaceRendererSource(iron, `        _lastShake = 'translate3d(0,0,0)';
      }
      return;
    }
    if (lastPaused) {`, `        _lastShake = 'translate3d(0,0,0)';
        pausedLyricTime = lyricTime;
      } else if (Math.abs(lyricTime - pausedLyricTime) > 0.001) {
        pausedLyricTime = lyricTime;
        pendingLineIndex = lastIndexSeen = resolveLineIndex(-1);
        finishing = false;
        clearDecay();
        fxctx.clearRect(0, 0, W, H);
        // renderLayout 复用现有行节点，跳到首句之前只需隐藏文字层。
        if (pendingLineIndex < 0) currentBox.style.visibility = 'hidden';
        renderedLineIndex = -2;
        buildCurrent(false, pendingLineIndex);
        syncLateLine(pausedAt);
        paintLyric(lyricTime, pausedAt, 0.016);
      }
      return;
    }
    if (lastPaused) {`);
            }
            if (path.endsWith('/mods/visualizer52hz/beatDetector.mjs')) {
                // 按实际频谱分辨率采样低频，供 JavaFX 的频谱驱动 52Hz 节拍
                let detector = replaceRendererSource(code,
                    `const LOW_BIN_START = 1;       // ~21 Hz per bin at the host's FFT size
const LOW_BIN_END = 12;        // up to ~260 Hz: kick and bass`,
                    `const LOW_START_HZ = 20;
const LOW_END_HZ = 260;
const NYQUIST_HZ = 22050;`);
                detector = replaceRendererSource(detector,
                    '    if (spectrum && spectrum.length > LOW_BIN_END) {\n      const count = LOW_BIN_END - LOW_BIN_START + 1;',
                    `    const binsPerHz = (spectrum?.length ?? 0) / NYQUIST_HZ;
    const firstBin = Math.max(1, Math.ceil(LOW_START_HZ * binsPerHz));
    const lastBin = Math.floor(LOW_END_HZ * binsPerHz);
    if (spectrum && lastBin >= firstBin) {
      const count = lastBin - firstBin + 1;`);
                detector = replaceRendererSource(detector, 'if (!previousBins) previousBins = new Float32Array(count);',
                    'if (previousBins?.length !== count) previousBins = new Float32Array(count);');
                return replaceRendererSource(detector, 'spectrum[LOW_BIN_START + i]', 'spectrum[firstBin + i]');
            }
            if (path.endsWith('/utils/appPlaybackHelpers.ts')) {
                // 用与字幕一致的退场时间，并且不重新激活与新句重叠的旧歌词
                const playback = replaceRendererSource(code, "import { getLineRenderHints } from './lyrics/renderHints';",
                    "import { getLineRenderEndTime, getLineRenderHints } from './lyrics/renderHints';");
                return replaceRendererSource(playback,
                    `        if (time <= (line.renderHints?.renderEndTime ?? line.endTime)) {
            return index;
        }`,
                    `        if (time <= getLineRenderEndTime(line)) {
            return index;
        }
        break;`);
            }
            if (path.endsWith('/cappella/cappellaMessageLayout.ts')) {
                let layout = replaceRendererSource(code, "import { mixColors } from '../../../utils/colorMix';",
                    "import { mixColors } from '../../../utils/colorMix';\n"
                    + "import { getContrastRatio } from '../../../utils/themeColorMath';");
                layout = replaceRendererSource(layout, 'export const getBubbleColors =',
                    `// 对比度不足时选取更清晰的黑色或白色文字
const getBubbleTextColor = (preferred: string, background: string) => {
    if (getContrastRatio(preferred, background) >= 4.5) return preferred;
    return getContrastRatio('#000000', background) >= getContrastRatio('#ffffff', background)
        ? '#000000' : '#ffffff';
};

export const getBubbleColors =`);
                layout = replaceRendererSource(layout,
                    `    if (message.side === 'right') {
        return {
            backgroundColor: mixColors(theme.accentColor, theme.primaryColor, 0.18, 0.94),`,
                    `    if (message.side === 'right') {
        const backgroundColor = mixColors(theme.accentColor, theme.primaryColor, 0.18, 0.94);
        return {
            backgroundColor,`);
                layout = replaceRendererSource(layout, 'textColor: theme.backgroundColor,',
                    'textColor: getBubbleTextColor(theme.backgroundColor, backgroundColor),');
                layout = replaceRendererSource(layout,
                    `    return {
        backgroundColor: mixColors(theme.secondaryColor, theme.accentColor, accentMix, 1),`,
                    `    const backgroundColor = mixColors(theme.secondaryColor, theme.accentColor, accentMix, 1);
    return {
        backgroundColor,`);
                return replaceRendererSource(layout, 'textColor: theme.primaryColor,',
                    'textColor: getBubbleTextColor(theme.primaryColor, backgroundColor),');
            }
            if (path.endsWith('/cappella/cappellaBubbleMetrics.ts')) {
                const metrics = replaceRendererSource(code, 'const getBubbleMetricsCacheKey =',
                    `const bubbleLineKeys = new WeakMap<Line, number>();
let nextBubbleLineKey = 0;

// 按歌词行区分缓存，避免换歌后复用时间轴相同的旧气泡
const getBubbleLineKey = (line: Line) => {
    let key = bubbleLineKeys.get(line);
    if (key === undefined) {
        key = ++nextBubbleLineKey;
        bubbleLineKeys.set(line, key);
    }
    return key;
};

const getBubbleMetricsCacheKey =`);
                return replaceRendererSource(metrics, '    line.startTime,\n    line.endTime,',
                    '    getBubbleLineKey(line),\n    line.startTime,\n    line.endTime,');
            }
            if (path.endsWith('/cappella/cappellaReveal.ts')) {
                // 逐字淡入和气泡测量使用同一组字素，保留组合字符后的全部歌词
                return replaceRendererSource(code, 'const characters = Array.from(line.fullText);',
                    'const characters = getLineCharacters(line);');
            }
            if (path.endsWith('/monet/VisualizerMonet.tsx')) {
                // 窄窗口保留右侧专辑封面，并随窗口缩小封面栏和文字留白
                let monet = replaceRendererSource(code,
                    'hidden min-w-0 items-center justify-center overflow-visible px-3 md:flex select-none',
                    'flex min-w-0 items-center justify-center overflow-visible px-3 select-none');
                monet = replaceRendererSource(monet, 'clamp(220px, 28vw, ${portraitMaxPx}px)',
                    'clamp(min(220px, 36vw), 28vw, ${portraitMaxPx}px)');
                const portraitWidth = 'clamp(210px, 26vw, ${portraitInnerMaxPx}px)';
                const responsiveWidth = 'clamp(min(210px, 33vw), 26vw, ${portraitInnerMaxPx}px)';
                monet = replaceRendererSource(monet, portraitWidth, responsiveWidth);
                return replaceRendererSource(monet, portraitWidth, responsiveWidth);
            }
            if (path.endsWith('/visualizer/GlowWord.tsx')) {
                // 流光和云阶在暂停或定位后挂载时，也按当前播放时间初始化逐词状态
                let word = replaceRendererSource(code,
                    "    const [status, setStatus] = useState<'waiting' | 'active' | 'passed'>('waiting');\n", '');
                word = replaceRendererSource(word, '    const activeEndTime = getGlowWordActiveEndTime(word, renderProfile);',
                    `    const activeEndTime = getGlowWordActiveEndTime(word, renderProfile);
    const resolveStatus = (time: number) => {
        if (time > activeEndTime) return 'passed';
        if (time >= word.startTime - renderProfile.wordLookahead) return 'active';
        return 'waiting';
    };
    const [status, setStatus] = useState(() => resolveStatus(currentTime.get()));`);
                return replaceRendererSource(word, `        let newStatus: 'waiting' | 'active' | 'passed' = 'waiting';
        if (latest >= word.startTime - renderProfile.wordLookahead && latest <= activeEndTime) {
            newStatus = 'active';
        } else if (latest > activeEndTime) {
            newStatus = 'passed';
        }`, '        const newStatus = resolveStatus(latest);');
            }
            if (path.endsWith('/partita/PartitaChunk.tsx')) {
                // 云阶的歌词分组从当前进度开始显示，保持分组和逐词状态一致
                let chunk = replaceRendererSource(code,
                    "    const [chunkStatus, setChunkStatus] = useState<'waiting' | 'active' | 'passed'>('waiting');\n\n", '');
                chunk = replaceRendererSource(chunk,
                    '    const chunkEndTime = getGlowWordActiveEndTime(chunkWords[chunkWords.length - 1], renderProfile);',
                    `    const chunkEndTime = getGlowWordActiveEndTime(chunkWords[chunkWords.length - 1], renderProfile);
    const resolveChunkStatus = (time: number) => {
        if (time > chunkEndTime) return 'passed';
        if (time >= chunkStartTime - renderProfile.wordLookahead) return 'active';
        return 'waiting';
    };
    const [chunkStatus, setChunkStatus] = useState(() => resolveChunkStatus(currentTime.get()));`);
                return replaceRendererSource(chunk, `        let newStatus: 'waiting' | 'active' | 'passed' = 'waiting';
        if (latest >= chunkStartTime - renderProfile.wordLookahead && latest <= chunkEndTime) {
            newStatus = 'active';
        } else if (latest > chunkEndTime) {
            newStatus = 'passed';
        }`, '        const newStatus = resolveChunkStatus(latest);');
            }
            if (path.endsWith('/sonnet/createSonnetPixiRuntime.ts')) {
                const cover = '        if (!this.swapCover) {';
                return replaceRendererSource(code, cover, '        if (this.options.transparentBackground) return;\n\n' + cover);
            }
            if (path.endsWith('/tempera/VisualizerTempera.tsx')) {
                const host = 'ref={hostRef} className="absolute inset-0 z-10" aria-hidden="true"';
                // 合成时让色块和转场透出主界面，反色着色器仍读取原始绘制结果
                return replaceRendererSource(code, host,
                    'ref={hostRef} className="absolute inset-0 z-10" aria-hidden="true"\n'
                    + '                    data-transparent-background={props.background?.transparent}\n'
                    + '                    style={props.background?.transparent ? { opacity: 0.84 } : undefined}');
            }
            if (path.endsWith('/tempera/temperaSceneBuilder.ts')) {
                // 网点与构图保留，纸底和会给透明像素加色的暗角按透明模式关闭
                let scene = replaceRendererSource(code, 'paperWash.visible = tuning.showBlocks;',
                    "const transparentBackground = options.host.dataset.transparentBackground === 'true';\n"
                    + '    paperWash.visible = tuning.showBlocks && !transparentBackground;');
                scene = replaceRendererSource(scene, 'const blocks = buildTemperaBlocks(pixi, {',
                    'const blocks = buildTemperaBlocks(pixi, {\n            transparentBackground,');
                scene = replaceRendererSource(scene, 'export interface TemperaCreditsOptions {',
                    'export interface TemperaCreditsOptions {\n    transparentBackground?: boolean;');
                scene = replaceRendererSource(scene, '    container.addChild(drawPolygonFill(\n        pixi,\n        rectPolygon(-halfWidth',
                    '    if (!options.transparentBackground) container.addChild(drawPolygonFill(\n        pixi,\n        rectPolygon(-halfWidth');
                return replaceRendererSource(scene, 'applyTemperaScenePostProcess(pixi, container, tuning,',
                    'applyTemperaScenePostProcess(pixi, container, transparentBackground ? { ...tuning, postProcessVignette: 0 } : tuning,');
            }
            if (path.endsWith('/tempera/temperaBlocks.ts')) {
                let blocks = replaceRendererSource(code, 'export interface TemperaBlocksOptions {',
                    'export interface TemperaBlocksOptions {\n    transparentBackground?: boolean;');
                // 识别覆盖整个视口的实底，保留有开孔的构图、网点和非全屏色块
                blocks = replaceRendererSource(blocks, '        items.push({', `        const paint = node.context.instructions[0];
        const covers = (x: number, y: number) => node.containsPoint({ x: x - node.x, y: y - node.y });
        const { width, height } = options;
        const transparentGround = options.transparentBackground && !parent && node.context.instructions.length === 1
            && paint?.action === 'fill' && !paint.data.hole
            && covers(0, 0) && covers(width, 0) && covers(0, height) && covers(width, height) && covers(width / 2, height / 2);
        items.push({`);
                return replaceRendererSource(blocks, 'baseAlpha: blockOptions.alpha ?? 1,',
                    'baseAlpha: transparentGround ? 0 : (blockOptions.alpha ?? 1),');
            }
            if (path.endsWith('/tempera/temperaCreditsLayer.ts')) {
                const credits = replaceRendererSource(code, 'export interface TemperaCreditsBuildInput {',
                    'export interface TemperaCreditsBuildInput {\n    transparentBackground?: boolean;');
                return replaceRendererSource(credits, 'return buildTemperaCreditsPoster(this.pixi, {',
                    'return buildTemperaCreditsPoster(this.pixi, {\n            transparentBackground: input.transparentBackground,');
            }
            if (path.endsWith('/tempera/createTemperaPixiRuntime.ts')) {
                return replaceRendererSource(code, 'return this.creditsLayer.build({',
                    'return this.creditsLayer.build({\n'
                    + "            transparentBackground: this.options.host.dataset.transparentBackground === 'true',");
            }
            if (path.endsWith('/lumiere/VisualizerLumiere.tsx')) {
                const host = 'ref={hostRef} className="absolute inset-0 z-10" aria-hidden="true"';
                return replaceRendererSource(code, host,
                    'ref={hostRef} className="absolute inset-0 z-10" aria-hidden="true"\n'
                    + '                    data-transparent-background={props.background?.transparent}');
            }
            if (path.endsWith('/lumiere/createLumierePixiRuntime.ts')) {
                return replaceRendererSource(code, 'new LumiereDarkFieldLayer(pixi)',
                    "new LumiereDarkFieldLayer(pixi, options.host.dataset.transparentBackground === 'true')");
            }
            if (path.endsWith('/lumiere/lumiereDarkField.ts')) {
                // 降低整屏暗场的遮盖度，保留照明所需的对比度和播放器背景
                const layer = replaceRendererSource(code, 'constructor(pixi: PixiModule) {',
                    'constructor(pixi: PixiModule, private readonly transparentBackground = false) {');
                return replaceRendererSource(layer, 'this.sprite.alpha = field.alpha;',
                    'this.sprite.alpha = this.transparentBackground ? field.alpha * 0.6 : field.alpha;');
            }
        },
    }],
});
