// Modified for LightMusic on 2026-12-08. See README.md and the retained Folia license.
import {clients, notices, adaptVisualizer, liziPath} from './visualizers.mjs';
import {join} from 'node:path';
import {pathToFileURL} from 'node:url';

const source = process.cwd();
const outDir = process.argv[2];
const vite = await import(pathToFileURL(join(source, 'node_modules/vite/dist/node/index.js')).href);
const nebbiaStrokesDisabled = ['off', '0', 'false'].includes((process.env.FOLIA_NEBBIA_STROKES ?? '').toLowerCase());
// 上游实现变化时让构建报错，以免丢失与播放器的适配
function replaceRendererSource(code, target, replacement) {
    if (!code.includes(target)) throw new Error(`Folia renderer changed around ${target}`);
    return code.replace(target, replacement);
}

// 进度跳转时丢弃旧句粒子，按目标时间重新定位字形和镜头。
function patchLiziParticles(code) {
    const marker = 'export default ';
    const start = code.indexOf(marker) + marker.length;
    let html = JSON.parse(code.slice(start).trimEnd().replace(/;$/, '')).replaceAll('\r\n', '\n');
    // 画布宽度决定字形采样范围，变更尺寸后在下一帧一并重排当前句和预备句。
    html = replaceRendererSource(html, 'function resize() {', `let layoutChanged = false;
function resize() {
  if (W !== innerWidth || H !== innerHeight) layoutChanged = true;`);
    html = replaceRendererSource(html, "addEventListener('resize', () => { resize(); buildAnchors(); });",
        "addEventListener('resize', resize);");
    html = replaceRendererSource(html, 'const anchors = [];', `// 只采用已经完成字形布局的镜头落点。
function focusAnchor(anchor, immediate = false) {
  if (![anchor.x, anchor.y, anchor.z].every(Number.isFinite) || anchor.z <= 0) return;
  cam.tx = anchor.x; cam.ty = anchor.y; cam.tz = anchor.z;
  if (immediate) {
    cam.x = cam.tx; cam.y = cam.ty; cam.z = cam.tz;
  }
}

const anchors = [];`);
    html = replaceRendererSource(html, '    cam.tx = a.x; cam.ty = a.y; cam.tz = a.z;', '    focusAnchor(a);');
    html = replaceRendererSource(html,
        "    if (T < lastT - 0.6) { curIdx = -1; brewIdx = -1; phase = 'idle'; }", `    const seeking = lastT >= 0
      && (layoutChanged || Math.abs(T - lastT) > 0.6 || (curIdx >= 0 && T < lines[curIdx].t));
    layoutChanged = false;
    if (seeking) {
      mode.fill(0);
      shocks.length = 0;
      curIdx = -1;
      brewIdx = -1;
      phase = 'idle';
      buildAnchors();
      if (T < lines[0].t) {
        cam.x = cam.tx = 0; cam.y = cam.ty = 0; cam.z = cam.tz = 1;
      }
    }`);
    html = replaceRendererSource(html,
        '      for (let i = 0; i < N; i++) if (mode[i] === 2) { mode[i] = 1; promoted++; }',
        `      for (let i = 0; i < N; i++) {
        if (mode[i] !== 2) continue;
        if (brewIdx === ci) { mode[i] = 1; promoted++; }
        else mode[i] = 0;
      }`);
    html = replaceRendererSource(html,
        '        cam.tx = a.x; cam.ty = a.y; cam.tz = a.z;   // 镜头啪地切过去',
        `        focusAnchor(a, seeking);
        if (seeking) {
          // 跳转时立即摆好已经唱到的字，尚未唱到的粒子继续按时间入场。
          for (let i = 0; i < N; i++) {
            if (mode[i] !== 1 || T < startAt[i]) continue;
            px[i] = tx[i]; py[i] = ty[i];
            vx[i] = 0; vy[i] = 0;
          }
        }`);
    return code.slice(0, start) + JSON.stringify(html) + ';\n';
}

await vite.build({
    root: source,
    configFile: join(source, 'vite.config.ts'),
    build: {outDir},
    plugins: [{
        name: 'lightmusic-lyrics',
        enforce: 'pre',
        // 将仓库内的模组入口提供给固定的 Folia 上游快照
        resolveId(id) {
            if (id.startsWith('lightmusic:')) return clients.get(id.slice('lightmusic:'.length))?.entry;
        },
        // 保留内置模组的许可，离线雾笺使用 Folia 自带的字体骨架笔画
        generateBundle() {
            for (const [file, source] of notices)
                this.emitFile({type: 'asset', fileName: 'licenses/' + file, source});
            if (nebbiaStrokesDisabled) this.emitFile({type: 'asset', fileName: 'nebbia-strokes.json', source: 'null'});
        },
        // 适配 Folia 的歌词渲染和透明背景
        transform(code, id) {
            const path = id.replaceAll('\\', '/');
            if (path.includes('/folia/mods/community/') && path.endsWith('.mjs')) return adaptVisualizer(path, code);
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
    // 每个场景只读默认选项，播放期间的数据局限在当前模组的内存中。
    const values = new Map<string, unknown>();
    const noop = () => {};
    await activate({
        env: { context: 'export' },
        log: console,
        events: { on: () => noop },
        storage: {
            get: async (key: string) => values.get(key),
            set: async (key: string, value: unknown) => { values.set(key, value); },
            delete: async (key: string) => { values.delete(key); },
        },
        registries: {
            visualizers: {
                register: definition => visualizersRegistry.register(modId, definition),
            },
            commands: { register: () => noop },
            settingsSections: {
                register: ({settings}) => {
                    const defaults = Object.fromEntries(settings.map(item => [item.key, item.defaultValue]));
                    if (modId === 'huajian') Object.assign(defaults, {ai: false, prefetch: false});
                    return { settings: {get: () => defaults, onChange: () => noop} };
                },
            },
        },
        theme: FOLIUM_THEME_HELPERS,
        lyrics: FOLIUM_LYRICS_HELPERS,
    });
    return { default: BaseVisualizerRenderer };
});

const bundledRenderers = new Map([
${Array.from(clients, ([id, {stage}]) =>
                        `    [${JSON.stringify(`mod:${id}:${stage}`)}, loadBundledRenderer(${JSON.stringify(id)}, () => import(${JSON.stringify(`lightmusic:${id}`)}))],`
                    ).join('\n')}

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
            if (path.startsWith(liziPath) && path.endsWith('/client.mjs')) {
                // 等内嵌文档装好消息监听器再送首批歌词，避免加载较慢时丢掉 init。
                let client = replaceRendererSource(code.replaceAll('\r\n', '\n'), `    frame.srcdoc = html;
    root.appendChild(frame);
    container.appendChild(root);

    let started = false;
`, '');
                client = replaceRendererSource(client, `    const start = () => {
        if (started) return;
        started = true;
        send('init', initPayload());
    };

    frame.addEventListener('load', () => {
        setTimeout(start, 60);
    });
    const fallbackStart = setTimeout(start, 700);

    const onMessage = (event) => {
        if (event.source !== frame.contentWindow) return;
        const data = event.data;
        if (!data || data.__c100 !== 1) return;
        if (data.type === 'ready') start();
    };
    window.addEventListener('message', onMessage);`, `    container.appendChild(root);
    // 初次挂载和切换样式时，等宿主有可用尺寸再初始化舞台。
    const mountStage = new ResizeObserver(() => {
        if (!root.isConnected || !root.clientWidth || !root.clientHeight) return;
        mountStage.disconnect();
        frame.addEventListener('load', () => send('init', initPayload()), { once: true });
        frame.srcdoc = html;
        root.appendChild(frame);
    });
    mountStage.observe(root);`);
                // 重建纹理期间让旧画面随视口伸缩，避免上一帧的像素尺寸留下空白。
                if (/\/lizi-(510|542|628)-[^/]+\/client\.mjs$/.test(path)) {
                    client = replaceRendererSource(client, 'html,body{background:transparent!important}',
                        'html,body{background:transparent!important}#cv,#bolt{width:100%!important;height:100%!important}');
                }
                return replaceRendererSource(client,
                    "        clearTimeout(fallbackStart);\n        window.removeEventListener('message', onMessage);\n",
                    "        mountStage.disconnect();\n");
            }
            if (path === liziPath + 'lizi-510-blockwall/stage.mjs') {
                // 积木字墙的正面全景按水平视角留出边距，保留其他机位的构图。
                const position = 'var a = cam.angle, rad = cam.radius, hy = cam.height;';
                return replaceRendererSource(code, position, position
                    + " if (P.camMode === 'lock' && P.shot === 'front') {"
                    + " var span = Math.max(wallW, wall && wall.rowW[S.idx] || 0);"
                    + " rad = Math.max(rad, span / (2 * Math.tan(cam.fov * Math.PI / 360) * aspect * 0.88) + rowH * 0.5); }");
            }
            if (path.startsWith(liziPath + 'lizi-0') && path.endsWith('/stage.mjs')) {
                // 场景在布局完成或窗口恢复前可能拿到零尺寸，暂缓字形采样。
                const frame = 'function frame(nowMs) {';
                const stage = replaceRendererSource(code, frame,
                    frame + '\\n  if (innerWidth < 1 || innerHeight < 1) { requestAnimationFrame(frame); return; }'
                    + '\\n  if (W !== innerWidth || H !== innerHeight) resize();');
                if (path.endsWith('/lizi-001-particles/stage.mjs')) return patchLiziParticles(stage);
                if (path.endsWith('/lizi-031-cube/stage.mjs')) {
                    // 跳转时取消旧句尚未结束的翻面，暂停时让当前歌词面朝镜头。
                    let cube = replaceRendererSource(stage, 'if (T < lastT - 0.6) {',
                        'const seeking = lastT >= 0 && (Math.abs(T - lastT) > 0.6 || (curIdx >= 0 && T < lines[curIdx].t)); if (seeking) {');
                    cube = replaceRendererSource(cube, 'if (!spin) startSpin(fi, 0.6);',
                        'if (seeking || !playing) { spin = null; fadeFace = -1; rotX = FACES[fi].tx; rotY = FACES[fi].ty; } else if (!spin) startSpin(fi, 0.6);');
                    cube = replaceRendererSource(cube, 'if (nx < lines.length && brewIdx !== nx)',
                        'if (playing && nx < lines.length && brewIdx !== nx)');
                    return replaceRendererSource(cube, 'if (spin) {', 'if (spin && playing) {');
                }
                // 电蚀刻痕的状态探针引用了不存在的镜头属性。
                return path.endsWith('/lizi-067-etch/stage.mjs')
                    ? replaceRendererSource(stage, ', rot: +cam.rot.toFixed(3)', '') : stage;
            }
            if (path === clients.get('iron-time').entry.replaceAll('\\', '/')) {
                // 暂停拖动进度时按新时间重绘，保留正常暂停时的画面
                let iron = replaceRendererSource(code,
                    '    function resolveLineIndex() {\n        const hostIdx = ctx.getLineIndex();',
                    '    function resolveLineIndex(hostIdx = ctx.getLineIndex()) {');
                iron = replaceRendererSource(iron,
                    '    function buildCurrent(withEntry = true) {\n        const idx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex();',
                    '    function buildCurrent(withEntry = true, idx = ctx.staticMode && ctx.staticLineIndex != null ? ctx.staticLineIndex : resolveLineIndex()) {');
                iron = replaceRendererSource(iron, '    let pausedAt = 0;',
                    '    let pausedAt = 0;\n    let pausedLyricTime = 0;');
                // 缩放会重建文字节点，暂停时需要主动补绘一次。
                iron = replaceRendererSource(iron, '        if (!disposed) resize(false);',
                    `        if (disposed) return;
        const paused = !ctx.staticMode && ctx.isPaused?.();
        if (paused) lyricTime = readT() ?? lyricTime;
        resize(false);
        if (paused) paintLyric(lyricTime, pausedAt || performance.now(), 0.016);`);
                iron = replaceRendererSource(iron, 'ctx.staticLineIndex : resolveLineIndex();\n        finishing = false;',
                    'ctx.staticLineIndex : resolveLineIndex(ctx.isPaused?.() ? -1 : ctx.getLineIndex());\n        finishing = false;');
                iron = replaceRendererSource(iron, 'buildCurrent(!!withEntry);', 'buildCurrent(!!withEntry, lineIdx);');
                return replaceRendererSource(iron, `                _lastShake = 'translate3d(0,0,0)';
            }
            return;
        }
        if (lastPaused) {`, `                _lastShake = 'translate3d(0,0,0)';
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
                // 按实际频谱分辨率采样低频，为 52Hz 提供节拍数据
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
