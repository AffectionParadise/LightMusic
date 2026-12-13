/**
 * 内存版 localStorage：Zilux2 引擎把它当浏览器存储用，但模组不能碰宿主页面的 localStorage。
 * 构建时会把引擎代码里的 `localStorage` 全部换成 `globalThis.__wenflashLocalStorage`，
 * 这个模块必须在引擎代码之前求值（入口的第一条 import），只在本模组的舞台生命周期内有效。
 */
const map = new Map<string, string>();

const storage = {
    get length() {
        return map.size;
    },
    key(index: number) {
        return [...map.keys()][index] ?? null;
    },
    getItem(key: string) {
        const value = map.get(String(key));
        return value === undefined ? null : value;
    },
    setItem(key: string, value: string) {
        map.set(String(key), String(value));
    },
    removeItem(key: string) {
        map.delete(String(key));
    },
    clear() {
        map.clear();
    },
};

(globalThis as unknown as { __wenflashLocalStorage?: typeof storage }).__wenflashLocalStorage = storage;
