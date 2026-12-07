# Folia 歌词渲染器

本目录附带 Folia v0.8.2 的完整上游源码快照，对应提交 `2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b`。源码归 Folia 贡献者所有，适用上游
AGPL-3.0 许可证。许可证位于源码包内，也随内置渲染器打入 LightMusic
JAR。[上游源码](https://github.com/chthollyphile/folia-major/tree/2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b)

LightMusic 将 Folia 网页构建的 `dist/` 封装为 [app.asar](../../src/main/resources/folia/app.asar)。通过 Folia 的 OBS
浏览器源接口，17 种内置动态样式共用播放时钟、歌词、子歌词和频谱。透明模式会去掉商籁的换歌底色及凝彩的全屏纸底和暗角，并降低绘光暗场的遮盖度。各样式的前景效果仍由
Folia 渲染，再与播放器背景合成。常规 Maven 或 IDEA 构建直接打包该资源。

修改或更新渲染器时，用 Node.js 24+、npm 和 tar 重新生成网页资源。构建依赖按上游锁文件安装。
雾笺的离线构建使用 Folia 自带的字体骨架生成笔画。

```powershell
pwsh -File third-party/folia/build.ps1
```

如需编辑上游源码，先把源码包解压到已有目录，然后把解压后的 `folia-v0.8.2` 目录传给 `build.ps1 -SourceDirectory`
。分发更新后的渲染器时，应随附与该构建对应的源码、构建脚本和许可。
