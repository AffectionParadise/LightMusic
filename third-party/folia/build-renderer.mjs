import {join} from 'node:path';
import {pathToFileURL} from 'node:url';

const source = process.cwd();
const outDir = process.argv[2];
const vite = await import(pathToFileURL(join(source, 'node_modules/vite/dist/node/index.js')).href);
const nebbiaStrokesDisabled = ['off', '0', 'false'].includes((process.env.FOLIA_NEBBIA_STROKES ?? '').toLowerCase());

// 上游实现变化时让构建报错，以免打包失去透明背景的渲染器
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
        // 离线构建的雾笺使用 Folia 自带的字体骨架笔画
        generateBundle() {
            if (nebbiaStrokesDisabled) this.emitFile({type: 'asset', fileName: 'nebbia-strokes.json', source: 'null'});
        },
        // 保留 Folia 的前景效果，让透明模式透出播放器背景
        transform(code, id) {
            const path = id.replaceAll('\\', '/');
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
