# vendor/wenflash-engine.mjs

`wenflash-engine.mjs` 不是本模组写的渲染代码，而是 **Zilux2 自己的「文闪」渲染管线**打成的单文件 ESM 包：

- 上游：https://github.com/KaFuuChino2006/Zilux2 （MIT），本包按 commit `0dd20bc` 构建。
- 入口：`build/wenflashEngineEntry.ts`（见同目录），把 Zilux2 的 `createWenflashScene` 包成不依赖
  Zilux2 应用外壳的舞台：歌词、主题、封面色板、随机种子、设置面板的值由调用方给，其余全部走 Zilux2 的
  Tempera `glyphsOnly` 管线（湿墨、链式排版、镜头、闪烁、绘线、印刷滤镜）。
- `setConfig()` 和 Zilux2 设置面板的实况预览同一条路：写回 `previewWenflashSettings`，再把重合样式折算回
  场景并重排；`textureResolution` 是 Zilux2 的 `textureResolution`，用来在不改画面的前提下降渲染分辨率。
- 对上游只加了一个方法：`web/src/ui/flowScene.ts` 的返回值多了 `setTextureResolution(value)`，
  内部只调用 `runtime.setTuning({ ...tuning(), textureResolution })` + `renderOnce()`，让清晰度能原地改，
  不重建 Pixi（Zilux2 的 `temperaRuntime.setTuning` 本来就是原地 resize）。其余文件未改。
- **不碰宿主的 localStorage**：`build/vite.wenflash.config.ts` 里的 `wenflash-sandbox` 插件把引擎源码里的
  `localStorage` 全部替换成 `globalThis.__wenflashLocalStorage`，由 `build/wenflashStorageShim.ts`
  （入口第一条 import，求值早于任何引擎模块）装一个只在舞台生命周期内的内存实现。Zilux2 用它存
  `zilux2.flowSettings` / `overlapSettings` / `wenflash.entry` / `flowRotation.v1` / `perf` 这些本机偏好，
  模组不需要持久化它们，所以不写宿主存储、也不申请 `filesystem.data`。
- 同一个插件在构建时清空 Pixi 默认的 Basis / KTX 转码器 CDN 地址（`cdn.jsdelivr.net/npm/pixi.js/transcoders/…`）：
  文闪不加载这两种纹理，产物里不应留下可被触发的远程脚本地址。
- 依赖：`pixi.js@8.22.0`、`@chenglou/pretext@1.0.0` 已经内联进这个文件，模组运行时不加载任何裸模块。

## 重新构建

```sh
git clone https://github.com/KaFuuChino2006/Zilux2
cd Zilux2/web
pnpm install --frozen-lockfile
# 把 build/ 里的三个文件放到 web/ 下：
#   build/wenflashEngineEntry.ts   -> web/src/wenflashEngineEntry.ts
#   build/wenflashStorageShim.ts   -> web/src/wenflashStorageShim.ts
#   build/vite.wenflash.config.ts  -> web/vite.wenflash.config.ts
pnpm exec vite build --config vite.wenflash.config.ts
# 产物在 web/dist-wenflash/wenflash-engine.mjs，拷回本目录：
#   wenflash-engine.mjs
```

构建配置里 `publicDir: false`、`inlineDynamicImports: true`，产物只有这一个 `.mjs`。
构建完成后用 `node dev/folium/check.mjs wenflash`（在 folia-major 仓库根执行）与本目录上一层的说明验证。

## 许可

- Zilux2：MIT，Copyright (c) 2026 KaFuuChino2006，全文见 `LICENSE-ZILUX2.txt`。
- PixiJS：MIT，Copyright (c) 2013-2023 Mathew Groves, Chad Engler，全文见 `LICENSE-PIXI.txt`。
- @chenglou/pretext：MIT，Copyright (c) 2026 Pretext contributors，全文见 `LICENSE-PRETEXT.txt`。

这三个库的 MIT notice 都保留在 `NOTICE.md` 里，随模组分发。
