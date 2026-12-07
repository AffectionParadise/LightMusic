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
    <a href="#项目协议">
        <img alt="许可证及项目补充条款" src="https://img.shields.io/github/license/AffectionParadise/LightMusic?style=flat-square" />
    </a>
</p>

<h1 align="center">轻音 LightMusic</h1>

<p align="center"><strong>简体中文</strong> · <a href="README.en.md">English</a></p>

<p align="center">基于 Java 8、Swing 和 JavaFX 的桌面音乐播放器，支持本地曲库、多音源搜索和逐字歌词。</p>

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
2. 将压缩包完整解压到有写入权限的目录，保留其中的资源、插件及运行环境。
3. 运行解压目录中的 `LightMusic.exe`，首次启动时阅读应用内的指南。也可通过主菜单的 **指南** 重新打开。

项目通过 GitHub 官方发布，其他渠道均为第三方转载，与本项目无关。
**请勿在社交媒体推广本软件。若因传播引起大范围关注，作者将停止相关服务。**

## 软件截图

<img width="1713" height="1084" alt="轻音桌面音乐播放器界面" src="https://github.com/user-attachments/assets/1e26093d-de90-4f75-8ddf-ec2324f4f9bd" />

截图中的主题、功能布局和播放内容仅作展示，实际界面以所用版本为准。

## 软件特性

| 功能       | 支持的操作                                                                         |
|------------|------------------------------------------------------------------------------------|
| 本地曲库   | 批量添加歌曲文件或导入文件夹，筛选和排序曲目，管理播放队列与本地歌单               |
| 在线发现   | 从多个音源搜索歌曲，浏览推荐、榜单、歌单、专辑、歌手、电台、MV 和用户              |
| 收藏与歌单 | 收藏在线歌单或曲目，从支持的音源查找并收藏公开歌单，备份和恢复本地音乐列表及收藏   |
| 播放与音效 | 支持顺序播放、列表循环、单曲循环、随机播放和播完暂停，可调整音量、均衡器和声道平衡 |
| 封面动画   | 播放页的专辑封面在暂停和恢复播放时呈现果冻式缩放                                   |
| 歌词       | 弹簧式跟随滚动、逐字高亮与光辉效果，支持翻译、罗马音、桌面歌词和时间偏移调整       |
| MV 与下载  | 播放 MV，设置播放与下载的优先音质或画质，管理音乐、歌词和 MV 下载任务              |
| 界面       | 支持迷你模式、自定义主题、字体、背景效果和频谱显示，可按需要隐藏侧边栏标签页       |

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
- 切换到新的歌词行时，列表会平滑跟随当前行，相邻歌词依次移动并轻微回弹。当前行会放大，上一行会逐渐恢复常规字号。
- 在 **设置 → 外观 → 歌词列表样式** 中可选择 **商籁**。LightMusic 内置 Folia v0.8.2 的渲染器，
  使用逐字歌词和子歌词来切换分镜、推移镜头和显示底部字幕。首次使用时会下载 Chromium 运行库。
  [渲染器源码与构建](third-party/folia/README.md)
- 高亮随播放进度逐字或逐段推进，文字随节奏轻微浮动。持续时间较长的片段会叠加两侧渐隐的光辉，光辉随片段进度淡入淡出。
- 在线曲目有翻译或罗马音时，可用播放界面的歌词选项切换。支持的日语歌词可在应用内生成罗马音。歌词早于或晚于人声时，可在歌词右键菜单调整偏移量。
- 为本地歌曲加载歌词时，请将同名的 `.lml` 或 `.lrc` 与音频放在同一目录。例如，`歌曲.mp3` 对应 `歌曲.lml` 或 `歌曲.lrc`
  。读取顺序为 LML、LRC、音频文件中的内嵌歌词。
- 在 **设置 → 下载与缓存** 中可打开随歌曲下载歌词的选项，并优先保存含逐字时间轴的 LML。歌词实际可用的时间轴精度取决于音源。
- **播放与历史** 和 **下载与缓存** 分别控制播放与下载的优先音质和画质。下载质量以音源实际提供的版本为准。

### 设置速查

如需使用英文界面，在 **设置 → 常规 → 界面语言** 中选择 **English**，然后重启应用。

| 设置页     | 主要选项                                                                                     |
|------------|----------------------------------------------------------------------------------------------|
| 常规       | 启动时检查更新、界面语言、关闭窗口时的操作、播放列表备份与恢复                               |
| 外观       | 字体、窗口大小、侧边栏文字和标签页、部分播放按钮、桌面歌词锁定、歌词对齐、频谱高度和背景效果 |
| 下载与缓存 | 下载歌词、优先音质与画质、歌曲和 MV 下载路径、缓存目录与大小上限、并发任务数                 |
| 播放与历史 | 优先音质与画质、播放视频时的界面行为、快进与快退间隔、声道平衡、播放与搜索历史上限           |
| 快捷键     | 启用快捷键并修改播放、切歌、快进与快退以及视频全屏的组合键                                   |

### 默认快捷键

以下按键由应用窗口处理，可在设置中修改。

| 操作            | 默认按键                    |
|-----------------|-----------------------------|
| 播放或暂停      | `Ctrl+F5`                   |
| 上一首 / 下一首 | `Ctrl+←` / `Ctrl+→`         |
| 快退 / 快进     | `Ctrl+Alt+←` / `Ctrl+Alt+→` |
| 视频窗口全屏    | `F11`                       |

## 数据、备份与更新

应用从工作目录读取运行资源，并在该目录保存本地配置。使用 Windows 发布包时，通常以解压后的程序目录为工作目录。

| 文件或目录                          | 用途                                                                      |
|-------------------------------------|---------------------------------------------------------------------------|
| `config.lmd`                        | 保存界面和播放偏好，以及本地曲库、收藏、历史等应用状态                    |
| `resource/`                         | 应用使用的字体、图标和主题资源。自定义主题图片保存在其中的 `customStyle/` |
| `cache/`                            | 默认缓存目录，图片缓存等会写到这里，可在设置中更换目录                    |
| `download/music/` 和 `download/mv/` | 默认歌曲和 MV 下载目录，可在设置中分别更换                                |

- 在 **设置 → 常规** 中备份本地音乐列表和收藏列表，应用会导出 JSON。换电脑时仍需迁移音视频文件，并保证本地曲库记录的路径可访问。
- 迁移应用数据前，先退出应用，再备份 `config.lmd` 和自定义主题图片。需要保留的下载文件可一并复制。
- 更新时可在主菜单选择 **检查更新**。若选择手动更新，退出应用并备份数据后，将新发布包解压并覆盖程序目录，再运行
  `LightMusic.exe`。

## 常见问题

### 无法启动或界面资源缺失

确认已经完整解压发布包，程序以解压目录为工作目录，且该目录可写。若从源码启动，请检查 IDE 使用的 JDK 是否包含 JavaFX 8，并确认
`resource/` 与 `plugin/` 位于工作目录下。从 IDE 运行时可在控制台查看异常堆栈。

### 为什么同一首歌在不同音源的表现不一样

不同音源提供的音频、歌词和元数据可能不同。当原音源无法提供可用地址时，程序会尝试按曲名、歌手、专辑和时长等信息寻找其他音源的版本。遇到同名曲目或不同录音版本时，可尝试手动换源，并核对歌手和专辑。

### 为什么可以下载 FLAC，但播放时需要转换

选择无损优先音质后，音源提供 FLAC 时可下载原文件。对于播放引擎无法直接解码的格式，程序需要通过随包提供的 FFmpeg
转成可播放的格式。遇到此类曲目无法播放时，可检查 `plugin/` 是否完整，或临时调低播放优先音质以确认问题。

### 如何调整缓存用量

在 **设置 → 下载与缓存** 中查看缓存路径与大小上限。需要清理时可在主菜单选择 **清空播放缓存**。下载文件保存在单独设置的下载目录。

## 源码运行与打包

### 开发环境

| 工具          | 项目要求                                                                        |
|---------------|---------------------------------------------------------------------------------|
| JDK           | 使用包含 JavaFX 8 的 JDK 8。主程序与更新器的 POM 均将 Java 源码和目标版本设为 8 |
| Maven         | 用于导入依赖。若由 JDK 8 直接运行 Maven，请选择兼容的版本，例如 Maven 3.9.x     |
| IntelliJ IDEA | 仓库包含主程序和更新器各自的 JAR 工件配置，可直接按下文构建                     |

不同 JDK 8 发行版和更新版的 JavaFX
随附情况不同，请核对所选发行版。[Oracle JDK 8 发行说明](https://www.oracle.com/java/technologies/javase/8all-relnotes.html)

在 JDK 8 环境使用命令行 Maven 前，可运行 `java -version` 和 `mvn -version`，检查终端和 Maven 实际使用的 Java
版本。[Apache Maven 版本与 Java 要求](https://maven.apache.org/docs/history.html)

### 从源码运行

```sh
git clone https://github.com/AffectionParadise/LightMusic.git
cd LightMusic
```

1. 用 IntelliJ IDEA 打开仓库根目录，导入根目录的 [pom.xml](pom.xml)。
2. 将项目 SDK 和运行配置的 JRE 指向含 JavaFX 8 的 JDK 8。检查 Maven 依赖导入完成，并保留仓库中的 `lib/`。
3. 运行主项目的 [net.doge.App](src/main/java/net/doge/App.java)，将工作目录设为仓库根目录，使程序可以读取相对路径下的
   `resource/` 和 `plugin/`。
4. 更新器是拥有独立 POM 的 Maven 项目，其入口同样叫 `net.doge.App`。开发和调试播放器时，请选择主项目的入口。

### 生成 Windows 发布包

1. 在 IDEA 的 **Build → Build Artifacts** 中构建 `LightMusic:jar`，输出为 `out/artifacts/LightMusic_jar/LightMusic.jar`。
2. 单独打开 [LightMusic-Updater](LightMusic-Updater/pom.xml) 项目，构建 `LightMusic-Updater:jar`，输出为
   `LightMusic-Updater/out/artifacts/LightMusic_Updater_jar/LightMusic-Updater.jar`。
3. 使用 exe4j 或 Launch4j 等工具，将两个 JAR 分别封装成 `LightMusic.exe` 和 `Updater.exe`。设置主程序以可执行文件所在目录为工作目录，并为其配置包含
   JavaFX 8 的运行环境。
4. 从仓库根目录复制 `resource/` 和 `plugin/`，跳过 `resource/folia/` 运行时缓存，按下列布局组装发布包。启动器如果配置了其他
   JRE 路径，请按实际配置放置运行环境。

```text
LightMusic/
├── LightMusic.exe
├── Updater.exe
├── jre/
├── plugin/
└── resource/
```

主程序负责检查版本与下载更新，`Updater.exe` 由主程序在安装更新时调用。打包后可将发布包解压到新目录，检查程序能否启动、读取主题、播放本地
MP3，并正常打开歌词和设置界面。商籁渲染资源和许可证由主程序 JAR 提供。分发时请同时提供对应的源码包和构建脚本。
[渲染器源码与构建](third-party/folia/README.md)

**LightMusic 自有源码仅供个人学习使用，严禁用于商业用途。**

## 项目结构

| 路径                                                                  | 职责                                                   |
|-----------------------------------------------------------------------|--------------------------------------------------------|
| [`src/main/java/net/doge/ui/`](src/main/java/net/doge/ui)             | 主窗口、设置、迷你模式、桌面歌词和自定义 Swing 组件    |
| [`src/main/java/net/doge/entity/`](src/main/java/net/doge/entity)     | 曲目和其他资源模型、播放器状态、歌词数据和任务模型     |
| [`src/main/java/net/doge/sdk/`](src/main/java/net/doge/sdk)           | 按歌曲、专辑、歌手、歌单等资源组织的在线服务及音源适配 |
| [`src/main/java/net/doge/constant/`](src/main/java/net/doge/constant) | 播放与界面设置、文件路径、国际化文本、音源与分类定义   |
| [`src/main/java/net/doge/util/`](src/main/java/net/doge/util)         | HTTP、媒体、图像、文本、文件、日志与应用数据读写       |
| [`src/main/resources/`](src/main/resources)                           | JAR 启动清单等类路径资源                               |
| [`resource/`](resource)、[`plugin/`](plugin)、[`lib/`](lib)           | 运行时资源包、外部工具、由 Maven 引用的本地 JAR        |
| [`font/`](font)、[`icon/`](icon)、[`style/`](style)                   | 字体、图标与主题原始素材                               |
| [`LightMusic-Updater/`](LightMusic-Updater)                           | 独立更新器，校验、解压更新包并重新启动主程序           |

### 主要流程与代码入口

- **启动时**，`App` 调用 `MainFrame.launch()`
  。主窗口负责初始化界面，协调播放、本地曲库、搜索、下载与设置。[App.java](src/main/java/net/doge/App.java) · [MainFrame.java](src/main/java/net/doge/ui/MainFrame.java)
- **播放媒体时**，播放器使用 JavaFX Media 控制播放进度、音量、声道平衡和均衡器。媒体工具调用 FFmpeg
  转换格式。[MusicPlayer.java](src/main/java/net/doge/entity/core/player/MusicPlayer.java) · [MediaUtil.java](src/main/java/net/doge/util/media/MediaUtil.java)
- **在线换源时**
  ，请求层按曲目信息筛选其他音源的候选，再按匹配结果尝试获取可用地址。[MusicUrlReq.java](src/main/java/net/doge/sdk/service/music/info/MusicUrlReq.java) · [MusicSourceMatcher.java](src/main/java/net/doge/sdk/service/music/info/entity/MusicSourceMatcher.java)
- **显示歌词时**
  ，先解析逐行和逐字时间轴并匹配子歌词，再由歌词列表控制视口跟随和逐行回弹，由高亮组件绘制进度、文字位移和光辉。[LyricData.java](src/main/java/net/doge/entity/core/lyric/LyricData.java) · [LyricList.java](src/main/java/net/doge/ui/widget/list/LyricList.java) · [HighlightLyric.java](src/main/java/net/doge/ui/widget/lyric/HighlightLyric.java)
- **保存设置时**
  ，主窗口使用集中定义的配置字段保存状态，并在启动后恢复。[SettingDialog.java](src/main/java/net/doge/ui/widget/dialog/SettingDialog.java) · [ConfigConstants.java](src/main/java/net/doge/constant/core/config/ConfigConstants.java)

### 主要依赖

| 依赖                                 | 用途                                 |
|--------------------------------------|--------------------------------------|
| Swing、JavaFX、JNA                   | 桌面界面、媒体播放和本地系统调用     |
| OkHttp、Fastjson2、Jsoup             | HTTP 请求、JSON 数据处理和 HTML 解析 |
| jaudiotagger、FFmpeg                 | 读取和编辑音频元数据、转换媒体格式   |
| Thumbnailator、JH Labs、ImageIO 扩展 | 图片缩放、滤镜、WebP 与 JPEG 解码    |
| Kuromoji、OpenCC4J、ICU4J            | 日语分词、繁简转换及文本处理         |
| Lombok                               | 源代码编译时生成方法与构造器         |

版本与传递依赖以 Maven 配置为准。[主项目 pom.xml](pom.xml)

## 问题反馈与贡献

提交问题前，可先查看上面的常见问题并搜索 GitHub Issues。反馈时请附上 LightMusic
版本、操作系统版本、复现步骤、预期行为和实际表现。如果问题与在线曲目有关，请附上音源、歌名、歌手及发生问题的环节。歌词问题可附最小可复现的时间轴片段，界面问题可附截图或录屏。源码运行遇到异常时，可附相关控制台错误和堆栈。请先移除日志和截图中的账号、Cookie
或个人文件路径。[提交问题或功能建议](https://github.com/AffectionParadise/LightMusic/issues/new/choose)

提交代码改动时，请在 Pull Request
中说明改动原因、影响范围和验证结果。涉及界面时可附截图，涉及播放、歌词或换源时可附相应的复现样例。[Pull Requests](https://github.com/AffectionParadise/LightMusic/pulls)

## 鸣谢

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

## 项目协议

LightMusic 自有部分基于 [Apache License 2.0](LICENSE) 许可证发行，以下协议是对于 Apache License 2.0 的补充，如有冲突，以以下协议为准。
内置的 Folia 源码及渲染资源依其 [AGPL-3.0 许可证](src/main/resources/folia/LICENSE) 提供。

词语约定：本协议中的“本项目”指轻音(LightMusic)项目；“使用者”指签署本协议的使用者；“官方音乐平台”指对本项目内置的所有音乐源的官方平台统称；“版权数据”指包括但不限于图像、音频、名字等在内的他人拥有所属版权的数据。

1. 本项目的数据音源原理是从各官方音乐平台的公开服务器中拉取数据，经过对数据简单地筛选与合并后进行展示，因此本项目不对数据的准确性负责。
2. 使用本项目的过程中可能会产生版权数据，对于这些版权数据，本项目不拥有它们的所有权，为了避免造成侵权，使用者务必在**24小时**内清除使用本项目的过程中所产生的版权数据。
3. 本项目内的官方音乐平台别名为本项目内对官方音乐平台的一个称呼，不包含恶意，如果官方音乐平台觉得不妥，可联系本项目更改或移除。
4. 本项目内使用的部分包括但不限于字体、图片等资源来源于互联网，如果出现侵权可联系本项目移除。
5. 由于使用本项目产生的包括由于本协议或由于使用或无法使用本项目而引起的任何性质的任何直接、间接、特殊、偶然或结果性损害（包括但不限于因商誉损失、停工、计算机故障或故障引起的损害赔偿，或任何及所有其他商业损害或损失）由使用者负责。
6. 本项目完全免费，且开源发布于 GitHub 面向全世界人用作对技术的学习交流，本项目不对项目内的技术可能存在违反当地法律法规的行为作保证，**禁止在违反当地法律法规的情况下使用本项目**，对于使用者在明知或不知当地法律法规不允许的情况下使用本项目所造成的任何违法违规行为由使用者承担，本项目不承担由此造成的任何直接、间接、特殊、偶然或结果性责任。

若你使用了本项目，将代表你接受以上协议。

音乐平台不易，请尊重版权，支持正版。<br>
