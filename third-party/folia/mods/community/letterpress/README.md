# 活字印刷 Letterpress

Folia / Folium 的「活字印刷」歌词样式：把 Aria 的 LetterpressVisualizer 提取成独立模组。舞台是一面金属铅字字盘，A/B
双纸页交叉换页，当前句逐字上墨，巨物关键词压在纸面上。

![活字](preview.jpg)

- 模组 id：`letterpress`
- 版本：1.1.8
- 作者：furry-maimai-fork（https://github.com/furry-maimai-fork）
- 权限：无。纯 client 渲染端，不联网、不读写宿主数据。
- 入口：`client.mjs` + `stage.mjs`（Aria 原版排版/纸页逻辑）+ `letterpress-bundle.mjs`（原版 LetterpressVisualizer 打包）
- 依赖：Folium 1，Folia `>= 0.8.0`。

## 功能

- **字体**：字盘、纸面和飞印字模都使用 Folia 当前主题字体。
- **金属字盘**：把当前歌词用到的字铸成反字铅字铺满舞台。
- **字模飞印**：唱到哪个字，字盘里对应的那枚铅字会飞到纸面上并留在那里；字模散在纸面中央的字盘格里，不按歌词原位排成一行，下一句时飞回背景字盘。
- **关键词着色**：关键词的字模和字面使用关键词配色。
- **A/B 双纸页**：换段时用两张纸页交叉淡入淡出，中间不留黑场；纸色按段落类型（主歌 / 副歌 / 间奏 / 尾奏）轮换。
- **逐字上墨**：当前句用 `--reveal` 遮罩按逐字时间推进；已唱的字保持满墨。
- **巨物压印**：每段取一个关键词，放大压在纸面上，随段落更换。
- **30 种版式**：非对称、大留白、电影宽幅、角落构图、斜置等，按段序确定性轮换。
- **翻译行**：有翻译时显示在正文下方，可关。
- **设置**：字号、显示翻译、累积字模（换句时不清空上一句，继续叠加）、字模散列（默认关，严格落在对应字符上）。

## 安装

把模组文件夹 `letterpress`（`mod.json` 所在的那一层）整个放进 Folia 的用户模组目录 `mods/`（Windows：`%APPDATA%\Folia\mods\`
）。重载后在「设置 → 模组」里启用，再到歌词样式 / 歌词动画里选择「活字印刷」。

## 来源与许可

本模组从 [Aria](https://github.com/zsjsll114/Aria) 的「活字 Letterpress」提取：

| 来源                                                                                                                                     | 作者 / 维护者                 | 许可证   | 地址                                             |
|------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------|----------|--------------------------------------------------|
| Aria：`web/src/core/visualizers/LetterpressVisualizer.js`、`web/src/styles/letterpress.css`、`VisualizerBase.js`、`lyricSceneGrouper.js` | zsjsll114 / Aria contributors | AGPL-3.0 | https://github.com/zsjsll114/Aria                |
| 本模组：Folium 挂载与歌词数据适配                                                                                                        | furry-maimai-fork             | AGPL-3.0 | https://github.com/furry-maimai-fork/letterpress |

本模组整体以 **GNU Affero General Public License v3.0** 发布，许可证全文见 [LICENSE](LICENSE)。原版代码版权归 Aria
contributors 所有。
