// mods/visualizer-prompt/fontFile.mjs
// 歌词字体：由用户在模组设置里自己选一份字体文件（folium.ui.pickFile，persist 授权），
// folium.storage 里只记授权 id 与文件名，字节每次都用会话内的 folia-mod:// 地址现取。
//
// 不再打开 Folia 的 IndexedDB、也不枚举同源库：宿主那套缓存是私有实现，
// 结构随时会变，还会碰到别人的数据。
//
// 舞台页是独立文档，宿主注册的 @font-face 它看不到；字节用 ArrayBuffer 直接
// postMessage 过去（可转移，不做 base64），页面里 new FontFace 注册。

/** folium.storage 里的键：{ grantId, name, size, family, at }。 */
const STORE_KEY = 'lyrics_font_file';
/** 一份字体最多 24 MB，超过就拒掉。 */
const MAX_BYTES = 24 * 1024 * 1024;

const FORMATS = {
    ttf: 'truetype',
    otf: 'opentype',
    woff: 'woff',
    woff2: 'woff2',
};

/** 从文件名看容器格式；认不出按 ttf。 */
export const formatOf = (name) => {
    const ext = String(name || '').toLowerCase().split('.').pop();
    return FORMATS[ext] || 'truetype';
};

/** 稳定的族名：同一份文件每次都得到同一个名字（主题比对、补 @font-face 都用它）。 */
export const familyOf = (name, size) => {
    let hash = 5381;
    const seed = `${name || ''}:${size || 0}`;
    for (let i = 0; i < seed.length; i += 1) hash = ((hash * 33) ^ seed.charCodeAt(i)) >>> 0;
    return `PromptFont_${hash.toString(36)}`;
};

/** 会话地址 → 字节。folia-mod://_files/<token>/<name> 支持 fetch（协议注册过 supportFetchAPI）。 */
export const readFontBytes = async (handle, meta = {}) => {
    if (!handle || !handle.url) throw new Error('font-no-url');
    if (!FORMATS[String(handle.name || '').toLowerCase().split('.').pop()]) throw new Error('font-unsupported');
    const response = await fetch(handle.url);
    if (!response.ok) throw new Error(`font-fetch-${response.status}`);
    const buffer = await response.arrayBuffer();
    if (!buffer.byteLength) throw new Error('font-empty');
    if (buffer.byteLength > MAX_BYTES) throw new Error('font-too-large');
    const family = meta.family || familyOf(handle.name, handle.size || buffer.byteLength);
    const format = formatOf(handle.name);
    return {
        family,
        name: String(handle.name || ''),
        label: '',
        weight: 400,
        format,
        buffer,
    };
};

/** 只读元信息：给设置面板显示当前选的是哪份文件。 */
export const readFontMeta = async (folium) => {
    try {
        return await folium.storage.get(STORE_KEY) || null;
    } catch {
        return null;
    }
};

/** 启动 / 打开面板时按 grantId 还原，取到字节就返回。 */
export const loadFont = async (folium) => {
    const meta = await readFontMeta(folium);
    if (!meta?.grantId || typeof folium.ui?.restoreFile !== 'function') return null;
    try {
        const handle = await folium.ui.restoreFile(meta.grantId);
        if (!handle) return null;
        return await readFontBytes(handle, meta);
    } catch {
        return null;
    }
};

/** 让用户挑一份字体，成功后记进 folium.storage 并返回字节。 */
export const pickFont = async (folium) => {
    if (typeof folium.ui?.pickFile !== 'function') throw new Error('host-no-pick-file');
    const handle = await folium.ui.pickFile({accept: 'any', persist: true});
    if (!handle) return null;
    const family = familyOf(handle.name, handle.size);
    const font = await readFontBytes(handle, {family});
    await folium.storage.set(STORE_KEY, {
        grantId: handle.grantId || '',
        name: handle.name,
        size: handle.size,
        family,
        at: Date.now(),
    });
    return font;
};

/** 清掉选择：释放授权、删键，回到跟随主题字体。 */
export const clearFont = async (folium) => {
    const meta = await readFontMeta(folium);
    try {
        if (meta?.grantId && typeof folium.ui?.releaseFile === 'function') {
            await folium.ui.releaseFile(meta.grantId);
        }
    } catch {
        /* 授权已经不在也无所谓 */
    }
    try {
        await folium.storage.delete(STORE_KEY);
    } catch {
        /* 没权限就只是这次没清掉 */
    }
};

