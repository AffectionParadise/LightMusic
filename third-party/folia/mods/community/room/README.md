# 房间 Room

Folia / Folium 的「房间」歌词样式：薄荷绿纵深隧道。背景是一条透视长毯、从灭点飞来的流星与漂浮光点，歌词按词散落在前方的一个竖直平面上，镜头只在
z 方向推近/后退，换句时轻微滚转，再叠一点手持晃动。

![房间](preview.jpg)

- 模组 id：`room`
- 版本：1.0.0
- 作者：furry-maimai-fork（https://github.com/furry-maimai-fork）
- 权限：无。纯渲染端，不联网，不读写宿主数据。
- 入口：`client.mjs`；在 `folium.registries.visualizers` 注册歌词样式 `room`。
- 依赖：Folium 1，Folia `>= 0.8.0`。
- 预览图：`preview.jpg`（16:9，按模组市场要求提供）。

## 功能

- **逐词浮现**：每个词只在自己唱到的时间点从空白里淡入，唱过的词保持明亮，正在唱的词加辉光。
- **关键词着色**：读主题的 `wordColors`（设置 → 歌词 → 关键词配色），重点词单独上色、放大并加辉光；没有配置时可用「自动挑关键词」从整首歌词里挑反复出现的词兜底。
- **画面**：薄荷渐变、透视地毯（世界坐标织纹 + 远端化雾）、流星、光点、暗角、颗粒；前奏显示歌名卡，无歌词时显示提示。
- **可调**：配色 / 暗角 / 颗粒 / 流星 / 光点 / 地毯 / 横向离散 / 随机角度 / 残影句数 / 浮现 / 辉光 / 晃动 / 滚转。

## 安装

把仓库根目录（`mod.json` 所在目录）拖进 Folia 的模组面板安装，或复制到用户模组目录（`%APPDATA%\Folia\mods\`）。启用后，在 Folia
的歌词样式 / 歌词动画列表里选择「房间」。

## 来源与许可

| 来源                                                     | 作者 / 维护者     | 许可证   | 地址                                      |
|----------------------------------------------------------|-------------------|----------|-------------------------------------------|
| Zilux2「房间」播放效果（视觉参照、参数对齐；未复制代码） | KaFuuChino2006    | MIT      | https://github.com/KaFuuChino2006/Zilux2  |
| 本模组：Folium 歌词样式重写                              | furry-maimai-fork | AGPL-3.0 | https://github.com/furry-maimai-fork/room |

本模组整体以 **GNU Affero General Public License v3.0** 发布，许可证全文见 [LICENSE](LICENSE)。

Copyright (C) 2026 furry-maimai-fork。

## 说明

- 纯渲染端：没有 `main` 入口，不声明任何 permission、`embedOrigins` 或 `experimental`。
- 自己画背景（`hostLayers.background = false`），底部字幕仍由宿主绘制；透明表面（OBS / 透明导出）下背景降为半透明。
- 文本按 `folium.lyrics.segmentWords` 分词；颜色走 `folium.lyrics.buildWordColorRanges` 的 UTF-16 区间，和内置样式的关键词着色同一套规则。
