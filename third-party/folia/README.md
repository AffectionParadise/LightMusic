# Folia 歌词渲染器

本目录附带 [Folia v0.8.2 完整源码快照](folia-v0.8.2.tar.gz)，对应提交 `2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b`。
Folia 源码归上游贡献者所有，依其 AGPL-3.0 许可证分发。许可证位于源码包内，也随渲染器打入 LightMusic JAR。
[Folia 上游源码](https://github.com/chthollyphile/folia-major) · [对应提交](https://github.com/chthollyphile/folia-major/tree/2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b) · [随包许可证](../../src/main/resources/folia/LICENSE)

LightMusic 将 Folia 网页构建的 `dist/` 封装为 [app.asar](../../src/main/resources/folia/app.asar)。通过 Folia 的 OBS
浏览器源接口，19 种动态样式共用播放时钟、歌词、子歌词和频谱。透明模式会去掉商籁的换歌底色及凝彩的全屏纸底和暗角，并降低绘光暗场的遮盖度。各样式的前景效果仍由
Folia 渲染，再与播放器背景合成。常规 Maven 或 IDEA 构建会将渲染资源和许可证打包到主程序 JAR，首次启用 Folia 时下载的
Chromium
和浏览器缓存保存在工作目录的 `resource/folia/`。

其中 **52Hz** 来自 Folia Mod Samples 的官方模组 `visualizer52hz` v1.0.1，源码在快照的 `mods/visualizer52hz/`。
LightMusic 在 2026-12-08 为内置浏览器添加了按需注册，将节拍检测的低频范围映射到 JavaFX 频谱，并沿用 Folia 的透明画布和字幕层。
模组附带的 PixiJS 依 MIT 许可证提供，声明保留在源码包中，并随 `app.asar` 打包到 `dist/licenses/pixi-52hz.txt`。
[Folium 模组市场](https://folium-compound.cielaniska.top/?c=visualizer) · [52Hz 上游源码](https://github.com/chthollyphile/folium-compound/tree/main/mods/official/visualizer52hz)

**IronTime** 来自 voidkio 的社区模组 `iron-time` v1.0.0，源码固定在提交 `9e9fa6c57e9c`，采用 MIT 许可证。
本目录保留了审查版本的 `client.mjs` 和原始许可。LightMusic 通过 Folium 注册表接入其逐字锻打、火花、冲击波和碎裂动画，沿用模组的透明画布及歌词布局，
并在构建时补充暂停拖动进度后的歌词重绘。
MIT 许可证随 `app.asar` 打包到 `dist/licenses/iron-time.txt`。
[IronTime 模组页面](https://folium-compound.cielaniska.top/?c=visualizer#mod-iron-time) · [固定版本源码](https://github.com/voidkio/iron-time/tree/9e9fa6c57e9c) · [随附源码与许可](iron-time/)

修改或更新渲染器时，用 Node.js 24+、npm 和 tar 重新生成网页资源。构建依赖按上游锁文件安装。
雾笺的离线构建使用 Folia 自带的字体骨架生成笔画。

```powershell
pwsh -File third-party/folia/build.ps1
```

如需编辑上游源码，先把源码包解压，再把 `folia-v0.8.2` 目录传给 `build.ps1 -SourceDirectory`。LightMusic 对上游源码的适配集中在
[build-renderer.mjs](build-renderer.mjs)。发布时将对应构建使用的源码快照、适配和构建脚本随 LightMusic 对应源码一起提供，并保留许可证
和[归属说明](../../src/main/resources/META-INF/lightmusic/NOTICE.md)。
