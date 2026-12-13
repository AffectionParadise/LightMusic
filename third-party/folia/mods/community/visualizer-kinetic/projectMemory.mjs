// mods/visualizer-kinetic/projectMemory.mjs
// 按歌曲记住文字PV 的编辑结果。
//
// 存进 folium.storage（模组自己的存储，宿主的 IndexedDB / localStorage 一概不碰），
// 由宿主按 filesystem.data 权限隔离。宿主把整个模组的数据写成一个 JSON 文件，
// 总量 1 MB（storage-quota-exceeded:1048576），而单首工程就有一两百 KB，
// 所以这里做两件事：按歌曲拆键 + gzip 压缩后再存，避免几首歌就把配额吃满。

const INDEX_KEY = 'kinetic_project_index';
const LEGACY_KEY = 'kinetic_projects';
const PREFIX = 'kinetic_project:';
const MAX_ENTRIES = 24;
/** 面板级选择（开关 + 主题）单独一条键，跟着人走，不跟歌走。 */
const PREFS_KEY = 'kinetic_global_prefs';

/** 宿主 storage 句柄（activate 时注入）。 */
let hostStorage = null;

/** Folia Lite（安卓壳）判定：壳自己的标识里有 lite；只用来做 UI 差异，存储不再分叉。 */
export const isLiteHost = (folium) => /lite/i.test(String(folium?.host?.folia || ''));

/**
 * 存储只走宿主给的 `folium.storage`（Folium 公开接口，按 filesystem.data 权限隔离）。
 * 不再认任何壳自带的私有桥：宿主没有 storage 就是 null，宁可存不住也不绕开接口。
 */
export const resolveStorage = (folium) => folium?.storage || null;
/** 内存镜像：songKey -> { at, project }。 */
let cache = {};
/** 索引：songKey -> at（只用于启动时知道要读哪些键）。 */
let index = {};
/** 面板级偏好：开关 + 主题，跨歌生效，存在 PREFS_KEY 一条里。 */
let globalPrefs = {};
/** 偏好每改一次 +1：编辑台的注入签名带上它，改了偏好就能让预热那份重注。 */
let prefsEpoch = 0;
let prefsDirty = false;
let prefsTimer = null;
/** 待写盘的歌曲键（删除也走这里）。 */
const dirty = new Set();
let flushTimer = null;
let flushChain = Promise.resolve();

const cloneMap = (value) => (value && typeof value === 'object' && !Array.isArray(value) ? value : {});
const keyOf = (songKey) => PREFIX + String(songKey);
const atOf = (entry) => (entry && Number(entry.at)) || 0;

const bytesToBase64 = (bytes) => {
    let text = '';
    const step = 0x8000;
    for (let i = 0; i < bytes.length; i += step) {
        text += String.fromCharCode.apply(null, bytes.subarray(i, i + step));
    }
    return btoa(text);
};

const base64ToBytes = (text) => {
    const raw = atob(text);
    const bytes = new Uint8Array(raw.length);
    for (let i = 0; i < raw.length; i += 1) bytes[i] = raw.charCodeAt(i);
    return bytes;
};

const gzipText = async (text) => {
    if (typeof CompressionStream !== 'function') return null;
    const stream = new Blob([text]).stream().pipeThrough(new CompressionStream('gzip'));
    return bytesToBase64(new Uint8Array(await new Response(stream).arrayBuffer()));
};

const gunzipText = async (text) => {
    const stream = new Blob([base64ToBytes(text)]).stream().pipeThrough(new DecompressionStream('gzip'));
    return new Response(stream).text();
};

/** 内存里的工程 -> 落盘结构。压不动（环境没有压缩流）就退回明文，靠后面的配额裁剪兜底。 */
const encodeEntry = async (entry) => {
    const json = JSON.stringify(entry.project);
    try {
        const data = await gzipText(json);
        if (data) return {at: entry.at, gz: 'gzip', data};
    } catch { /* 压缩失败就走明文 */
    }
    return {at: entry.at, project: entry.project};
};

/** 落盘结构 -> 内存里的工程。读不出来就跳过这一首。 */
const decodeEntry = async (raw) => {
    if (!raw || typeof raw !== 'object') return null;
    if (raw.gz === 'gzip' && typeof raw.data === 'string') {
        try {
            return {at: atOf(raw), project: JSON.parse(await gunzipText(raw.data))};
        } catch (error) {
            console.warn('[kinetic] 解压文字PV 工程失败', raw.at, error);
            return null;
        }
    }
    return raw.project ? {at: atOf(raw), project: raw.project} : null;
};

const removeKey = async (songKey) => {
    delete cache[songKey];
    delete index[songKey];
    if (typeof hostStorage?.delete === 'function') {
        try {
            await hostStorage.delete(keyOf(songKey));
        } catch { /* 已经没了就算了 */
        }
    }
};

/** 从最旧的开始丢，直到给当前这首腾出配额（同一首的另一个键不动）。 */
const evictOldest = async (keepKey) => {
    const keys = Object.keys(cache)
        .filter((key) => key !== keepKey)
        .sort((a, b) => atOf(cache[a]) - atOf(cache[b]));
    if (!keys.length) return false;
    await removeKey(keys[0]);
    return true;
};

const prune = () => {
    const allKeys = Object.keys(cache).sort((a, b) => atOf(cache[b]) - atOf(cache[a]));
    allKeys.slice(MAX_ENTRIES).forEach((key) => {
        delete cache[key];
        dirty.add(key);
    });
};

const schedule = () => {
    if (!hostStorage) return;
    if (flushTimer) clearTimeout(flushTimer);
    flushTimer = setTimeout(() => {
        flushTimer = null;
        const pending = [...dirty];
        dirty.clear();
        const indexSnapshot = {...index};
        flushChain = flushChain.then(async () => {
            // 先删后写：旧值还占着配额时，覆盖写会因为「旧 + 新」超 1 MB 而失败。
            const pendingDeletes = pending.filter((key) => !cache[key]);
            const pendingSets = pending.filter((key) => cache[key]);
            for (const key of pendingDeletes) {
                try {
                    if (typeof hostStorage.delete === 'function') await hostStorage.delete(keyOf(key));
                } catch (error) {
                    console.warn('[kinetic] 删除文字PV 旧工程失败', key, error);
                }
            }
            for (const key of pendingSets) {
                for (let attempt = 0; attempt < 6; attempt += 1) {
                    try {
                        const encoded = await encodeEntry(cache[key]);
                        if (typeof hostStorage.delete === 'function') await hostStorage.delete(keyOf(key));
                        await hostStorage.set(keyOf(key), encoded);
                        break;
                    } catch (error) {
                        // 总量超了就丢最旧的一首再试；丢到只剩当前这首还写不进去才认输。
                        const evicted = await evictOldest(key);
                        if (!evicted) {
                            console.warn('[kinetic] 保存文字PV 工程失败', key, error);
                            break;
                        }
                    }
                }
            }
            try {
                await hostStorage.set(INDEX_KEY, {...index});
            } catch (error) {
                console.warn('[kinetic] 保存文字PV 工程索引失败', error);
            }
        });
    }, 200);
};

/**
 * 接上宿主的 storage 并把已存的工程读进内存。activate 里调一次即可。
 * 读失败按空库处理（第一次用、权限被关掉都不该影响播放）。
 */
export const initProjectMemory = async (folium) => {
    if (hostStorage) return cache;
    hostStorage = resolveStorage(folium);
    if (!hostStorage) return cache;

    let loadedIndex = {};
    try {
        loadedIndex = cloneMap(await hostStorage.get(INDEX_KEY));
    } catch (error) {
        console.warn('[kinetic] 读取文字PV 工程索引失败', error);
    }

    // 全局偏好：开关与主题是「人」的选择，不是某一首的排版，单独一条键。
    try {
        globalPrefs = cloneMap(await hostStorage.get(PREFS_KEY));
        prefsEpoch += 1;
    } catch (error) {
        console.warn('[kinetic] 读取文字PV 全局偏好失败', error);
    }

    // 导出设置单独一条：比例/分辨率/fps/背景/留中，勾了锁就跨歌沿用。
    try {
        const savedExport = cloneMap(await hostStorage.get(EXPORT_PREFS_KEY));
        if (Object.keys(savedExport).length) exportPrefs = {...exportPrefs, ...savedExport};
    } catch (error) {
        console.warn('[kinetic] 读取文字PV 导出设置失败', error);
    }

    // 旧版整包（localStorage 迁过来的第一版）读出来做一次内存迁移，然后把大键删掉腾配额。
    let legacy = {};
    try {
        legacy = cloneMap(await hostStorage.get(LEGACY_KEY));
    } catch { /* 没有就算了 */
    }

    if (Object.keys(legacy).length) {
        for (const [key, entry] of Object.entries(legacy)) {
            const decoded = await decodeEntry(entry);
            if (!decoded) continue;
            cache[key] = decoded;
            index[key] = decoded.at;
            dirty.add(key);
        }
        prune();
        try {
            if (typeof hostStorage.delete === 'function') await hostStorage.delete(LEGACY_KEY);
        } catch (error) {
            console.warn('[kinetic] 清理旧工程库失败', error);
        }
    } else {
        index = loadedIndex;
        for (const key of Object.keys(index)) {
            try {
                const raw = await hostStorage.get(keyOf(key));
                const decoded = await decodeEntry(raw);
                if (decoded) {
                    cache[key] = decoded;
                    // 老版本存的是明文，顺手排进写盘队列，下次刷盘就换成 gzip，把配额还回来。
                    if (raw && raw.gz !== 'gzip') dirty.add(key);
                }
            } catch { /* 单首读不出来就跳过 */
            }
        }
    }

    // 前面几版留给宿主一堆孤儿键（索引裁掉了但键还在），总量配额会被它们吃满；
    // 这里按前缀清一遍，只保留内存里还活着的工程。
    if (typeof hostStorage.keys === 'function') {
        try {
            const stored = await hostStorage.keys();
            for (const fullKey of (Array.isArray(stored) ? stored : [])) {
                if (typeof fullKey !== 'string' || !fullKey.startsWith(PREFIX)) continue;
                const songKey = fullKey.slice(PREFIX.length);
                if (!cache[songKey]) {
                    try {
                        await hostStorage.delete(fullKey);
                    } catch { /* 删不掉就留着 */
                    }
                }
            }
        } catch (error) {
            console.warn('[kinetic] 清理文字PV 孤儿工程失败', error);
        }
    }

    // 读进来的可能已经超过条数上限，先裁到最新的一批，再把该删的键补删一次。
    prune();
    Object.keys(index).forEach((key) => {
        if (!cache[key]) delete index[key];
    });

    schedule();
    return cache;
};

/* ---------- 面板级偏好：开关 + 主题，切歌不变 ---------- */

/** 受「全局特效」开关管的那批字段：勾上才跨歌沿用。 */
const FX_KEYS = ['extra', 'wa', 'typo', 'kinetic', 'horror', 'extra2', 'unify', 'typeset', 'themeId'];

/**
 * 面板上的「选择」，不是某一首的具体排版：
 * 勾了「全局特效」就跨歌沿用，取消就各歌各存（globalFx 自己也要记，否则下次进来又变回来）。
 */
export const PREFS_KEYS = ['globalFx', ...FX_KEYS];

export const readGlobalPrefs = () => ({...globalPrefs});

/** 「全局特效」默认开：用户先把开关定住，想按单曲区分再自己取消。 */
export const isGlobalFxOn = () => globalPrefs.globalFx !== false;

/** 每改一次偏好 +1；用到签名里做「这份页面还新不新」的判断。 */
export const globalPrefsEpoch = () => prefsEpoch;

/** 把全局偏好铺到一份工程上（同名字段以全局为准）。全局特效关掉就原样返回。 */
export const applyGlobalPrefs = (project) => {
    const out = {...(project || {})};
    out.globalFx = isGlobalFxOn();
    if (isGlobalFxOn()) {
        for (const key of FX_KEYS) {
            if (globalPrefs[key] !== undefined) out[key] = globalPrefs[key];
        }
    }
    return out;
};

const flushPrefs = () => {
    prefsTimer = null;
    if (!prefsDirty || !hostStorage) return;
    prefsDirty = false;
    const payload = {...globalPrefs};
    Promise.resolve()
        .then(() => hostStorage.set(PREFS_KEY, payload))
        .catch((error) => console.warn('[kinetic] 保存文字PV 全局偏好失败', error));
};

/**
 * 记一条全局偏好。只认 PREFS_KEYS；值没变就不写盘，也不涨 epoch。
 * 「全局特效」关着的时候，别的勾选一律不往全局写 —— 用户取消勾选就是想按单曲走。
 * 调度写盘是为了防抖：编辑台每 500ms 采一次快照，连着勾几个开关只落一次。
 */
export const writeGlobalPrefs = (patch) => {
    if (!patch || typeof patch !== 'object') return;
    let changed = false;
    const setOne = (key, raw) => {
        const normalized = key === 'themeId' ? (raw || null) : Boolean(raw);
        if (globalPrefs[key] !== normalized) {
            globalPrefs[key] = normalized;
            changed = true;
        }
    };
    if (patch.globalFx !== undefined) setOne('globalFx', patch.globalFx);
    if (isGlobalFxOn()) {
        for (const key of FX_KEYS) {
            if (patch[key] !== undefined) setOne(key, patch[key]);
        }
    }
    if (!changed) return;
    prefsEpoch += 1;
    prefsDirty = true;
    if (prefsTimer) clearTimeout(prefsTimer);
    prefsTimer = setTimeout(flushPrefs, 400);
    if (typeof window !== 'undefined') window.dispatchEvent(new Event('kinetic:prefs-saved'));
};

/* ---------- 导出设置：勾了「全局导出设置」就跨歌沿用 ---------- */

const EXPORT_PREFS_KEY = 'kinetic_export_prefs';
/** 归「全局导出设置」管的那几项；导出范围（rngFrom/rngTo）不在里面，每首各选。 */
const EXPORT_FIELDS = ['aspect', 'res', 'fps', 'keyBg', 'centerFree', 'centerDir'];
/** 默认锁：用户抱怨的就是「换一首歌又恢复默认」，新装也按记住处理，要临时改就取消勾选。 */
let exportPrefs = {lock: true, aspect: '16:9', res: 1080, fps: 24, keyBg: 'off', centerFree: false, centerDir: 'tb'};
let exportPrefsTimer = null;

export const readExportPrefs = () => ({...exportPrefs});
export const isExportLockOn = () => exportPrefs.lock !== false;

/** 换歌/重开操作台时把锁住的导出设置铺回去（不锁就原样返回）。 */
export const applyExportPrefs = (project) => {
    const out = {...(project || {})};
    if (!isExportLockOn()) return out;
    for (const key of EXPORT_FIELDS) {
        if (exportPrefs[key] !== undefined) out[key] = exportPrefs[key];
    }
    return out;
};

const flushExportPrefs = () => {
    exportPrefsTimer = null;
    if (!hostStorage) return;
    Promise.resolve()
        .then(() => hostStorage.set(EXPORT_PREFS_KEY, {...exportPrefs}))
        .catch((error) => console.warn('[kinetic] 保存文字PV 导出设置失败', error));
};

/**
 * 记导出设置。lock 关掉时只记 lock 本身，其余按单曲走。
 * 期望值类型：res/fps 记数字，其余按字符串/布尔。
 */
export const writeExportPrefs = (patch) => {
    if (!patch || typeof patch !== 'object') return;
    let changed = false;
    if (patch.lock !== undefined) {
        const next = patch.lock !== false;
        if (exportPrefs.lock !== next) {
            exportPrefs.lock = next;
            changed = true;
        }
    }
    if (isExportLockOn()) {
        for (const key of EXPORT_FIELDS) {
            if (patch[key] === undefined) continue;
            const next = (key === 'res' || key === 'fps') ? Number(patch[key]) : patch[key];
            if (exportPrefs[key] !== next) {
                exportPrefs[key] = next;
                changed = true;
            }
        }
    }
    if (!changed) return;
    if (typeof window !== 'undefined') window.dispatchEvent(new Event('kinetic:export-prefs-saved'));
    if (exportPrefsTimer) clearTimeout(exportPrefsTimer);
    exportPrefsTimer = setTimeout(flushExportPrefs, 300);
};

/** 这首歌上次编辑过的工程；没有就返回 null。 */
export const readKineticProject = (songKey) => {
    if (!songKey) return null;
    const entry = cache[String(songKey)];
    return entry && entry.project ? entry.project : null;
};

/**
 * 多键读取：同一个歌可能有两种键（带来源 id 的、只有歌名+歌手的），哪个新用哪个。
 * 0.8.x 里舞台拿到的 song 常常没有 id，而播放状态里的有，两边键对不上就是「存了没读到」。
 */
export const readKineticProjectMany = (songKeys) => {
    const keys = (Array.isArray(songKeys) ? songKeys : [songKeys]).filter(Boolean).map(String);
    if (!keys.length) return null;
    let best = null;
    for (const key of keys) {
        const entry = cache[key];
        if (!entry || !entry.project) continue;
        if (!best || (entry.at || 0) > (best.at || 0)) best = entry;
    }
    return best ? best.project : null;
};

/** 记住这首歌的工程。传 null 表示清掉。 */
export const writeKineticProject = (songKey, project) => {
    if (!songKey) return;
    writeKineticProjectMany([songKey], project);
};

/** 一次写多个键：两个键都存一份，之后无论哪边先读到都对得上。 */
export const writeKineticProjectMany = (songKeys, project) => {
    const keys = (Array.isArray(songKeys) ? songKeys : [songKeys]).filter(Boolean).map(String);
    if (!keys.length) return;
    const at = Date.now();
    for (const key of keys) {
        if (project === null) {
            delete cache[key];
            delete index[key];
        } else {
            cache[key] = {at, project};
            index[key] = at;
        }
        dirty.add(key);
    }
    prune();
    // 索引里的键也跟着裁掉，避免索引指向已经不存在的工程。
    Object.keys(index).forEach((key) => {
        if (!cache[key]) delete index[key];
    });
    schedule();
    if (typeof window !== 'undefined') window.dispatchEvent(new Event('kinetic:project-saved'));
};
