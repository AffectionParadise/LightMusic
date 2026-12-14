<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img width="200" height="200" alt="LightMusic" src="https://github.com/user-attachments/assets/a309a0f1-9f28-463e-8521-d11011344c68" />
    </a>
</p>

<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img alt="GitHub 发布版本" src="https://img.shields.io/github/v/release/AffectionParadise/LightMusic?display_name=release&amp;style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img alt="GitHub 下载总次数" src="https://img.shields.io/github/downloads/AffectionParadise/LightMusic/total?style=flat-square&amp;label=Downloads" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic">
        <img alt="GitHub Star 数量" src="https://img.shields.io/github/stars/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/forks">
        <img alt="GitHub Fork 数量" src="https://img.shields.io/github/forks/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/issues">
        <img alt="GitHub 未关闭的 Issue 数量" src="https://img.shields.io/github/issues/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="#许可证与对应源码">
        <img alt="AGPL-3.0 许可证" src="https://img.shields.io/badge/license-AGPL--3.0-blue?style=flat-square" />
    </a>
</p>

<h1 align="center">轻音 LightMusic</h1>

<p align="center"><strong>简体中文</strong> · <a href="README.en.md">English</a></p>

<p align="center">基于 Java 25、Swing 和 GStreamer 的桌面音乐播放器，支持本地曲库、多音源搜索和逐字歌词。</p>

<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application"><strong>下载 Windows 版</strong></a>
    · <a href="#使用指南">使用指南</a>
    · <a href="#常见问题">常见问题</a>
    · <a href="#源码运行与打包">开发与打包</a>
    · <a href="https://github.com/AffectionParadise/LightMusic/issues">问题反馈</a>
</p>

## 下载与启动

当前 Windows 便携包面向 x64，内置 Eclipse Temurin 25 JRE，已在 Windows 11 验证。macOS 和 Linux 可从源码运行，欢迎通过 GitHub Issues
反馈兼容性问题。[问题列表](https://github.com/AffectionParadise/LightMusic/issues)

1. 打开 GitHub 官方发布页，在 **Assets** 下选择
   `LightMusic-windows-x64-jdk25.zip`。[官方发布页](https://github.com/AffectionParadise/LightMusic/releases/tag/application)
2. 将压缩包完整解压到有写入权限的目录，保留其中的启动器及运行环境。
3. 运行解压目录中的 `LightMusic.exe`，首次启动时阅读应用内的指南。也可通过主菜单的 **指南** 重新打开。

项目通过 GitHub 发布官方构建。源码及再分发条款见[许可证与对应源码](#许可证与对应源码)。

## 软件截图

<img width="1700" height="1063" alt="轻音桌面音乐播放器界面" src="docs/images/lightmusic-playback.png" />

截图中的主题、功能布局和播放内容仅作展示，实际界面以所用版本为准。

## 软件特性

| 功能       | 支持的操作                                                                                                     |
|------------|----------------------------------------------------------------------------------------------------------------|
| 本地曲库   | 批量添加歌曲文件或导入文件夹，筛选和排序曲目，管理播放队列与本地歌单                                           |
| 在线发现   | 从多个音源搜索歌曲，浏览推荐、榜单、歌单、专辑、歌手、电台、MV 和用户                                          |
| 收藏与歌单 | 收藏在线歌单或曲目，从支持的音源查找并收藏公开歌单，备份和恢复本地音乐列表及收藏                               |
| 播放与音效 | 支持顺序播放、列表循环、单曲循环、随机播放和播完暂停。底栏可打开音效面板，实时调整速度、音调、均衡、声场和滤波 |
| 封面动画   | 播放页的专辑封面在暂停和恢复播放时呈现果冻式缩放                                                               |
| 歌词       | 弹簧式跟随滚动、逐字高亮与光辉效果，支持翻译、罗马音、桌面歌词和时间偏移调整                                   |
| 歌词样式   | 普通歌词和 56 种 Folia 动效，包含 52Hz、IronTime、21 种 LIZI 样式和 16 种社区动画                              |
| MV 与下载  | 播放 MV，设置播放与下载的优先音质或画质，管理音乐、歌词和 MV 下载任务                                          |
| 界面       | 支持迷你模式、自定义主题、字体、背景效果和频谱显示，可按需要隐藏侧边栏标签页                                   |

在线搜索、歌单导入、歌词、音质和画质会随音源、曲目与服务状态变化。

## 使用指南

### 导入本地音乐

在 **本地音乐** 列表中使用 **添加歌曲文件** 或 **添加歌曲文件夹**。文件对话框支持一次选择多个文件。导入文件夹时，程序读取所选文件夹中的受支持文件，子文件夹需分别导入。

列表支持 `Ctrl` 多选、`Shift` 连续选择和 `Ctrl+A` 全选。选中曲目后打开右键菜单，即可按列表类型执行添加到播放队列、添加到收藏或打开文件所在位置等操作。

### 搜索与收藏在线歌单

1. 在 **音乐馆** 顶部输入关键词，按分类选择音源。切换到已有相同搜索条件和结果的分类时，保留页码、选中项和滚动位置。需要更新时，可再次提交搜索。
2. 从支持的音源导入公开歌单时，无需登录。可在 **用户** 标签页搜索用户名，在结果中右键选择 **查看用户歌单**，找到歌单后收藏。
3. 已知歌单 ID 时，可在 **歌单** 标签页启用 **歌单 ID** 搜索并输入该 ID。是否能查询到结果取决于音源支持和歌单的访问权限。

### 播放、歌词与下载

- **普通**样式把封面、歌曲信息和播放控件放在左栏，窄窗将歌词放在顶部信息与下方控件之间。Folia 保持全幅背景和紧凑底栏。
- 滚轮、拖动或 Page Up、Page Down 可浏览歌词。按 Home 或点击返回按钮可立即回到当前行，停止操作约 5
  秒后也会自动恢复。双击歌词、点击时间戳或选中后按 Enter，播放位置立即跳转，歌词平滑移至锚点。暂停时定位仍保持暂停。
- 在 **播放栏 → 歌词** 打开桌面歌词。默认透明单行，**设置 → 歌词 → 桌面歌词** 可预览和选择双语或跟唱。双语显示当前句的翻译、罗马音或繁体，跟唱预告下一句。
- 悬停桌面歌词可调字号、底衬、透明度和时间偏移。拖动文字移动窗口，按住 Shift 水平移动，拖两侧边缘调宽。锁定后可从托盘或播放栏的歌词菜单解锁，也可将窗口移回当前屏幕。
- 拖动时间条可预览时间和歌词，松开后才提交定位。点击右侧时间可切换总时长和剩余时间。
- 暂停时，专辑封面向中心缩小并轻微回弹，恢复播放时弹回原尺寸。横向和纵向以不同节奏伸缩，呈现果冻般的形变。
- **普通**样式随当前行平滑滚动，相邻歌词依次移动并轻微回弹。当前行放大，上一行恢复常规字号。高亮逐字或逐段推进，较长的片段会叠加两侧渐隐的光辉。
- 在 **设置 → 歌词 → 歌词列表样式** 中选择样式，也可以用播放页底部的 **切换歌词样式** 按钮打开四列快捷菜单。选择会随设置保存。
  [完整歌词样式清单](third-party/folia/README.md#歌词样式一览)
- Folia 动效通常需要可滚动的歌词时间轴。歌词缺失或无法滚动时，播放页显示普通歌词视图，已选样式仍会保留。**52Hz**
  可在无歌词时继续播放动效。
- **52Hz** 随节拍从字形轮廓扩散年轮，纯音乐时从随机位置扩散。**IronTime** 按逐字时间轴呈现锻打、火花、冲击波与冷却碎裂。
  [52Hz 模组](https://folium-compound.cielaniska.top/?c=visualizer#mod-visualizer52hz) · [IronTime](https://github.com/voidkio/iron-time)
- 另有 [16 种社区动画](third-party/folia/README.md#community-visualizers)，包括随专辑封面变化的黑胶唱片、逐字排版的活字印刷和文字
  PV。花笺使用本地编排，文字 PV 仅提供播放视图。
- 内置的 21 种 **LIZI** 样式包括粒子歌词、落日公路、体素街机和纸页快闪。首次使用 Folia 动效时，LightMusic 会按需下载
  Chromium。运行库安装后，内置样式可以离线渲染。
  [LIZI 模组](https://github.com/furry-maimai-fork/lizi-mods) · [来源与构建说明](third-party/folia/README.md#lizi)
- 用播放页的子歌词选项切换翻译、罗马音或繁体。支持的日语歌词可在应用内生成罗马音。带底部字幕的 Folia 样式会显示当前选中的子歌词。
  歌词早于或晚于人声时，可在 **普通** 样式的歌词右键菜单调整偏移量。切回 Folia 样式后，偏移量仍然生效。
- 为本地歌曲加载歌词时，请将同名的 `.lml` 或 `.lrc` 与音频放在同一目录。例如，`歌曲.mp3` 对应 `歌曲.lml` 或 `歌曲.lrc`
  。读取顺序为 LML、LRC、音频文件中的内嵌歌词。
- 在 **设置 → 下载** 中可打开随歌曲下载歌词的选项，并优先保存含逐字时间轴的 LML。歌词实际可用的时间轴精度取决于音源。
- **播放** 和 **下载** 分别控制播放与下载的优先音质和画质。下载质量以音源实际提供的版本为准。

### 主题与配色

从标题栏的换肤菜单或 **设置 → 主题与配色 → 管理主题** 打开主题库。单击卡片预览，双击或点 **应用主题** 确认。按 Esc
或关闭主题库会还原预览前的主题。收藏和最近使用的主题也会出现在换肤菜单中。

- 内置 19 套预设。复制预设后可以更换背景、调整底栏遮罩、按用途修改颜色。编辑器同步预览列表、歌词和进度条，显示正文与底色的对比度。
- **跟随主题** 使用预设或自定义主题的明暗模式。**自动** 根据图片亮度调整，**跟随系统** 读取系统外观，无法读取时参考系统窗口颜色。也可以固定为浅色或深色。
- 配色来源可选主题、封面或融合。封面缺失或没有合适的颜色时会回到主题配色。Folia、频谱及桌面歌词另有配色选项。可单独关闭主题过渡动画或背景可读性增强。
- 用 `.lmt` 文件分享和导入主题。导入时生成新 ID，原图和已有主题保持独立。归档操作会从列表移除主题，已保存的主题目录会移到
  `resource/themes/archived-*`。归档前可导出一份，方便以后重新导入。

### 背景效果

在 **设置 → 外观 → 背景效果** 中打开 **系统级毛玻璃**
，可以透过主窗口看到模糊的桌面和其他窗口。该选项默认关闭。窗口阴影和圆角独立于毛玻璃开关，最大化时自动收起。系统不支持模糊时，应用会使用原有背景。

- **Windows** 需要 Windows 10 1803 或更高版本开启透明效果并关闭高对比度模式。Windows 11 使用系统圆角和投影。
- **macOS** 使用 AppKit 窗口阴影和系统材质。开启“降低透明度”或“增强对比度”时停用模糊。使用模块化 JDK 时，如果无法访问 Cocoa
  窗口，可在启动参数中加入 `--add-exports=java.desktop/sun.awt=ALL-UNNAMED`、
  `--add-exports=java.desktop/sun.lwawt=ALL-UNNAMED` 和 `--add-exports=java.desktop/sun.lwawt.macosx=ALL-UNNAMED`。
  这些参数只用于排查 macOS 的特定窗口功能。
- **Linux** 在支持逐像素透明的合成桌面上绘制圆角和阴影。毛玻璃需要 X11 或 XWayland 合成器声明并启用 KDE 背景模糊协议，例如开启模糊特效的
  KWin。原生 Wayland 工具包使用普通背景。

**开启后，其他背景和背景动效会暂停。** 主题图片、专辑封面背景和场景预设不再生效，背景编辑和快捷预设暂时禁用，迷你播放器和对话框改用纯色底。关闭毛玻璃并应用后，各场景自动恢复原设置。

点击播放栏工具区的 **背景效果**，或打开 **设置 → 外观 → 背景效果 → 编辑背景**。右键点击播放栏的背景按钮可以直接应用预设。面板左侧显示当前画面，右侧按用途分为四页。

| 页面     | 可调整的内容                                                                                                                   |
|----------|--------------------------------------------------------------------------------------------------------------------------------|
| 背景样式 | 从主题、专辑封面、本地图片或指定颜色取材。支持原图、主色、线性渐变、径向渐变、柔光、流体、云雾、迷幻纹理、极光、网格渐变与黑胶 |
| 画面调整 | 缩放、模糊、暗角、颗粒、亮度、对比度、饱和度和色温。每一项都能单独重置                                                         |
| 动态效果 | 静止、缓慢旋转、呼吸缩放、平缓漂移、流动、音乐律动与鼠标视差。可调整速度、强度及背景切换时长                                   |
| 高级     | 自动调整对比度、暗色遮罩和动态帧率上限。主题设置中的可读性和减少动态选项优先                                                   |

- **场景** 默认继承全局配置。选择主界面、普通播放页、Folia 播放页、对话框或迷你窗口后修改参数，会自动建立独立配置。打开
  **继承全局** 可重新跟随全局。对话框与迷你窗口使用静态画面。
- **预设** 包括原景、柔雾、浮光、极夜、晨曦、律动、星云、纯净。内置预设保留当前素材，自定义预设也会记录素材。点击 **保存**
  确认全部修改，取消、关闭或按 Esc 会放弃本次编辑和预设更改。
- **音乐律动** 直接使用播放频谱，隐藏频谱视图仍可使用。主界面与 Folia 会减弱动态，窗口隐藏或最小化时停止动画。暂停播放时动态逐渐停止，鼠标视差仍可响应移动。
- **本地图片** 按路径引用，迁移应用时需要一并保留图片。没有专辑封面或本地图片不可读时回退到主题背景。首次使用新版会自动迁移旧版背景配置。

### 设置速查

在 **设置 → 常规 → 界面语言** 中切换简体中文和 English，在 **设置 → 外观 → 界面字体** 中选择字体。点击 **应用** 或
**保存** 后立即生效，无需重启。

| 设置页     | 主要选项                                                         |
|------------|------------------------------------------------------------------|
| 外观       | 字体、窗口大小、圆角与阴影、毛玻璃衬底、滚轮距离、列表和导航     |
| 歌词       | 样式、对齐、时间偏移、恢复跟随延时、桌面歌词布局、置顶和透明度   |
| 主题与配色 | 主题库、明暗模式、封面取色、遮罩、播放页配色和频谱样式           |
| 迷你模式   | 置顶、贴边自动收起、显示当前歌词                                 |
| 播放       | 音质、启动音量、视频独立音量与控制栏、队列、过渡、音效和恢复播放 |
| 音频输出   | 输出设备、模式、采样率与位深                                     |
| 本地音乐   | 扫描子文件夹、最短音频时长、记住排序字段和方向                   |
| 下载       | 质量偏好、文件命名、同名处理、并发任务数和歌词下载               |
| 常规       | 启动方式、窗口状态记忆、更新检查、界面语言、关闭操作和历史记录   |
| 搜索与推荐 | 输入建议、自动热搜、默认来源、分类来源记忆和每页数量             |
| 网络与缓存 | 网络参数、缓存容量、退出清理策略、歌曲和 MV 下载目录             |
| 播放引擎   | GStreamer 运行环境、缓冲、插件与音频管线诊断                     |
| 快捷键     | 播放、音量、静音、桌面歌词、迷你模式、主窗口和视频全屏           |

启动方式和窗口状态在下次启动时生效。托盘不可用或原显示器已断开时，程序会回退到可用的窗口或显示器。
下载命名模板支持 `{title}`、`{artist}` 和 `{id}`，必须包含 `{title}`。例如 `{artist} - {title} [{id}]`，扩展名会自动添加。

搜索来源和每页数量在下次启动时生效，部分来源会限制返回条数。关闭自动获取热搜后仍可手动刷新。
最短音频时长设为 0 时保留所有音频。开启排序记忆后，添加歌曲和重新导入会沿用列表菜单中最近选择的排序方式。
音乐和视频下载遇到同名文件时可自动重命名、跳过或询问。缓存超限时，可选择退出时清空、按修改时间清理旧文件或手动管理。
新增的音量、歌词和窗口快捷键默认未绑定，仅在应用有键盘焦点时响应。隐藏主窗口后可通过托盘恢复。

### 默认快捷键

以下按键由应用窗口处理，可在设置中修改。

| 操作            | 默认按键                    |
|-----------------|-----------------------------|
| 播放或暂停      | `Ctrl+F5`                   |
| 上一首 / 下一首 | `Ctrl+←` / `Ctrl+→`         |
| 快退 / 快进     | `Ctrl+Alt+←` / `Ctrl+Alt+→` |
| 视频窗口全屏    | `F11`                       |

## 数据、备份与更新

字体、图标、默认主题、Folia 渲染资源和 Windows x64 原生运行库随主程序 JAR 分发。应用将本地配置和数据保存到工作目录，使用
Windows 发布包时通常是解压后的程序目录。

| 文件或目录                          | 用途                                                           |
|-------------------------------------|----------------------------------------------------------------|
| `config.lmd`                        | 保存界面和播放偏好，以及本地曲库、收藏、历史等应用状态         |
| `resource/themes/`                  | 自定义主题清单、独立背景图片与归档                             |
| 旧版自定义主题的图片路径            | 兼容旧配置中记录的路径，首次编辑并保存时将图片复制到新主题目录 |
| `resource/folia/`                   | 首次使用 Folia 时下载的 Chromium 及其浏览器缓存                |
| `cache/`                            | 默认缓存目录，图片缓存等会写到这里，可在设置中更换目录         |
| `download/music/` 和 `download/mv/` | 默认歌曲和 MV 下载目录，可在设置中分别更换                     |

- 在 **设置 → 常规** 中备份本地音乐列表和收藏列表，应用会导出 JSON。换电脑时仍需迁移音视频文件，并保证本地曲库记录的路径可访问。
- 迁移应用数据前，先退出应用，再备份 `config.lmd` 和自定义主题图片。需要保留的下载文件可一并复制。
- 在主菜单选择 **检查更新**，查看当前版本、发布版本和更新内容。启动时自动检查仅在发现新版本时提示。
  选择 **下载更新** 后，校验通过即可点 **重启更新**。选择 **以后再说** 会保留已校验的更新包。
- 从 Java 8 版首次升级时，退出并备份原目录。将完整的 Java 25 包解压到**新目录**，复制配置和自定义主题，保留旧版以便回退。只替换 JAR 将无法启动。详见[升级与恢复](docs/jdk-migration.md)。

## 常见问题

### 无法启动或界面资源缺失

确认已经完整解压发布包，程序以解压目录为工作目录，且该目录可写。若从源码启动，请检查 IDE 使用的 JDK 版本，并确认
`src/main/resources` 已标记为资源目录。从 IDE 运行时可在控制台查看异常堆栈。

### 为什么同一首歌在不同音源的表现不一样

不同音源提供的音频、歌词和元数据可能不同。当原音源无法提供可用地址时，程序会尝试按曲名、歌手、专辑和时长等信息寻找其他音源的版本。遇到同名曲目或不同录音版本时，可尝试手动换源，并核对歌手和专辑。

### 歌词动效无法加载

首次使用 Folia 动效时，确认应用可以下载 Chromium，且工作目录中的 `resource/folia/` 可写。源码运行或重新打包时，检查主程序
JAR 内是否包含 `folia/app.asar`。
遇到渲染错误时，可以切换到 **普通** 样式继续查看歌词。反馈时请注明样式、歌词使用逐行还是逐字时间轴、播放位置，以及问题发生在播放、暂停还是拖动进度时。
[Folia 资源与构建](third-party/folia/README.md)

### GStreamer 运行环境与解码

Windows x64 版 Java 25 可直接使用 [内置 GStreamer](src/main/resources/gstreamer)。IDE 和 JAR 启动时都将运行库按需释放到
`~/.lightmusic/runtime/gstreamer/<清单指纹>/`，并按 SHA-256 校验、修复缺失或损坏的文件。
更换运行时后可在退出播放器后清理旧版缓存。其他平台请安装与 JVM
架构一致的 [GStreamer 1.20+](https://gstreamer.freedesktop.org/download/) 及播放插件。

Windows x64 默认加载校验过的内置运行库，只有显式设置 `-Dlightmusic.gstreamer.home=受信任的绝对路径` 时才使用指定安装。
自备运行时需保留 `bin/`、`lib/` 和 `libexec/` 的目录结构。更新内置文件时同步更新对应的 `runtime.sha256`，每行采用小写
SHA-256、两个空格和以 `/` 分隔的相对路径。

如果搜索能取得歌曲地址，但 HTTPS 播放停在 0 秒并提示 `TLS support is not available`，请检查是否有旧版外置运行库覆盖内置版本。
本项目的 Windows x64 运行库通过 `lib/gio/modules/gioopenssl.dll` 为 `souphttpsrc` 提供 TLS 支持。打包时请保留该目录及配套的
OpenSSL 库。
内置运行库还包含 AIFF、HLS 和 MPEG-TS 解析器。部分 HLS 分片使用 ADTS 封装的 AAC，请保留 `gstlibav.dll` 和
`bin/` 下配套的动态库。仅有 Windows 系统的 AAC 解码器时，这类分片可能无法播放。

常规网络请求仍使用 OkHttp。`DesktopUtil.impersonateGet` 通过 JNA 按需调用
[libcurl-impersonate v2.4.2](https://github.com/lexiforest/curl-impersonate/releases/tag/v2.4.2)，默认使用 `chrome131`。
Windows x64 版已内置动态库，其他平台仅在使用该方法时需要单独安装兼容库。无需另外打包 Python、curl 或 FFmpeg 可执行文件。

播放器使用运行时提供的解码器直接播放 FLAC 和其他支持的音视频。在线播放还需要 HTTP/TLS
和相应的流媒体插件。遇到缺少解码器的错误，请检查运行时是否安装了相应插件。

### 音效与播放速度

底栏的 **音效** 面板包含速度与音调、均衡器、声场、特殊音效和高级五个标签页。速度与底栏速度按钮共用，音效参数也应用于 MV。
总开关旁路可选音效并保留当前播放倍率。自定义均衡器预设随配置保存。
内置均衡器预设覆盖常见曲风、人声、对白和频段增减。升级时保留已保存的频段增益和自定义预设。
[频谱](docs/spectrum-design.md)显示在普通歌词页的时间条上方。右键点击频谱或底栏更多菜单中的频谱按钮，可预览八种样式、调整配色和响应速度。
[迷你播放器](docs/mini-player-design.md)可拖动右边缘调整宽度。双击封面进入播放页，更多菜单可开启当前歌词、置顶和贴边自动收起。

独立变调需要当前运行时提供 GStreamer 的 SoundTouch `pitch` 插件，可运行 `gst-inspect-1.0 pitch` 检查。
缺少可选插件时，面板会标记相关控件。保调变速使用 `scaletempo`，磁带变速随倍率改变音调。
自备 Windows 运行时时，请保留插件目录中的 `gstsoundtouch.dll`。
使用单独的插件目录时，可通过 `-Dlightmusic.gstreamer.plugin.path=目录` 指定。
[GStreamer SoundTouch 文档](https://gstreamer.freedesktop.org/documentation/soundtouch/pitch.html)

### 播放过渡与音频输出

在 **设置 → 播放** 可选择普通切歌、无缝播放或交叉淡化，并配置预加载、播放与暂停音量渐变、停止淡出和启动时的恢复行为。
无缝播放在兼容的连续音源之间使用 GStreamer 的 `about-to-finish`。交叉淡化使用两个并行的播放会话，由共享输出设备混音。
启用交叉淡化时，Windows 音乐播放使用共享输出以便两个会话同时发声。

在 **设置 → 音频输出** 可选择系统默认设备或指定设备，并调整低延迟、采样率、位深、重采样质量和音效旁路。
底栏音量面板提供设备快速切换。Windows 独占端点打开失败时自动尝试共享模式。
实际采样率与位深取决于设备协商。能否实现 bit-perfect 播放还取决于音效、软件音量、格式转换和驱动。
[GStreamer WASAPI 输出文档](https://gstreamer.freedesktop.org/documentation/wasapi/wasapisink.html)

### 系统文件选择器

导入、导出和选择目录时，Windows 使用资源管理器的系统对话框，macOS 使用 AppKit 面板。Linux 需要在 `PATH` 中提供 KDialog 或
Zenity，KDE 优先使用 KDialog，其他桌面优先使用 Zenity。

### 如何调整缓存用量

在 **设置 → 网络与缓存** 中查看缓存路径与大小上限。需要清理时可在主菜单选择 **清空播放缓存**。下载文件保存在单独设置的下载目录。

## 源码运行与打包

### 开发环境

使用稳定版 **JDK 25** 和 Maven 3.9.x。推荐 Eclipse Temurin x64。将 `JAVA_HOME` 指向完整开发 JDK，检查
`java -version`、`javac -version` 和 `mvn -version` 均为 25。两个工程都使用 `--release 25`，保持 classpath 运行，
Maven 显式执行 Lombok 注解处理。文件编码检测复用 ICU4J。

### 从源码运行

```shell
git clone https://github.com/AffectionParadise/LightMusic.git
cd LightMusic
mvn clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/runtime-lib
mvn -f LightMusic-Updater/pom.xml clean package
java scripts/Checks.java
java --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -cp "target/classes;target/runtime-lib/*" net.doge.App
```

上面的启动命令使用 Windows 类路径分隔符。macOS 和 Linux 将 `;` 换成 `:`，并安装匹配 JVM 架构的 GStreamer 运行库与插件。
IDEA 导入根 POM 后，项目、模块、Maven 导入器和运行器均选 JDK 25，选择共享运行配置 `LightMusic`。从 `App.main` 创建的临时配置可能缺少上方两项 JVM 参数，可在“虚拟机选项”中补齐。工作目录默认为仓库根目录。
更新器单独导入，其入口也叫 `net.doge.App`，两个模块的类路径必须分开。更多检查组见[迁移与构建说明](docs/jdk-migration.md)。

### 维护内置主题

编辑 [theme/presets.json](theme/presets.json) 后，在项目根目录用参数 `theme`
运行 [LMDataGenerator](src/test/java/net/doge/tools/LMDataGenerator.java)
，重新生成 [themes.lmd](src/main/resources/lmdata/themes.lmd) 后再打包。主题 ID
用于保存选择和收藏，改名只需更新中英文语言文件。同一命令会从 [theme/images](theme/images)
读取原图并生成 [theme-images.lmd](src/main/resources/lmdata/theme-images.lmd)。修改预设或背景后，请将源文件和两个资源包一起纳入版本管理。修改主题时可运行测试入口
`net.doge.ui.ThemeChecks` 检查预设资源、对比度、配置迁移与主题包导入导出。

### 维护界面图标

在仓库根目录向 LMDataGenerator 传入 `favicon`，可从 [品牌标记](icon/brand/mark.svg)
单独生成透明的 [32×32 favicon.ico](favicon.ico)。

图标源文件按用途放在 [icon/](icon) 下。常规图标采用 `24 × 24` 画布、圆形线帽和圆角连接，默认显示尺寸由 SVG 的
`width` 和 `height` 指定。相同动作可在多个控件中复用同一份 SVG。两张收款码位于 `icon/payment/`，保留原始 PNG 供启动校验。

1. 在对应分类中添加或修改 SVG。例如 `icon/player/output.svg` 对应资源键 `player.output`。图形应自包含，避免引用系统字体或外部图片。
2. 在项目根目录运行 [LMDataGenerator](src/test/java/net/doge/tools/LMDataGenerator.java) 的 `main`
   方法。生成器会检查重名及不可见图标，并更新 [icon.lmd](src/main/resources/lmdata/icon.lmd)。
3. 重新构建主项目，连同 SVG 一起提交更新后的资源包。控件通过 `ThemeIcon.load("player.output", 20)` 加载图标，传入逻辑尺寸即可。主程序使用
   JAR 内的资源包，发布时无需复制源图标目录。

### 生成 Windows 发布包

在安装了 x64 JDK 25 和 Maven 的 Windows 主机运行 [release.cmd](release.cmd)。脚本依次构建两个工程，运行离线检查，
使用 jpackage 和完整 Temurin 25 JRE 制作便携包，再用包内 Java 验证安装目录与 ZIP。默认下载固定版本的 JRE 并校验 SHA-256，
也可以将 `LIGHTMUSIC_JRE` 指向已校验的本地 Temurin 25 x64 JRE。Maven 不在 PATH 中时，可用 `LIGHTMUSIC_MVN` 指定 mvn.cmd 的路径。

产物位于 `out/release/<构建时间>/`，包括可直接启动的 `LightMusic/`、`LightMusic-windows-x64-jdk25.zip` 和同名的
`.sha256` 文件。脚本只在本地生成文件。发布时保持 ZIP 名称和 `application` 标签，发布标题包含版本号。
`LightMusic.exe` 使用 `runtime/`、`app/LightMusic.jar` 和 `app/lib/`。更新器由播放器复制到独立目录后通过
`java -jar Updater.jar` 启动，等待旧进程退出并保留用户数据。请保留运行时和模组的许可证、归属及源码说明。

本地打包成功后默认保留最近 3 次构建。需要长期保留某一版时，在对应时间目录内创建空文件 `.keep`。
环境变量 `LIGHTMUSIC_KEEP_RELEASES` 可调整保留数，设为 `0` 关闭清理。已有改动或校验不通过的目录会保留。

维护者可以在配置好 GitHub 令牌后运行 [publish.cmd](publish.cmd) 构建并上传，或手动触发 [GitHub Actions 发布流程](.github/workflows/publish.yml)。
请先阅读[发布前检查与回滚](docs/jdk-migration.md#发布到-github)和[工具栏设计建议](docs/toolbar-review.md)。

发布二进制时，在同一发布页提供与构建提交对应的完整源码压缩包及源码入口，包括 `third-party/folia/` 中的上游快照、
LIZI、IronTime 和社区模组源码、适配和构建脚本，以及本次发布使用的启动器配置。
发布前可在新目录验证 **普通**、**52Hz**、**IronTime** 和一个 **LIZI** 样式。内置样式的渲染资源随主程序 JAR 分发，Chromium
首次使用时按需下载。
[渲染器源码与构建](third-party/folia/README.md) · [许可证与对应源码](#许可证与对应源码)

## 项目结构

[第二轮架构审查与拆分建议](docs/architecture-review.md) 记录重构前后的依赖变化、已拆分的职责和后续工作。

[项目结构后续建议](docs/structure-roadmap.md)
覆盖包依赖、页面、类、成员与方法的拆分顺序。[视频模块专项建议](docs/video-review.md)列出打开、重连、全屏、字幕和性能的验收场景。

[歌单等实体详情页设计建议](docs/resource-page-design.md)涵盖响应式布局、逐层返回、播放范围、键盘操作和异常恢复。

[包结构与职责](docs/package-architecture.md)和[播放页设计](docs/playback-design.md)说明各模块的协作方式与回归检查。

| 路径                                                                                                     | 职责                                                        |
|----------------------------------------------------------------------------------------------------------|-------------------------------------------------------------|
| [`net.doge.app`](src/main/java/net/doge/app)                                                             | 启动校验、线程池和退出清理                                  |
| [`net.doge.ui.shell`](src/main/java/net/doge/ui/shell)                                                   | 主窗口及主导航、音乐馆二级导航                              |
| [`net.doge.ui.playback`](src/main/java/net/doge/ui/playback)                                             | 播放页、歌曲信息、底栏、进度条和音效面板                    |
| [`net.doge.ui.lyrics`](src/main/java/net/doge/ui/lyrics)                                                 | 普通、桌面和 Folia 歌词视图                                 |
| [`net.doge.ui.catalog`](src/main/java/net/doge/ui/catalog)                                               | 在线检索、资源详情和列表渲染                                |
| [`net.doge.ui.settings`](src/main/java/net/doge/ui/settings)                                             | 设置导航、卡片和锚点                                        |
| [`net.doge.ui.widget`](src/main/java/net/doge/ui/widget)                                                 | 共用的 Swing 控件和布局                                     |
| [`net.doge.playback`](src/main/java/net/doge/playback)                                                   | 播放控制、队列决策、音频处理与 GStreamer 会话               |
| [`net.doge.lyrics`](src/main/java/net/doge/lyrics)                                                       | 逐行解析、子歌词匹配、时间轴和转写                          |
| [`net.doge.library`](src/main/java/net/doge/library)                                                     | 本地音频、歌单和有序曲目集合                                |
| [`net.doge.download`](src/main/java/net/doge/download)                                                   | 下载任务、状态和进度通知                                    |
| [`net.doge.catalog`](src/main/java/net/doge/catalog)                                                     | 在线资源模型、查询接口和跨平台换源匹配                      |
| [`net.doge.sdk`](src/main/java/net/doge/sdk)                                                             | 平台适配器、并发请求聚合与平台专属参数                      |
| [`net.doge.config`](src/main/java/net/doge/config)                                                       | 配置迁移、校验、备份恢复及数据编解码                        |
| [`net.doge.infra`](src/main/java/net/doge/infra)                                                         | HTTP、文件、缓存、日志和资源归档                            |
| [`net.doge.platform`](src/main/java/net/doge/platform)                                                   | 系统文件选择器、快捷键和计时器                              |
| [`net.doge.i18n`](src/main/java/net/doge/i18n)                                                           | 语言切换和本地化文本                                        |
| [`src/test/java/net/doge/tools/`](src/test/java/net/doge/tools)                                          | 资源生成和开发工具，不随播放器 JAR 发布                     |
| [`src/main/resources/`](src/main/resources)                                                              | 启动清单、默认资源包、Windows x64 原生运行库和 Folia 渲染器 |
| [`third-party/folia/`](third-party/folia)                                                                | Folia 快照、模组源码、许可及渲染资源构建脚本                |
| [`scripts/`](scripts) | 独立检查入口、Windows 便携包构建和校验 |
| [`gstreamer/`](src/main/resources/gstreamer)、[`curl-impersonate/`](src/main/resources/curl-impersonate) | Windows x64 原生运行库及校验清单                            |
| [`font/`](font)、[`icon/`](icon)、[`theme/`](theme)                                                      | 生成内置字体、图标和主题资源包使用的原始素材                |
| [`LightMusic-Updater/`](LightMusic-Updater)                                                              | 独立更新器，校验、解压更新包并重新启动主程序                |

### 主要流程与代码入口

- [App](src/main/java/net/doge/App.java) 委托 [Bootstrap](src/main/java/net/doge/app/Bootstrap.java) 初始化
  Swing，再由事件线程打开 [MainFrame](src/main/java/net/doge/ui/shell/MainFrame.java)。
- [PlaybackController](src/main/java/net/doge/playback/PlaybackController.java)
  将控制区和歌词绑定到当前会话。[QueueOrder](src/main/java/net/doge/playback/queue/QueueOrder.java) 为预加载和实际切歌提供统一的顺序决策。
- [GstMediaSession](src/main/java/net/doge/playback/engine/gstreamer/GstMediaSession.java) 负责解码、媒体定位、音效处理和频谱采样。
- **在线换源时**
  ，请求层按曲目信息筛选其他音源的候选，再按匹配结果尝试获取可用地址。[MusicUrlReq.java](src/main/java/net/doge/sdk/service/music/info/MusicUrlReq.java) · [MusicSourceMatcher.java](src/main/java/net/doge/catalog/match/MusicSourceMatcher.java)
- **显示歌词时**
  ，先解析逐行和逐字时间轴并匹配子歌词，再由歌词列表控制视口跟随和逐行回弹，由高亮组件绘制进度、文字位移和光辉。[LyricData.java](src/main/java/net/doge/lyrics/LyricData.java) · [LyricList.java](src/main/java/net/doge/ui/lyrics/LyricList.java) · [HighlightLyric.java](src/main/java/net/doge/ui/lyrics/HighlightLyric.java)
- **使用 Folia 样式时**，LightMusic
  将歌词、子歌词、播放时钟和频谱送入内嵌渲染器，样式使用稳定的标识保存。[LyricListStyle.java](src/main/java/net/doge/ui/lyrics/LyricListStyle.java) · [FoliaTimeline.java](src/main/java/net/doge/ui/lyrics/folia/FoliaTimeline.java) · [FoliaLyricPanel.java](src/main/java/net/doge/ui/lyrics/folia/FoliaLyricPanel.java)
- **保存设置时**
  ，主窗口按模块保存设置和运行状态，并在启动后恢复。[SettingDialog.java](src/main/java/net/doge/ui/settings/SettingDialog.java) · [分组配置键](src/main/java/net/doge/config/keys)

### 主要依赖

| 依赖                                 | 用途                                   |
|--------------------------------------|----------------------------------------|
| Swing、JNA                           | 桌面界面、文件和目录选择、本地系统调用 |
| GStreamer、gst1-java                 | 音视频播放、均衡器与频谱               |
| JCEF、Folia                          | 内嵌 Chromium 与歌词动效渲染           |
| OkHttp、Fastjson2、Jsoup             | HTTP 请求、JSON 数据处理和 HTML 解析   |
| jaudiotagger                         | 音频元数据读写                         |
| JNA、libcurl-impersonate             | 原生接口及浏览器配置请求               |
| JSVG                                 | 按界面缩放比例渲染 SVG 图标            |
| Thumbnailator、JH Labs、ImageIO 扩展 | 图片缩放、滤镜、WebP 与 JPEG 解码      |
| Kuromoji、OpenCC4J、ICU4J            | 日语分词、繁简转换及文本处理           |
| Lombok                               | 源代码编译时生成方法与构造器           |

版本与传递依赖以 Maven 配置为准。[主项目 pom.xml](pom.xml)

## 问题反馈与贡献

提交问题前，可先查看上面的常见问题并搜索 GitHub Issues。反馈时请附上 LightMusic
版本、操作系统版本、复现步骤、预期行为和实际表现。如果问题与在线曲目有关，请附上音源、歌名、歌手及发生问题的环节。歌词问题可附最小可复现的时间轴片段，界面问题可附截图或录屏。源码运行遇到异常时，可附相关控制台错误和堆栈。请先移除日志和截图中的账号、Cookie
或个人文件路径。[提交问题或功能建议](https://github.com/AffectionParadise/LightMusic/issues/new/choose)

提交代码改动时，请在 Pull Request
中说明改动原因、影响范围和验证结果。涉及界面时可附截图，涉及播放、歌词或换源时可附相应的复现样例。[Pull Requests](https://github.com/AffectionParadise/LightMusic/pulls)

## 鸣谢

- Folia 维护者与 Folia Mod Samples 提供歌词渲染器及 52Hz
  模组。[Folia](https://github.com/chthollyphile/folia-major) · [Folium Compound](https://github.com/chthollyphile/folium-compound)
- [Folium Compound 社区](https://folium-compound.cielaniska.top/?c=visualizer)
  提供更多歌词动画。[作者、源码与许可证](third-party/folia/README.md#community-visualizers)
- voidkio 提供逐字锻打效果。[IronTime](https://github.com/voidkio/iron-time)
- furry-maimai-fork 提供 Folium 移植，woshi32s 创作原版 LIZI
  场景。[lizi-mods](https://github.com/furry-maimai-fork/lizi-mods) · [liziair](https://github.com/woshi32s/liziair)

以下是为本项目提供了思路的开源项目(排名不分先后)，本人通过学习他们的源码，用自己的技术重构出一部分代码，为本项目添砖加瓦：

- [Binaryify/NeteaseCloudMusicApi](https://github.com/Binaryify/NeteaseCloudMusicApi)
- [ecitlm/Kugou-api](https://github.com/ecitlm/Kugou-api)
- [MakcRe/KuGouMusicApi](https://github.com/MakcRe/KuGouMusicApi)
- [jsososo/QQMusicApi](https://github.com/jsososo/QQMusicApi)
- [QiuYaohong/kuwoMusicApi](https://github.com/QiuYaohong/kuwoMusicApi)
- [jsososo/MiguMusicApi](https://github.com/jsososo/MiguMusicApi)
- [SocialSisterYi/bilibili-API-collect](https://github.com/SocialSisterYi/bilibili-API-collect)
- [lyswhut/lx-music-source](https://github.com/lyswhut/lx-music-source)
- [QiuChenlyOpenSource/MusicDownload](https://github.com/QiuChenlyOpenSource/MusicDownload)
- [CharlesPikachu/musicdl](https://github.com/CharlesPikachu/musicdl)

## 许可证与对应源码

LightMusic 和 LightMusic Updater 按 GNU Affero General Public License 第 3 版（`AGPL-3.0-only`）分发。旧版曾使用的 Apache
2.0
许可证正文和版权声明随附保存。[AGPL-3.0 许可证](LICENSE) · [软件版权及归属说明](src/main/resources/META-INF/lightmusic/NOTICE.md)

Folia 渲染器和官方 **52Hz** 模组沿用上游 AGPL 许可，其中 PixiJS 使用 MIT 许可。**IronTime** 使用 MIT 许可。 **LIZI** 模组的
Folium 桥接代码按 AGPL-3.0 提供，原版场景的来源和授权范围见模组作者的说明，场景内的 three.js 使用 MIT 许可。
其余社区动画采用 MIT 或 AGPL-3.0，详见[各模组许可](third-party/folia/README.md#community-visualizers)。
[Folia 源码与构建](third-party/folia/README.md) · [LIZI 授权说明](https://github.com/furry-maimai-fork/lizi-mods#许可) · [随包归属说明](src/main/resources/META-INF/lightmusic/NOTICE.md)

获取发布版本的对应源码时，请选择该发布所用提交的源码压缩包。由 AGPL 第 13 条涵盖的网络部署应为交互用户提供取得所运行版本对应源码的入口。
[LightMusic 源码](https://github.com/AffectionParadise/LightMusic) · [发布页](https://github.com/AffectionParadise/LightMusic/releases) · [GNU AGPL 正文](https://www.gnu.org/licenses/agpl-3.0.html)

音乐、歌词、封面、字体及独立第三方组件的权利依其各自条款处理。请尊重版权，支持正版音乐。
