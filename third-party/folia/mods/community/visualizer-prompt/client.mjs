// mods/visualizer-prompt/client.mjs
// 提示词：一句一个小窗，逐词打字并划下划线，镜头跟着唱到的位置推近、横移。
//
// 这个样式在 Folia 里原本是内建模式（src/components/visualizer/prompt），视觉与排版
// 全部留在原实现里，模组只做两件事：
//   1. 建一个 iframe 装舞台页（页面由 rolldown 把 Pixi 运行时打成单文件 stage/stage.js）；
//   2. 把歌词、主题、种子与播放时间推给它，播放中每秒十次足够 —— 页面自己按时钟外推。
//
// 坑：folia-mod:// 只放行 .js / .mjs，iframe.src 直接指 index.html 会 403。
// 所以页面本体由 promptPage.mjs 带进来塞 srcdoc，<base> 负责让 ./stage.js 找得到。

import {stageHtml} from './promptPage.mjs';
import {clearFont, loadFont, pickFont, readFontMeta} from './fontFile.mjs';

/** 页内相对资源的落点：模组自己目录下的 stage/。 */
const STAGE_BASE = new URL('./stage/', import.meta.url).href;
const STAGE_SOURCE = 'folia-prompt';
const STAGE_READY = 'jizura-prompt-stage';

/**
 * 舞台里能真正用上的衬线字体。
 *
 * Folia 自己的主体用的是 'Folia Noto Serif SC'（index.css 里挂在 CDN 上的 woff2），
 * 但那是宿主文档的 @font-face，iframe 看不到；手机系统又基本没有思源宋体/宋体，
 * 于是「改成宋体」在手机上看不出变化。这里把同一份字体在舞台页里再挂一次。
 */
const FOLIA_SERIF_FAMILY = 'Folia Noto Serif SC';
const SERIF_CDN = 'https://cdn.jsdmirror.cn/npm/@fontsource/noto-serif-sc@5.2.9/files/noto-serif-sc-chinese-simplified-';
const FONT_CSS = `<style>
@font-face{font-family:'${FOLIA_SERIF_FAMILY}';font-style:normal;font-weight:400;font-display:swap;src:url('${SERIF_CDN}400-normal.woff2') format('woff2');}
@font-face{font-family:'${FOLIA_SERIF_FAMILY}';font-style:normal;font-weight:500;font-display:swap;src:url('${SERIF_CDN}500-normal.woff2') format('woff2');}
@font-face{font-family:'${FOLIA_SERIF_FAMILY}';font-style:normal;font-weight:700;font-display:swap;src:url('${SERIF_CDN}500-normal.woff2') format('woff2');}
</style>`;

/** 舞台页里的字体接收器：字节直接建 FontFace，成功后回执。 */
const FONT_JS = `<script>
window.addEventListener('message', function (event) {
    var data = event.data || {};
    if (data.source !== 'folia-prompt' || data.type !== 'font' || !data.buffer) return;
    try {
        var face = new FontFace(data.family, data.buffer);
        document.fonts.add(face);
        face.load().then(function () {
            parent.postMessage({ source: 'jizura-prompt-stage', type: 'font-ready', family: data.family }, '*');
        }).catch(function () {
            parent.postMessage({ source: 'jizura-prompt-stage', type: 'font-fail', family: data.family }, '*');
        });
    } catch (error) {
        parent.postMessage({ source: 'jizura-prompt-stage', type: 'font-fail', family: data.family }, '*');
    }
});
</script>`;

/** srcdoc 没有自己的地址，相对路径只能靠 <base> 指路。 */
const withBase = (html) => {
    const tag = `<base href="${STAGE_BASE}">${FONT_CSS}${FONT_JS}`;
    if (/<head[^>]*>/i.test(html)) return html.replace(/<head[^>]*>/i, (match) => match + tag);
    return tag + html;
};

/** 通用族名注册不进 Pixi，得跳过。 */
const GENERIC_FONTS = new Set([
    'serif', 'sans-serif', 'monospace', 'cursive', 'fantasy', 'system-ui',
    'ui-serif', 'ui-sans-serif', 'ui-monospace', 'ui-rounded', 'emoji', 'math', 'fangsong',
    'inherit', 'initial', 'unset', 'revert',
]);

/** 认得出「这些名字在手机上一定不存在」，统一落到舞台里挂好的衬线字体。 */
const SERIF_NAMES = new Set([
    'noto serif cjk sc', 'source han serif sc', 'songti sc', 'stsong', 'simsun',
    'noto serif jp', 'source han serif jp', 'yu mincho', 'ms pmincho',
    '獅尾四季春加糖sc', 'iowan old style', 'georgia', 'times new roman',
]);

const pickConcrete = (stack) => String(stack || '')
    .split(',')
    .map((token) => token.replace(/["']/g, '').trim())
    .filter(Boolean)
    .find((name) => !GENERIC_FONTS.has(name.toLowerCase())) || '';

/**
 * 这一份主题最终该用哪个字体族名。
 *
 * - 用户在模组设置里自己选了字体文件：直接用那一份（字节另补进舞台）；
 * - 主题指向 Folia 的「上传字体」：那是宿主私有存储里的东西，模组不再去读，按没选处理；
 * - 衬线：主题栈里第一个真字体名（獅尾四季春/思源宋体/宋体…）手机上都没有，换成 Folia 自带的那份；
 * - 其余（黑体/等宽/自定义系统字体）：原样用，黑体在安卓上有 Noto Sans CJK 兜着。
 */
const fontFamilyFor = (folium, theme, ownFont) => {
    if (ownFont?.family) return ownFont.family;
    if (!theme) return '';
    const raw = String(theme.fontFamily || '').trim();
    if (raw) {
        if (raw.toLowerCase().startsWith('foliauploadedlyricsfont')) return '';
        if (theme.fontStyle === 'serif' || SERIF_NAMES.has(raw.toLowerCase())) return FOLIA_SERIF_FAMILY;
        return raw;
    }
    if (theme.fontStyle === 'serif') return FOLIA_SERIF_FAMILY;
    let concrete = '';
    try {
        concrete = pickConcrete(folium.theme.resolveFontStack(theme));
    } catch {
        concrete = '';
    }
    if (concrete && SERIF_NAMES.has(concrete.toLowerCase())) return FOLIA_SERIF_FAMILY;
    return concrete;
};

/** 字体栈前面补上最终选定的族名，让舞台的第一顺位一定是它。 */
const effectiveTheme = (folium, theme, ownFont) => {
    if (!theme) return theme;
    const family = fontFamilyFor(folium, theme, ownFont);
    if (!family) return theme;
    const rest = (theme.fontFamilyStack || []).filter((name) => name && name !== family);
    return {...theme, fontFamily: family, fontFamilyStack: [family, ...rest]};
};

/** 把自选字体字节转给舞台页（ArrayBuffer 可转移，不做 base64）；页面自己建 FontFace。 */
const injectFont = (frame, font) => {
    if (!font?.buffer) return false;
    try {
        // 舞台 iframe 是 sandbox="allow-scripts"，这里不能再摸它的 document，只能走消息。
        frame.contentWindow?.postMessage(
            {source: STAGE_SOURCE, type: 'font', family: font.family, buffer: font.buffer},
            '*',
            [font.buffer],
        );
        return true;
    } catch (error) {
        console.warn('[prompt] 字体字节转发失败', error);
        return false;
    }
};

/** 只带引擎读得到的纯数据：结构化克隆不接受实例与函数。 */
const plainLine = (line) => ({
    fullText: line.fullText,
    startTime: line.startTime,
    endTime: line.endTime,
    words: (line.words || []).map((word) => ({
        text: word.text,
        startTime: word.startTime,
        endTime: word.endTime,
        wordSegments: word.wordSegments,
    })),
    renderHints: line.renderHints ? {
        rawDuration: line.renderHints.rawDuration,
        timingClass: line.renderHints.timingClass,
        renderEndTime: line.renderHints.renderEndTime,
        lineTransitionMode: line.renderHints.lineTransitionMode,
        wordRevealMode: line.renderHints.wordRevealMode,
    } : null,
    translation: line.translation,
    romanization: line.romanization,
    wordSegments: line.wordSegments,
    isChorus: line.isChorus,
});

const themePayload = (theme) => (theme ? {
    name: theme.name,
    backgroundColor: theme.backgroundColor,
    primaryColor: theme.primaryColor,
    secondaryColor: theme.secondaryColor,
    accentColor: theme.accentColor,
    fontStyle: theme.fontStyle,
    fontFamily: theme.fontFamily,
    fontFamilyStack: theme.fontFamilyStack,
    fontWeight: theme.fontWeight,
    animationIntensity: theme.animationIntensity,
    wordColors: theme.wordColors,
    isDaylight: theme.isDaylight,
} : null);

/**
 * 当前这一份舞台的桥（样式设置面板里要它来把刚选好的字体补进舞台）。
 * 样式没挂载时（不在播放页）是 null。
 */
let stageBridge = null;

/**
 * @param {import('../folia').FoliumClientApi} folium
 * @param {HTMLElement} container
 * @param {import('../folia').FoliumStageContext} ctx
 */
const mountPrompt = async (folium, container, ctx) => {
    const wrap = document.createElement('div');
    wrap.style.cssText = 'position:absolute;inset:0;overflow:hidden;';
    container.appendChild(wrap);

    // 拼串与 Pixi 启动都要时间，先给一行占位，别整块空着。
    const placeholder = document.createElement('div');
    placeholder.textContent = '提示词';
    placeholder.style.cssText = 'position:absolute;inset:0;display:flex;align-items:center;justify-content:center;'
        + 'font:12px/1.6 system-ui,sans-serif;letter-spacing:.32em;opacity:.3;pointer-events:none;';
    wrap.appendChild(placeholder);

    const frame = document.createElement('iframe');
    frame.title = '提示词';
    // 画面不吃点击：播放页的按钮得能按到。
    frame.style.cssText = 'position:absolute;inset:0;width:100%;height:100%;border:0;pointer-events:none;background:transparent;';
    // 纯渲染页：拿不到宿主 origin、读不到宿主存储；字体与歌词全走 postMessage。
    frame.setAttribute('sandbox', 'allow-scripts allow-same-origin');
    // 舞台脚本先读回来，再一次性塞进 srcdoc：沙箱页拿不到外部脚本。
    frame.srcdoc = withBase(stageHtml);
    frame.addEventListener('load', () => placeholder.remove());
    wrap.appendChild(frame);

    const disposers = [];
    let ready = false;
    let lastPush = 0;
    /** 用户在模组设置里自己选的字体（授权还原后拿到的字节），读到后转到舞台里注册。 */
    let ownFont = null;
    /** 舞台还没起来时先记着，boot 之后再发。 */
    let pendingFont = null;

    const post = (message) => {
        frame.contentWindow?.postMessage({source: STAGE_SOURCE, ...message}, '*');
    };

    /** 把字体字节送进舞台；没就绪就挂起，等 boot。 */
    const sendFont = (font) => {
        if (!font?.buffer) return;
        if (!ready) {
            pendingFont = font;
            return;
        }
        injectFont(frame, font);
    };

    /** 舞台就绪后把挂起的字体补发一次。 */
    const flushFont = () => {
        const font = pendingFont;
        pendingFont = null;
        if (font) injectFont(frame, font);
    };

    /**
     * 舞台每收到一份 song 就重建一整棵 Pixi 场景（多块全屏 WebGL canvas）。
     * 手机 GPU 扛不住反复重建，内容没变就别重推；时间轴另外走 time 消息。
     */
    let lastSongKey = null;
    const songKey = (lines, theme) => JSON.stringify([
        ctx.seed ?? 'prompt',
        lines.length,
        lines[0]?.fullText ?? '',
        lines[lines.length - 1]?.fullText ?? '',
        theme?.name ?? '',
        theme?.fontFamily ?? '',
        ownFont?.family ?? '',
        Boolean(ctx.staticMode),
    ]);

    const sendSong = (force = false) => {
        if (!ready) return;
        const lines = ctx.lines.map(plainLine);
        const theme = themePayload(effectiveTheme(folium, ctx.getTheme(), ownFont));
        const key = songKey(lines, theme);
        if (!force && key === lastSongKey) return;
        lastSongKey = key;
        post({
            type: 'song',
            lines,
            theme,
            seed: ctx.seed ?? 'prompt',
            // 宿主的「歌词字号」系数不在舞台上下文里，这里按 1 走（页面自身按屏宽分档）。
            fontScale: 1,
            staticMode: Boolean(ctx.staticMode),
            time: ctx.lyricTime.get(),
            playing: !ctx.isPaused(),
        });
    };

    const time = (t) => {
        if (!ready) return;
        const now = performance.now();
        // 10Hz 足够：页面自己按 clock 往前走，插值的平滑度由它负责。
        if (now - lastPush < 100) return;
        lastPush = now;
        post({type: 'time', time: t, playing: !ctx.isPaused()});
    };
    ctx.onLyricTime(time);

    const onMessage = (event) => {
        if (event.source !== frame.contentWindow) return;
        const data = event.data;
        if (!data || data.source !== STAGE_READY) return;
        if (data.type === 'boot') {
            ready = true;
            if (pendingFont) flushFont();
            sendSong(true);
            return;
        }
        if (data.type === 'font-ready') {
            // 字体真可用了：按新字形重排一次。
            sendSong(true);
            return;
        }
        if (data.type === 'font-fail') {
            console.warn('[prompt] 舞台字体注册失败：', data.family);
            return;
        }
        if (data.type === 'error') {
            console.warn('[prompt] 舞台报错：', data.message);
        }
    };
    window.addEventListener('message', onMessage);
    disposers.push(() => window.removeEventListener('message', onMessage));

    // 舞台加载完可能先发 boot（脚本在页面里就发了一次）；漏了就补一次。
    frame.addEventListener('load', () => {
        window.setTimeout(() => {
            if (!ready) {
                ready = true;
                if (pendingFont) flushFont();
                sendSong(true);
            }
        }, 400);
    });

    const applyDisplay = () => {
        frame.style.visibility = ctx.getDisplay().showText ? 'visible' : 'hidden';
    };
    applyDisplay();

    /** 主题里和字体有关的这一串：变了就重推，不能等切歌。 */
    const fontSignature = (theme) => (theme ? [
        theme.fontStyle, theme.fontFamily, theme.fontWeight,
        (theme.fontFamilyStack || []).join('|'),
    ].join('~') : '');
    let lastFontSignature = fontSignature(ctx.getTheme());

    /** 读一次自选字体并转到舞台；换字体、刚选完都走这里。 */
    const ensureFont = () => loadFont(folium).then((font) => {
        ownFont = font || null;
        if (ownFont) sendFont(ownFont);
        return ownFont;
    }).catch((error) => {
        console.warn('[prompt] 读取自选字体失败', error);
        return ownFont;
    });

    ctx.onChange(() => {
        applyDisplay();
        const next = fontSignature(ctx.getTheme());
        if (next !== lastFontSignature) {
            lastFontSignature = next;
            // 主题字体变了：把字节补齐再重推整份（这次拿的是真字形）。
            ensureFont().then(() => sendSong(true));
        }
    });

    // 启动时若已选过字体文件：先把字节挂进舞台，再推整份。
    ensureFont().then(() => {
        if (ready) sendSong();
    });

    // 设置面板里刚换完字体：舞台那边补 @font-face，然后重推。
    const bridge = {
        setFont: (font) => {
            ownFont = font || null;
            sendFont(ownFont);
            // 字体真注册好之后会回 font-ready，那边再重推一次；这里先按新族名推一版。
            sendSong(true);
        },
    };
    stageBridge = bridge;

    // 歌词换了（同一首歌重新解析、加翻译）：重推一次整份。
    const reload = () => sendSong(true);
    if (typeof folium.events?.on === 'function') {
        const off = folium.events.on('lyrics.loaded', reload);
        if (typeof off === 'function') disposers.push(off);
    }

    return () => {
        disposers.forEach((fn) => {
            try {
                fn();
            } catch { /* 忽略 */
            }
        });
        if (stageBridge === bridge) stageBridge = null;
        wrap.remove();
    };
};

/** @param {import('../folia').FoliumClientApi} folium */
export default function activate(folium) {

    // 设置面板：宿主本来在这里渲染一排设置项；这里只放「歌词字体」这一段。
    // settingsPanel 只替换渲染，schema 仍要宿主校验，所以留一个不参与交互的字段占位。
    const settingsPanel = (container) => {
        const box = document.createElement('div');
        box.style.cssText = 'display:flex;flex-direction:column;gap:8px;padding:2px 0;';

        const head = document.createElement('div');
        head.style.cssText = 'display:flex;align-items:baseline;justify-content:space-between;gap:8px;';
        const title = document.createElement('span');
        title.textContent = '歌词字体';
        title.style.cssText = 'font-weight:600;font-size:13px;line-height:1.4;';
        const status = document.createElement('span');
        status.style.cssText = 'font-size:11px;line-height:1.5;opacity:.55;'
            + 'max-width:65%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;';
        head.appendChild(title);
        head.appendChild(status);

        const hint = document.createElement('p');
        hint.textContent = '选一份本机字体文件（ttf / otf / woff2）。不选就跟随主题字体。';
        hint.style.cssText = 'margin:0;font-size:11px;line-height:1.6;opacity:.45;';

        const smallButton = (label) => {
            const button = document.createElement('button');
            button.type = 'button';
            button.textContent = label;
            button.style.cssText = [
                'padding:5px 10px',
                'border-radius:8px',
                'border:1px solid color-mix(in srgb, currentColor 20%, transparent)',
                'background:transparent',
                'color:inherit',
                'font:inherit',
                'font-size:12px',
                'line-height:1.5',
                'cursor:pointer',
            ].join(';');
            return button;
        };

        const actions = document.createElement('div');
        actions.style.cssText = 'display:flex;gap:8px;flex-wrap:wrap;';
        const pickBtn = smallButton('选择字体文件');
        const clearBtn = smallButton('清除');
        actions.appendChild(pickBtn);
        actions.appendChild(clearBtn);

        let busy = false;
        const refresh = () => {
            readFontMeta(folium).then((meta) => {
                const name = String(meta?.name || '');
                status.textContent = name || '未选择 · 跟随主题字体';
                clearBtn.style.display = name ? '' : 'none';
            }).catch(() => {
                status.textContent = '未选择 · 跟随主题字体';
                clearBtn.style.display = 'none';
            });
        };
        refresh();

        pickBtn.addEventListener('click', () => {
            if (busy) return;
            busy = true;
            pickBtn.disabled = true;
            pickFont(folium).then((font) => {
                if (!font) return;
                // 舞台已挂载就当场换；没挂载的话下次进播放页 ensureFont 会自己读这份。
                if (stageBridge?.setFont) stageBridge.setFont(font);
                try {
                    folium.ui?.toast?.('歌词字体已换', {type: 'success'});
                } catch { /* 老宿主没有 toast */
                }
            }).catch((error) => {
                console.warn('[prompt] 选字体失败', error);
                const reason = error?.message === 'font-unsupported'
                    ? '只认 ttf / otf / woff / woff2，ttc 字体集读不了'
                    : error?.message === 'font-too-large' ? '字体文件超过 24 MB' : '这个字体读不出来';
                try {
                    folium.ui?.toast?.(reason, {type: 'error'});
                } catch { /* 忽略 */
                }
            }).finally(() => {
                busy = false;
                pickBtn.disabled = false;
                refresh();
            });
        });

        clearBtn.addEventListener('click', () => {
            if (busy) return;
            busy = true;
            clearBtn.disabled = true;
            clearFont(folium).then(() => {
                if (stageBridge?.setFont) stageBridge.setFont(null);
            }).catch((error) => {
                console.warn('[prompt] 清除字体失败', error);
            }).finally(() => {
                busy = false;
                clearBtn.disabled = false;
                refresh();
            });
        });

        box.appendChild(head);
        box.appendChild(hint);
        box.appendChild(actions);
        container.appendChild(box);
        return () => box.remove();
    };

    folium.registries.visualizers.register({
        id: 'prompt',
        label: {'zh-CN': '提示词', en: 'Prompt'},
        order: 54,
        mount: (container, ctx) => mountPrompt(folium, container, ctx),
        settings: [
            {
                key: 'fontHint',
                type: 'text',
                label: {'zh-CN': '歌词字体', en: 'Lyric font'},
                description: {
                    'zh-CN': '占位字段：「歌词字体」这一段由 settingsPanel 自己画。',
                    en: 'Placeholder: the font row is drawn by settingsPanel.',
                },
                defaultValue: '',
            },
        ],
        settingsPanel,
    });
}

