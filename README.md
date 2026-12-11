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

<p align="center">基于 Java 8、Swing 和 GStreamer 的桌面音乐播放器，支持本地曲库、多音源搜索和逐字歌词。</p>

<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application"><strong>下载 Windows 版</strong></a>
    · <a href="#使用指南">使用指南</a>
    · <a href="#常见问题">常见问题</a>
    · <a href="#源码运行与打包">开发与打包</a>
    · <a href="https://github.com/AffectionParadise/LightMusic/issues">问题反馈</a>
</p>

## 下载与启动

Windows 7 及以上是项目主要支持的平台。macOS 和 Linux 仍在适配，可通过 GitHub Issues
反馈兼容性问题。[问题列表](https://github.com/AffectionParadise/LightMusic/issues)

1. 打开 GitHub 官方发布页，在 **Assets** 下选择
   `LightMusic.zip`。[官方发布页](https://github.com/AffectionParadise/LightMusic/releases/tag/application)
2. 将压缩包完整解压到有写入权限的目录，保留其中的启动器及运行环境。
3. 运行解压目录中的 `LightMusic.exe`，首次启动时阅读应用内的指南。也可通过主菜单的 **指南** 重新打开。

项目通过 GitHub 发布官方构建。源码及再分发条款见[许可证与对应源码](#许可证与对应源码)。

## 软件截图

<img width="1713" height="1084" alt="轻音桌面音乐播放器界面" src="https://github.com/user-attachments/assets/1e26093d-de90-4f75-8ddf-ec2324f4f9bd" />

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
| 歌词样式   | 在普通样式及 40 种 Folia 动效之间切换，包含 52Hz、IronTime 和 21 种 LIZI 效果                                  |
| MV 与下载  | 播放 MV，设置播放与下载的优先音质或画质，管理音乐、歌词和 MV 下载任务                                          |
| 界面       | 支持迷你模式、自定义主题、字体、背景效果和频谱显示，可按需要隐藏侧边栏标签页                                   |

在线搜索、歌单导入、歌词、音质和画质会随音源、曲目与服务状态变化。

## 使用指南

### 导入本地音乐

在 **本地音乐** 列表中使用 **添加歌曲文件** 或 **添加歌曲文件夹**。文件对话框支持一次选择多个文件。导入文件夹时，程序读取所选文件夹中的受支持文件，子文件夹需分别导入。

列表支持 `Ctrl` 多选、`Shift` 连续选择和 `Ctrl+A` 全选。选中曲目后打开右键菜单，即可按列表类型执行添加到播放队列、添加到收藏或打开文件所在位置等操作。

### 搜索与收藏在线歌单

1. 在对应标签页输入歌曲、专辑、歌手或歌单名称，查看所选音源的搜索结果。带有音源选择的标签页可切换音源后再查找。
2. 从支持的音源导入公开歌单时，无需登录。可在 **用户** 标签页搜索用户名，在结果中右键选择 **查看用户歌单**，找到歌单后收藏。
3. 已知歌单 ID 时，可在 **歌单** 标签页启用 **歌单 ID** 搜索并输入该 ID。是否能查询到结果取决于音源支持和歌单的访问权限。

### 播放、歌词与下载

- 暂停时，专辑封面向中心缩小并轻微回弹，恢复播放时弹回原尺寸。横向和纵向以不同节奏伸缩，呈现果冻般的形变。
- **普通**样式随当前行平滑滚动，相邻歌词依次移动并轻微回弹。当前行放大，上一行恢复常规字号。高亮逐字或逐段推进，较长的片段会叠加两侧渐隐的光辉。
- 在 **设置 → 外观 → 歌词列表样式** 中选择样式，也可以用播放页底部的 **切换歌词样式** 按钮打开三列快捷菜单。选择会随设置保存。
  [完整歌词样式清单](third-party/folia/README.md#歌词样式一览)
- Folia 动效通常需要可滚动的歌词时间轴。歌词缺失或无法滚动时，播放页显示普通歌词视图，已选样式仍会保留。**52Hz**
  可在无歌词时继续播放动效。
- **52Hz** 随节拍从字形轮廓扩散年轮，纯音乐时从随机位置扩散。**IronTime** 按逐字时间轴呈现锻打、火花、冲击波与冷却碎裂。
  [52Hz 模组](https://folium-compound.cielaniska.top/?c=visualizer#mod-visualizer52hz) · [IronTime](https://github.com/voidkio/iron-time)
- 内置的 21 种 **LIZI** 样式包括粒子歌词、落日公路、体素街机和纸页快闪。首次使用 Folia 动效时，LightMusic 会按需下载
  Chromium。运行库安装后，内置样式可以离线渲染。
  [LIZI 模组](https://github.com/furry-maimai-fork/lizi-mods) · [来源与构建说明](third-party/folia/README.md#lizi)
- 用播放页的子歌词选项切换翻译、罗马音或繁体。支持的日语歌词可在应用内生成罗马音。带底部字幕的 Folia 样式会显示当前选中的子歌词。
  歌词早于或晚于人声时，可在 **普通** 样式的歌词右键菜单调整偏移量。切回 Folia 样式后，偏移量仍然生效。
- 为本地歌曲加载歌词时，请将同名的 `.lml` 或 `.lrc` 与音频放在同一目录。例如，`歌曲.mp3` 对应 `歌曲.lml` 或 `歌曲.lrc`
  。读取顺序为 LML、LRC、音频文件中的内嵌歌词。
- 在 **设置 → 下载与缓存** 中可打开随歌曲下载歌词的选项，并优先保存含逐字时间轴的 LML。歌词实际可用的时间轴精度取决于音源。
- **播放与历史** 和 **下载与缓存** 分别控制播放与下载的优先音质和画质。下载质量以音源实际提供的版本为准。

### 设置速查

如需使用英文界面，在 **设置 → 常规 → 界面语言** 中选择 **English**，然后重启应用。

| 设置页     | 主要选项                                                                                         |
|------------|--------------------------------------------------------------------------------------------------|
| 常规       | 启动时检查更新、界面语言、关闭窗口时的操作、播放列表备份与恢复                                   |
| 外观       | 字体、窗口大小、侧边栏文字和标签页、部分播放按钮、桌面歌词锁定、歌词列表样式、歌词对齐和背景效果 |
| 下载与缓存 | 下载歌词、优先音质与画质、歌曲和 MV 下载路径、缓存目录与大小上限、并发任务数                     |
| 播放与历史 | 优先音质与画质、播放视频时的界面行为、快进与快退间隔、播放与搜索历史上限                         |
| 快捷键     | 启用快捷键并修改播放、切歌、快进与快退以及视频全屏的组合键                                       |

### 默认快捷键

以下按键由应用窗口处理，可在设置中修改。

| 操作            | 默认按键                    |
|-----------------|-----------------------------|
| 播放或暂停      | `Ctrl+F5`                   |
| 上一首 / 下一首 | `Ctrl+←` / `Ctrl+→`         |
| 快退 / 快进     | `Ctrl+Alt+←` / `Ctrl+Alt+→` |
| 视频窗口全屏    | `F11`                       |

## 数据、备份与更新

字体、图标、默认主题、Folia 渲染资源和 Windows 辅助工具随主程序 JAR 分发。应用将本地配置和数据保存到工作目录，使用
Windows 发布包时通常是解压后的程序目录。

| 文件或目录                          | 用途                                                   |
|-------------------------------------|--------------------------------------------------------|
| `config.lmd`                        | 保存界面和播放偏好，以及本地曲库、收藏、历史等应用状态 |
| `resource/customStyle/`             | 用户导入的自定义主题图片                               |
| `resource/folia/`                   | 首次使用 Folia 时下载的 Chromium 及其浏览器缓存        |
| `cache/`                            | 默认缓存目录，图片缓存等会写到这里，可在设置中更换目录 |
| `download/music/` 和 `download/mv/` | 默认歌曲和 MV 下载目录，可在设置中分别更换             |

- 在 **设置 → 常规** 中备份本地音乐列表和收藏列表，应用会导出 JSON。换电脑时仍需迁移音视频文件，并保证本地曲库记录的路径可访问。
- 迁移应用数据前，先退出应用，再备份 `config.lmd` 和自定义主题图片。需要保留的下载文件可一并复制。
- 更新时可在主菜单选择 **检查更新**。若选择手动更新，退出应用并备份数据后，将新发布包解压并覆盖程序目录，再运行
  `LightMusic.exe`。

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

Windows 上使用与 JDK 架构匹配的 [GStreamer 运行时](https://gstreamer.freedesktop.org/download/#windows)，最低版本为
1.20，并需要播放插件。LightMusic 会查找发布目录或工作目录下的 `gstreamer/`、安装器配置的目录和常见安装目录，也支持依靠
`PATH` 查找。使用自定义安装目录时可指定 `-Dlightmusic.gstreamer.home=安装目录`，该目录应包含 `bin/`、`lib/` 和 `libexec/`。

播放器使用运行时提供的解码器直接播放 FLAC 和其他支持的音视频。在线播放还需要 HTTP/TLS
和相应的流媒体插件。遇到缺少解码器的错误，请检查运行时是否安装了相应插件。

### 音效与播放速度

底栏的 **音效** 面板包含速度与音调、均衡器、声场、特殊音效和高级五个标签页。速度与底栏速度按钮共用，音效参数也应用于 MV。
总开关旁路可选音效并保留当前播放倍率。自定义均衡器预设随配置保存。
内置均衡器预设覆盖常见曲风、人声、对白和频段增减。升级时保留已保存的频段增益和自定义预设。
频谱显示在歌曲详情页的播放时间条上方，默认高 24 个逻辑像素，并随时间条宽度调整。

独立变调需要当前运行时提供 GStreamer 的 SoundTouch `pitch` 插件，可运行 `gst-inspect-1.0 pitch` 检查。
缺少可选插件时，面板会标记相关控件。保调变速使用 `scaletempo`，磁带变速随倍率改变音调。
打包 Windows 便携版时，请随应用分发与 JDK 架构匹配的 `gstreamer/`，并保留其插件目录中的 `gstsoundtouch.dll`。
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

在 **设置 → 下载与缓存** 中查看缓存路径与大小上限。需要清理时可在主菜单选择 **清空播放缓存**。下载文件保存在单独设置的下载目录。

## 源码运行与打包

### 开发环境

| 工具          | 项目要求                                                                    |
|---------------|-----------------------------------------------------------------------------|
| JDK           | 使用 JDK 8。主程序与更新器的 POM 均将 Java 源码和目标版本设为 8             |
| Maven         | 用于导入依赖。若由 JDK 8 直接运行 Maven，请选择兼容的版本，例如 Maven 3.9.x |
| IntelliJ IDEA | 仓库包含主程序和更新器各自的 JAR 工件配置，可直接按下文构建                 |

在 JDK 8 环境使用命令行 Maven 前，可运行 `java -version` 和 `mvn -version`，检查终端和 Maven 实际使用的 Java
版本。[Apache Maven 版本与 Java 要求](https://maven.apache.org/docs/history.html)

### 从源码运行

```sh
git clone https://github.com/AffectionParadise/LightMusic.git
cd LightMusic
```

1. 用 IntelliJ IDEA 打开仓库根目录，导入根目录的 [pom.xml](pom.xml)。
2. 将项目 SDK 和运行配置的 JRE 指向 JDK 8。安装 GStreamer，或将运行时放进项目根目录的 `gstreamer/`。检查 Maven
   依赖导入完成，并保留仓库中的 `lib/`。
3. 运行主项目的 [net.doge.App](src/main/java/net/doge/App.java)，将工作目录设为仓库根目录，以便读写该目录下的本地配置和数据。
   Maven 和 IDEA 从 `src/main/resources` 加载内置资源。
4. 更新器是拥有独立 POM 的 Maven 项目，其入口同样叫 `net.doge.App`。开发和调试播放器时，请选择主项目的入口。

### 生成 Windows 发布包

1. 在 IDEA 的 **Build → Build Artifacts** 中构建 `LightMusic:jar`，输出为 `out/artifacts/LightMusic_jar/LightMusic.jar`。
2. 单独打开 [LightMusic-Updater](LightMusic-Updater/pom.xml) 项目，构建 `LightMusic-Updater:jar`，输出为
   `LightMusic-Updater/out/artifacts/LightMusic_Updater_jar/LightMusic-Updater.jar`。
3. 使用 exe4j 或 Launch4j 等工具，将两个 JAR 分别封装成 `LightMusic.exe` 和 `Updater.exe`。设置主程序以可执行文件所在目录为工作目录，并配置
   Java 8 运行环境。程序会直接查找发布目录下的 `gstreamer/`。
4. 按下列布局组装发布包。默认资源随 `LightMusic.exe` 内的主程序 JAR 分发，应用按需创建可写目录。启动器如果配置了其他 JRE
   路径，
   请按实际配置放置运行环境。

```text
LightMusic/
├── LightMusic.exe
├── Updater.exe
├── jre/
└── gstreamer/
    ├── bin/
    ├── lib/
    └── libexec/
```

主程序负责检查版本与下载更新，`Updater.exe` 由主程序在安装更新时调用。打包后可将发布包解压到新目录，检查程序能否启动、读取主题、播放本地
MP3 和 FLAC、播放 MV，并正常打开歌词和设置界面。GStreamer
的运行时目录应按安装包布局整体复制，随包保留其许可证和归属声明。发布二进制时，在同一发布页提供与构建提交对应的完整源码压缩包及源码入口，
包括 `third-party/folia/` 中的上游快照、LIZI 和 IronTime 模组源码、适配和构建脚本，以及本次发布使用的启动器配置。保留发行包中的许可证和归属说明。
发布前可在新目录验证 **普通**、**52Hz**、**IronTime** 和一个 **LIZI** 样式。内置样式的渲染资源随主程序 JAR 分发，Chromium
首次使用时按需下载。
[渲染器源码与构建](third-party/folia/README.md) · [许可证与对应源码](#许可证与对应源码)

## 项目结构

| 路径                                                                         | 职责                                                      |
|------------------------------------------------------------------------------|-----------------------------------------------------------|
| [`src/main/java/net/doge/ui/`](src/main/java/net/doge/ui)                    | 主窗口、设置、迷你模式、桌面歌词和自定义 Swing 组件       |
| [`src/main/java/net/doge/entity/`](src/main/java/net/doge/entity)            | 曲目和其他资源模型、播放器状态、歌词数据和任务模型        |
| [`src/main/java/net/doge/sdk/`](src/main/java/net/doge/sdk)                  | 按歌曲、专辑、歌手、歌单等资源组织的在线服务及音源适配    |
| [`src/main/java/net/doge/constant/`](src/main/java/net/doge/constant)        | 播放与界面设置、文件路径、国际化文本、音源与分类定义      |
| [`src/main/java/net/doge/util/`](src/main/java/net/doge/util)                | HTTP、媒体、图像、文本、文件、日志与应用数据读写          |
| [`src/main/resources/`](src/main/resources)                                  | 启动清单、默认资源包、Windows 辅助工具和 Folia 渲染器     |
| [`third-party/folia/`](third-party/folia)                                    | Folia 快照、LIZI 和 IronTime 源码、许可及渲染资源构建脚本 |
| [`lib/`](lib)、[`plugin/curl-impersonate-env/`](plugin/curl-impersonate-env) | Maven 引用的本地 JAR、curl-impersonate 开发脚本           |
| [`font/`](font)、[`icon/`](icon)、[`style/`](style)                          | 生成内置字体、图标和主题资源包使用的原始素材              |
| [`LightMusic-Updater/`](LightMusic-Updater)                                  | 独立更新器，校验、解压更新包并重新启动主程序              |

### 主要流程与代码入口

- **启动时**，`App` 调用 `MainFrame.launch()`
  。主窗口负责初始化界面，协调播放、本地曲库、搜索、下载与设置。[App.java](src/main/java/net/doge/App.java) · [MainFrame.java](src/main/java/net/doge/ui/MainFrame.java)
- **播放媒体时**，GStreamer 管线负责解码、声道平衡、均衡器与频谱，音频和 MV
  共享播放时钟接口。 [GstMediaSession.java](src/main/java/net/doge/entity/core/player/GstMediaSession.java)
- **在线换源时**
  ，请求层按曲目信息筛选其他音源的候选，再按匹配结果尝试获取可用地址。[MusicUrlReq.java](src/main/java/net/doge/sdk/service/music/info/MusicUrlReq.java) · [MusicSourceMatcher.java](src/main/java/net/doge/sdk/service/music/info/entity/MusicSourceMatcher.java)
- **显示歌词时**
  ，先解析逐行和逐字时间轴并匹配子歌词，再由歌词列表控制视口跟随和逐行回弹，由高亮组件绘制进度、文字位移和光辉。[LyricData.java](src/main/java/net/doge/entity/core/lyric/LyricData.java) · [LyricList.java](src/main/java/net/doge/ui/widget/list/LyricList.java) · [HighlightLyric.java](src/main/java/net/doge/ui/widget/lyric/HighlightLyric.java)
- **使用 Folia 样式时**，LightMusic
  将歌词、子歌词、播放时钟和频谱送入内嵌渲染器，样式使用稳定的标识保存。[LyricListStyle.java](src/main/java/net/doge/constant/core/ui/lyric/LyricListStyle.java) · [FoliaTimeline.java](src/main/java/net/doge/ui/widget/lyric/folia/FoliaTimeline.java) · [FoliaLyricPanel.java](src/main/java/net/doge/ui/widget/lyric/folia/FoliaLyricPanel.java)
- **保存设置时**
  ，主窗口使用集中定义的配置字段保存状态，并在启动后恢复。[SettingDialog.java](src/main/java/net/doge/ui/widget/dialog/SettingDialog.java) · [ConfigConstants.java](src/main/java/net/doge/constant/core/config/ConfigConstants.java)

### 主要依赖

| 依赖                                 | 用途                                   |
|--------------------------------------|----------------------------------------|
| Swing、JNA                           | 桌面界面、文件和目录选择、本地系统调用 |
| GStreamer、gst1-java                 | 音视频播放、均衡器与频谱               |
| JCEF、Folia                          | 内嵌 Chromium 与歌词动效渲染           |
| OkHttp、Fastjson2、Jsoup             | HTTP 请求、JSON 数据处理和 HTML 解析   |
| jaudiotagger、FFmpeg                 | 读取和编辑音频元数据、转换媒体格式     |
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
[Folia 源码与构建](third-party/folia/README.md) · [LIZI 授权说明](https://github.com/furry-maimai-fork/lizi-mods#许可) · [随包归属说明](src/main/resources/META-INF/lightmusic/NOTICE.md)

获取发布版本的对应源码时，请选择该发布所用提交的源码压缩包。由 AGPL 第 13 条涵盖的网络部署应为交互用户提供取得所运行版本对应源码的入口。
[LightMusic 源码](https://github.com/AffectionParadise/LightMusic) · [发布页](https://github.com/AffectionParadise/LightMusic/releases) · [GNU AGPL 正文](https://www.gnu.org/licenses/agpl-3.0.html)

音乐、歌词、封面、字体及独立第三方组件的权利依其各自条款处理。请尊重版权，支持正版音乐。
