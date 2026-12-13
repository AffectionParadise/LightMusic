# Folia 歌词渲染器

本目录附带 [Folia v0.8.2 完整源码快照](folia-v0.8.2.tar.gz)，对应提交 `2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b`。
Folia 源码归上游贡献者所有，依其 AGPL-3.0 许可证分发。许可证位于源码包内，也随渲染器打入 LightMusic JAR。
[Folia 上游源码](https://github.com/chthollyphile/folia-major) · [对应提交](https://github.com/chthollyphile/folia-major/tree/2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b) · [随包许可证](../../src/main/resources/folia/LICENSE)

LightMusic 将 Folia 网页构建的 `dist/` 封装为 [app.asar](../../src/main/resources/folia/app.asar)。通过 Folia 的 OBS
浏览器源接口，56 种动态样式共用播放时钟、歌词、子歌词和频谱。透明模式会去掉商籁的换歌底色及凝彩的全屏纸底和暗角，并降低绘光暗场的遮盖度。各样式的前景效果仍由
Folia 渲染，再与播放器背景合成。常规 Maven 或 IDEA 构建会将渲染资源和许可证打包到主程序 JAR，首次启用 Folia 时下载的
Chromium
和浏览器缓存保存在工作目录的 `resource/folia/`。

## 模组目录

| 目录                               | 内容              | 维护方式                                                                            |
|------------------------------------|-------------------|-------------------------------------------------------------------------------------|
| [mods/community/](mods/community/) | 16 个独立社区模组 | 按 [sources.json](mods/community/sources.json) 固定版本、舞台和来源，许可随模组保存 |
| [mods/iron-time/](mods/iron-time/) | IronTime          | 独立入口与 MIT 许可                                                                 |
| [mods/lizi/](mods/lizi/)           | 21 个 LIZI 模组   | 每个子目录有自己的清单和舞台，共用根目录的许可                                      |
| [Folia 快照](folia-v0.8.2.tar.gz)  | 52Hz 和内置动画   | 解压后从 mods/visualizer52hz/ 读取官方模组，不重复存放                              |

[visualizers.mjs](visualizers.mjs) 统一校验模组 ID、入口、版本和许可证，将 39 个模组的舞台、版本与许可路径写入
`dist/licenses/folium/catalog.json`。[build-renderer.mjs](build-renderer.mjs) 按清单生成懒加载入口。
新增模组时，同步修改 LyricListStyle 和中英文语言文件。重建后运行 BundledVisualizerChecks，核对菜单、资源包与许可证。

## 歌词样式一览

播放页底部的 **切换歌词样式** 按钮和 **设置 → 歌词 → 歌词列表样式** 提供同一组选项。下列 57 个名称与应用界面一致。
Use **Switch lyric style** at the bottom of the playback view or **Settings → Lyrics → Lyrics style**.

### 普通、Folia 与 Folium 模组

| 中文     | English   | 效果 / Effect                                                                                         |
|----------|-----------|-------------------------------------------------------------------------------------------------------|
| 普通     | Normal    | 弹簧滚动、逐字高亮与渐隐光辉 / Spring scrolling, timed highlighting, and a fading glow                |
| 商籁     | Sonnet    | 动态排版、镂空文字与镜头转场 / Animated typography, outlined text, and camera transitions             |
| 凝彩     | Tempera   | 色块、网点与文字反色 / Color blocks, halftones, and inverted lyric colors                             |
| 绘光     | Lumiere   | 光束扫亮文字，烟雾与浮尘衬托光场 / Beams reveal the text through haze and dust                        |
| 花火     | Hanabi    | 花火粒子与歌词演出 / Firework particles alongside the lyrics                                          |
| 町景     | Machi     | 歌词出现在微缩街景的屏幕和招牌上 / Lyrics on screens and signs throughout a miniature streetscape     |
| 雾笺     | Nebbia    | 字形笔画在雾气中显现 / Glyph strokes emerge through mist                                              |
| 隐喻     | Metaphor  | 融球、半调网点与硬切分镜 / Blobs, halftones, and hard cuts                                            |
| 流光     | Luminous  | 逐词发光、呼吸浮动与旋转 / Word-level glow, gentle motion, and rotation                               |
| 心象     | Mindscape | 分片排版叠加光束和强调光效 / Fragmented text with beams and accent lighting                           |
| 云阶     | Partita   | 歌词分组错落排列，按进度依次亮起 / Staggered lyric groups light up in sequence                        |
| 浮名     | Fume      | 文章式排版，镜头跟随当前印出的歌词 / Article-style layout with a camera that follows the printed text |
| 倾诉     | Tilt      | 错落分行与斜体强调 / Varied line breaks and italic emphasis                                           |
| 回环     | Claddagh  | 歌词沿倾斜的椭圆轨道展开 / Lyrics follow a tilted elliptical orbit                                    |
| 莫奈     | Monet     | 歌词排版搭配专辑封面 / Lyric layout alongside the album cover                                         |
| 时计     | Pendolo   | 歌词随弧形表盘和刻度移动 / Lyrics move around an arced clock face                                     |
| 群唱     | Cappella  | 歌词以聊天气泡依次出现 / Lyrics appear in a sequence of chat bubbles                                  |
| 镜台     | Diorama   | 立体场景、镜头推进与粒子 / Spatial scenes, camera motion, and particles                               |
| 52Hz     | 52Hz      | 节拍触发字形年轮，也可用于纯音乐 / Beat-driven glyph rings with instrumental support                  |
| IronTime | IronTime  | 逐字锻打、火花、冲击波和碎裂 / Timed hammer strikes, sparks, shockwaves, and fragments                |

### LIZI 样式

| 模组编号 / Mod                          | 中文       | English              | 内置版本 / Version | 效果 / Effect                                                                                                  |
|-----------------------------------------|------------|----------------------|--------------------|----------------------------------------------------------------------------------------------------------------|
| [001](mods/lizi/lizi-001-particles/)    | 粒子歌词   | Particle Lyrics      | 1.0.0              | 流动的粒子随歌词聚成字形 / Flowing particles gather into glyphs                                                |
| [002](mods/lizi/lizi-002-starfield/)    | 星际歌词   | Starfield            | 1.0.0              | 镜头穿过星海，依次掠过各行歌词 / The camera flies past lyric lines in a starfield                              |
| [010](mods/lizi/lizi-010-embers/)       | 余烬       | Embers               | 1.0.1              | 火星在唱到的词组中聚拢并点亮字形 / Embers gather and light up as each phrase is sung                           |
| [031](mods/lizi/lizi-031-cube/)         | CSS 立方体 | CSS Cube             | 1.0.0              | 粒子字形铺在旋转的立方体表面 / Particle glyphs sit on the faces of a rotating cube                             |
| [067](mods/lizi/lizi-067-etch/)         | 电蚀刻痕   | Arc Etch             | 1.0.1              | 电弧在字形上刻出发光轨迹并溅出火花 / An electric arc etches glowing letters and throws sparks                  |
| [083](mods/lizi/lizi-083-frost/)        | 霜花结晶   | Frost                | 1.0.1              | 六角霜晶沿字形生长 / Hexagonal frost crystals grow along each glyph                                            |
| [099](mods/lizi/lizi-099-bioluma/)      | 生物荧光   | Bioluminescence      | 1.0.1              | 发光字形像海水中的荧光素一样扩散 / Luminous glyphs diffuse like bioluminescence in water                       |
| [510](mods/lizi/lizi-510-blockwall/)    | 积木字墙   | Block Wall           | 1.0.1              | 立体积木拼出歌词字墙 / Three-dimensional blocks assemble into lyric walls                                      |
| [542](mods/lizi/lizi-542-thunderhead/)  | 雷暴云砧   | Thunderhead          | 1.0.0              | 立体歌词穿过雷暴云与闪电场景 / Spatial lyrics appear amid storm clouds and lightning                           |
| [552](mods/lizi/lizi-552-rainpavilion/) | 烟雨江南   | Rain Pavilion        | 1.0.0              | 歌词悬在雨中河道上，并倒映在水面 / Lyrics hang over a rainy canal and reflect in the water                     |
| [559](mods/lizi/lizi-559-highway/)      | 落日公路   | Sunset Highway       | 1.0.0              | 镀铬体素字随镜头掠过落日公路 / Chrome voxel lyrics pass along a sunset highway                                 |
| [561](mods/lizi/lizi-561-popart/)       | 波普网点   | Halftone Pop         | 1.0.0              | 波普网点、彩色分镜与立体字块 / Pop-art halftones, colorful cuts, and 3D glyphs                                 |
| [563](mods/lizi/lizi-563-arcade/)       | 体素街机   | Voxel Arcade         | 1.0.0              | 霓虹街机场景中的体素歌词 / Voxel lyrics in a neon arcade scene                                                 |
| [582](mods/lizi/lizi-582-tunnel/)       | 隧道远光   | Tunnel Headlight     | 1.0.0              | 车灯照亮隧道中逐字靠近的体素文字 / Headlights reveal voxel lyrics approaching through a tunnel                 |
| [604](mods/lizi/lizi-604-noir/)         | 黑色电影   | Noir Blinds          | 1.0.0              | 百叶窗光影与烟雾中的立体金属字 / Solid metal lyrics in smoky light cast through blinds                         |
| [614](mods/lizi/lizi-614-portal/)       | 非欧传送门 | Portal Rooms         | 1.0.0              | 镜头穿过传送门，在房间之间切换立体歌词 / The camera crosses portals between rooms of 3D lyrics                 |
| [617](mods/lizi/lizi-617-underwater/)   | 水底教室   | Underwater Classroom | 1.0.0              | 水下教室的黑板上浮现粉笔字块与水纹光影 / Chalk-like glyphs emerge on a blackboard under rippling light         |
| [621](mods/lizi/lizi-621-overpass/)     | 末日高架   | Apocalyptic Overpass | 1.0.0              | 实体歌词立在断裂的高架桥面 / Solid lyrics stand on a broken overpass                                           |
| [628](mods/lizi/lizi-628-paperflash/)   | 纸页快闪   | Paper Flash          | 1.2.1              | 报纸版面轮换，当前词在正文排版中凸显 / Newspaper pages cycle with the current word emphasized in the body text |
| [629](mods/lizi/lizi-629-motionpath/)   | 运动路径   | Motion Path          | 1.0.1              | 立体字形沿曲线移动，运动中的字留下拖影 / Spatial glyphs follow curved paths and leave trails                   |
| [631](mods/lizi/lizi-631-startrack/)    | 星轨跟拍   | Stellar Tracking     | 1.0.1              | 镜头追随星空中的立体歌词，星层呈现视差 / A tracking camera follows spatial lyrics against layered stars        |

LIZI 场景的预览和原始说明见模组仓库。 [lizi-mods](https://github.com/furry-maimai-fork/lizi-mods)

<a id="community-visualizers"></a>

### 社区动画 / Community visualizers

这 16 种动画来自 [Folium Compound 的歌词动画分类](https://folium-compound.cielaniska.top/?c=visualizer)。
[来源清单](mods/community/sources.json)记录了版本、提交、舞台 ID 和上游发布包的 SHA-256。
下表的作者链接指向上游源代码，许可证链接指向本仓库保留的原文。

| 中文       | English      | 版本 / Version | 作者与源码 / Author and source                                          | 许可 / License                                     |
|------------|--------------|----------------|-------------------------------------------------------------------------|----------------------------------------------------|
| 代码编辑器 | Go Code      | 1.2.4          | [Go Code Lyrics contributors](https://github.com/Sayge1/Go-code-lyrics) | [AGPL-3.0](mods/community/go-code-lyrics/LICENSE)  |
| 立体掉落   | 3D Drop      | 2.5.3          | [baiyangmuzz](https://github.com/baiyangmuzz/miside-drop)               | [MIT](mods/community/miside-drop/LICENSE)          |
| 动感波光   | Wave Light   | 1.6.0          | [pomepii](https://github.com/Zhangyx0824/folia-mod-wave-light)          | [MIT](mods/community/wave-light/LICENSE)           |
| 字潮       | Word Tide    | 1.5.0          | [furry-maimai-fork](https://github.com/furry-maimai-fork/zichao)        | [AGPL-3.0](mods/community/zichao/LICENSE)          |
| 巨幕       | Cinerama     | 1.0.0          | [tumuyan](https://cnb.cool/ai-zoomer/fork-from/folia)                   | [AGPL-3.0](mods/community/cinerama/LICENSE)        |
| 已发送     | Delivered    | 1.0.0          | [LIZI](https://github.com/woshi32s/folia-mod-lizi-imessage-504)         | [MIT](mods/community/lizi-imessage-504/LICENSE)    |
| 房间       | Room         | 1.0.0          | [furry-maimai-fork](https://github.com/furry-maimai-fork/room)          | [AGPL-3.0](mods/community/room/LICENSE)            |
| 提示词     | Prompt       | 1.0.12         | [baixiao](https://github.com/baixiao0919/folia-visualizer-mods)         | [MIT](mods/community/visualizer-prompt/LICENSE)    |
| 文字 PV    | Kinetic Text | 1.1.10         | [baixiao](https://github.com/baixiao0919/folia-visualizer-mods)         | [MIT](mods/community/visualizer-kinetic/LICENSE)   |
| 文闪       | Wenflash     | 2.0.1          | [furry-maimai-fork](https://github.com/furry-maimai-fork/wenflash)      | [AGPL-3.0](mods/community/wenflash/LICENSE)        |
| 星潮·银河  | Stardrift    | 1.39.0         | [w0w1w2](https://github.com/w0w1w2/stardrift)                           | [MIT](mods/community/stardrift/LICENSE)            |
| 活字印刷   | Letterpress  | 1.1.8          | [furry-maimai-fork](https://github.com/furry-maimai-fork/letterpress)   | [AGPL-3.0](mods/community/letterpress/LICENSE)     |
| 甜甜歌词   | Sweet Lyrics | 2.4.0          | [WJK](https://github.com/zgp2686/sweet-lyrics)                          | [MIT](mods/community/sweet-lyrics/LICENSE)         |
| 花笺       | Huajian      | 1.2.0          | [wittyfunn](https://github.com/wittyfunn/folia-huajian)                 | [MIT](mods/community/huajian/LICENSE)              |
| 黑胶唱片   | Vinyl Disc   | 1.8.0          | [pomepii](https://github.com/Zhangyx0824/folia-mod-vinyl-disc)          | [MIT](mods/community/vinyl-disc/LICENSE)           |
| 跳一跳     | Hopscotch    | 1.2.0          | [tumuyan](https://cnb.cool/ai-zoomer/fork-from/folia)                   | [AGPL-3.0](mods/community/visualizer-jump/LICENSE) |

轻量播放环境只按需加载当前舞台，共用播放器的时间轴、暂停状态和子歌词。模组设置在内存中读取，
不会运行社区商店、安装器或远程服务。K3Panel 和 Random Pool Plus 提供控制或选择功能，没有作为独立歌词样式列出。

- **提示词**和**文字 PV** 的渲染脚本随包加载，使用可用的本地字体。文字 PV 只包含播放视图，不包含编辑器。
- **花笺**使用本地编排，不启用 AI 服务。**黑胶唱片**、**动感波光**等在有专辑图时使用当前封面。
- **跳一跳**上游声明适配 Folia 0.7.21 至 0.8.0 之前的版本。本项目在内置 0.8.2 中直接接入其渲染入口，已验证加载与跳转。
- [适配代码](visualizers.mjs)处理旧播放时钟接口、暂停跳转、缺失下一句和离线脚本。构建产物的
  `dist/licenses/folium/` 包含来源清单及各模组的许可文件。

These stages run on the player’s timeline. Prompt and Kinetic load their scripts locally. Kinetic provides playback
only,
and Huajian uses local choreography. Hopscotch targets an earlier Folia version upstream. LightMusic loads its stage
directly and has tested rendering and seeking on the embedded 0.8.2 build.

## 模组来源

其中 **52Hz** 来自 Folia Mod Samples 的官方模组 `visualizer52hz` v1.0.1，源码在快照的 `mods/visualizer52hz/`。
LightMusic 在内置浏览器中按需注册该模组，使用 GStreamer 频谱的低频分量进行节拍检测，并沿用 Folia 的透明画布和字幕层。
模组附带的 PixiJS 依 MIT 许可证提供，声明保留在源码包中，并随 `app.asar` 打包到 `dist/licenses/pixi-52hz.txt`。
[Folium 模组市场](https://folium-compound.cielaniska.top/?c=visualizer) · [52Hz 上游源码](https://github.com/chthollyphile/folium-compound/tree/main/mods/official/visualizer52hz)

**IronTime** 来自 voidkio 的社区模组 `iron-time` v1.0.0，源码固定在提交 `9e9fa6c57e9c`，采用 MIT 许可证。
本目录保留了审查版本的 `mod.json`、`client.mjs` 和原始许可。LightMusic 通过 Folium 注册表接入其逐字锻打、火花、冲击波和碎裂动画，沿用模组的透明画布及歌词布局，
并在构建时补充暂停拖动进度后的歌词重绘。
MIT 许可证随 `app.asar` 打包到 `dist/licenses/iron-time.txt`。
[IronTime 模组页面](https://folium-compound.cielaniska.top/?c=visualizer#mod-iron-time) · [固定版本源码](https://github.com/voidkio/iron-time/tree/9e9fa6c57e9c) · [随附源码与许可](mods/iron-time/)

## LIZI

21 个 LIZI 目录各自保留原始 `mod.json`、`client.mjs` 和 `stage.mjs`，共用上游模组的 AGPL-3.0
许可文件。运行入口和场景都从这些源码构建，模组预览图仅用于上游展示。
Folia 构建会将各模组作为独立模块打入 `app.asar`，选中时才加载。体素街机与落日公路保留自己的场景背景，其他效果按各自的模组设置与宿主背景合成。
构建时会等内嵌页面加载后再发送歌词，在画布有可用尺寸后再采样字形。粒子歌词在跳转播放位置时会按目标时间重建粒子和镜头。
源码保留 furry-maimai-fork 的桥接代码版权与 woshi32s 的 LIZI 场景来源。桥接代码的 AGPL-3.0 许可与场景中 three.js r160 的
MIT 许可分别随包保存在
`dist/licenses/lizi-mods.txt` 和 `dist/licenses/lizi-three.txt`。原版 LIZI 场景的授权范围见模组作者的说明。
[提取的模组文件](mods/lizi/) · [模组源码与上游授权说明](https://github.com/furry-maimai-fork/lizi-mods#许可) · [LIZI 原项目](https://github.com/woshi32s/liziair)

## 重新构建

修改或更新渲染器时，用 Node.js 24+、npm 和 tar 重新生成网页资源。构建依赖按上游锁文件安装。
雾笺的离线构建使用 Folia 自带的字体骨架生成笔画。

```powershell
pwsh -File third-party/folia/build.ps1
```

如需编辑上游源码，先把源码包解压，再把 `folia-v0.8.2` 目录传给 `build.ps1 -SourceDirectory`。LightMusic 对上游源码的适配集中在
[build-renderer.mjs](build-renderer.mjs) 和 [visualizers.mjs](visualizers.mjs)。修改渲染器后，先重新生成
`src/main/resources/folia/app.asar`，再重新打包主程序
JAR。
发布时将 Folia 快照、LIZI、IronTime 和社区模组源码、适配及构建脚本随 LightMusic 对应源码一起提供，并保留许可证和
[归属说明](../../src/main/resources/META-INF/lightmusic/NOTICE.md)。
