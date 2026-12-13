// Folium 模组只从随包清单加载。源文件保留原样，在构建时适配只读播放环境。
import {readFile, readdir} from 'node:fs/promises';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';

const mods = fileURLToPath(new URL('./mods/', import.meta.url));
const community = join(mods, 'community');
const lizi = join(mods, 'lizi');
export const liziPath = lizi.replaceAll('\\', '/') + '/';
export const clients = new Map();
export const notices = new Map();

// 统一校验注册 ID 和入口，构建清单仅保留可移植的元数据。
async function register(root, id, stage, license, version) {
    const mod = JSON.parse(await readFile(join(root, 'mod.json'), 'utf8'));
    if (clients.has(id) || mod.id !== id || !stage || !mod.version || mod.client !== 'client.mjs'
        || (version && mod.version !== version)) throw new Error('Invalid Folium manifest: ' + id);
    if (!notices.has(license)) throw new Error('Missing license: ' + id);
    clients.set(id, {entry: join(root, mod.client), stage, version: mod.version, license});
}

// 社区模组按来源清单加载，不扫描无关目录。
const manifest = await readFile(join(community, 'sources.json'));
notices.set('folium/sources.json', manifest);
for (const [id, source] of Object.entries(JSON.parse(manifest))) {
    const root = join(community, id);
    for (const file of await readdir(root, {recursive: true})) {
        if (/(?:LICENSE|NOTICE|OFL)/i.test(file))
            notices.set('folium/' + id + '/' + file.replaceAll('\\', '/'), await readFile(join(root, file)));
    }
    await register(root, id, source.stage, 'folium/' + id + '/LICENSE', source.version);
}

// 52Hz 随上游快照提供，IronTime 和 LIZI 保留各自的授权文件。
const rings = join(process.cwd(), 'mods/visualizer52hz');
notices.set('pixi-52hz.txt', await readFile(join(rings, 'vendor/PIXI-LICENSE')));
notices.set('folia.txt', await readFile(join(process.cwd(), 'LICENSE')));
await register(rings, 'visualizer52hz', 'rings', 'folia.txt');
const iron = join(mods, 'iron-time');
notices.set('iron-time.txt', await readFile(join(iron, 'LICENSE')));
await register(iron, 'iron-time', 'iron-time', 'iron-time.txt');
notices.set('lizi-mods.txt', await readFile(join(lizi, 'LICENSE')));
notices.set('lizi-three.txt', await readFile(join(lizi, 'THREE-LICENSE.txt')));
const folders = await readdir(lizi, {withFileTypes: true});
for (const id of folders.filter(f => f.isDirectory() && f.name.startsWith('lizi-')).map(f => f.name).sort())
    await register(join(lizi, id), id, 'stage', 'lizi-mods.txt');

const catalog = Array.from(clients, ([id, {stage, version, license}]) => [id, {stage, version, license}]);
notices.set('folium/catalog.json', JSON.stringify(Object.fromEntries(catalog), null, 2));

export function adaptVisualizer(path, code) {
    // Folium 1.x 的旧时钟和订阅方法在导出环境中没有兼容别名。
    if (/\/(miside-drop|cinerama|sweet-lyrics)\/client\.mjs$/.test(path)) {
        return code.replaceAll("ctx.currentTime.on('change', ", 'ctx.onLyricTime(')
            .replaceAll("typeof ctx.currentTime.on", "typeof ctx.onLyricTime")
            .replaceAll('ctx.currentTime', 'ctx.lyricTime')
            .replaceAll('ctx.subscribe(', 'ctx.onChange(');
    }
    if (path.endsWith('/zichao/skin.mjs')) {
        return code.replace('let.slotLive ? (state.line.upcoming.out',
            'let.slotLive && !isNull(state.line.upcoming) ? (state.line.upcoming.out');
    }
    if (path.endsWith('/visualizer-prompt/client.mjs')) {
        // 正常播放时限流，暂停、恢复和拖动进度时立即转发最终时钟。
        code = code.replace('let lastPush = 0;', 'let lastPush = 0, lastTime = -1;')
            .replace('if (now - lastPush < 100) return;',
                'if (!ctx.isPaused() && now - lastPush < 100 && Math.abs(t - lastTime) < 0.2) return; lastTime = t;')
            .replace('ctx.onChange(() => {', 'ctx.onChange(() => { lastPush = 0; time(ctx.lyricTime.get());');
        code = code.replace(/const STAGE_BASE = .*?;/, "const STAGE_BASE = 'about:blank';")
            .replace(/const FONT_CSS = [\s\S]*?const FONT_JS =/, "const FONT_CSS = '';\nconst FONT_JS =")
            .replace("'allow-scripts allow-same-origin'", "'allow-scripts'")
            .replace('frame.srcdoc = withBase(stageHtml);', () =>
                `frame.srcdoc = withBase(stageHtml.replace('<script src="./stage.js"></script>', () =>
                    '<script>' + stageCode.replace(/<\\/script/gi, '<\\\\/script') + '</script>'));`);
        return "import stageCode from './stage/stage.js?raw';\n" + code;
    }
    if (path.endsWith('/visualizer-kinetic/client.mjs')) {
        code = code.replace("import { mountEditorOverlay } from './editorPage.mjs';",
            "const mountEditorOverlay = () => {};")
            .replace(/const JIZURA_BASE = .*?;/, "const JIZURA_BASE = 'about:blank';")
            .replace(/enginePromise \?\?= fetch\([\s\S]*?\.then\(\(code\)/,
                "enginePromise ??= Promise.resolve(engineCodeSource).then((code)")
            .replace('return installOmakaseChip(folium);', 'return () => {};');
        return "import engineCodeSource from './jizura/jizura.engine.js?raw';\n" + code;
    }
    return code;
}
