import {defineConfig, type Plugin} from 'vite';

/**
 * 模组不能碰宿主页面的 localStorage：把 Zilux2 引擎源码里的 `localStorage` 全部换成
 * `globalThis.__wenflashLocalStorage`（入口最前面先装好内存实现）。
 * 顺手把 Pixi 默认的 Basis / KTX 转码器 CDN 地址清空：文闪不加载这两种纹理，
 * 打包产物里不应出现可被触发的远程脚本地址。
 */
const wenflashSandboxPlugin = (): Plugin => {
    const stripTranscoders = (code: string) => code.replace(
        /https:\/\/cdn\.jsdelivr\.net\/npm\/pixi\.js\/transcoders\/[^"'`\\\s]*/g,
        '',
    );
    return {
        name: 'wenflash-sandbox',
        enforce: 'pre',
        transform(code, id) {
            const file = id.replace(/\\/g, '/');
            if (file.includes('/node_modules/')) {
                return stripTranscoders(code) === code ? null : {code: stripTranscoders(code), map: null};
            }
            if (!file.includes('/src/')) return null;
            const next = stripTranscoders(code).replace(/\blocalStorage\b/g, 'globalThis.__wenflashLocalStorage');
            return next === code ? null : {code: next, map: null};
        },
    };
};

// 只给文闪引擎打包：单文件 ESM，pixi/pretext 全部内联，供 Folia 模组 vendor 使用。
export default defineConfig({
    publicDir: false,
    plugins: [wenflashSandboxPlugin()],
    build: {
        lib: {
            entry: 'src/wenflashEngineEntry.ts',
            formats: ['es'],
            fileName: () => 'wenflash-engine.mjs',
        },
        outDir: 'D:/folia/.tmp-wf/engine-dist',
        emptyOutDir: true,
        target: 'chrome120',
        minify: 'esbuild',
        sourcemap: false,
        assetsInlineLimit: 0,
        rollupOptions: {
            output: {inlineDynamicImports: true},
        },
    },
});
