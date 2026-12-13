# LightMusic 的包结构与类职责

项目使用单个播放器 Maven 工程，保留 Java 8、Swing、GStreamer 和 `net.doge.App` 入口。更新器仍独立构建。下文区分已实现的代码路径与后续拆分方向。

历次改动见[第二轮架构审查](architecture-review.md)。后续的拆分优先级和验证方式见[最新结构审查](structure-roadmap.md)
与[视频专项建议](video-review.md)。

## 已实现的边界

- **启动与退出**　`App → app.Bootstrap → ui.shell.MainFrame.open`。窗口在 Swing 事件线程创建。退出时先关闭会话并等待媒体线程，再注销音频设备、释放本应用初始化的
  GStreamer 运行库和系统计时器。
- **播放**　`PlaybackController` 处理播放命令、会话身份和异步定位。`MusicPlayer` 通过 `PlaybackEnvironment` 获取应用状态。
  `PlaybackClock` 的时间单位为媒体秒，测试可以自行提供时钟。
- **队列**　`ui.playback.QueueSelection` 在事件线程确认队列项，`playback.queue.QueueOrder`
  负责顺序、循环及随机决策。后台任务用请求序号防止较早的网络结果覆盖新选择。重复曲目按所在位置和资源对象区分。
- **音乐馆**　`Navigator` 区分恢复分类和主动切换。`SearchController` 按页面、关键词、来源、页码和筛选条件合并进行中的相同请求。旧查询无法覆盖新结果或提前关闭加载遮罩。
- **数据与界面**　`LocalPlaylist` 保存普通集合，`ModelList` 适配 Swing。`Task.Observer` 将下载进度交给界面。配置保存只负责编码，退出流程处理任务停止。
  `SettingsPage` 与 `SettingsCard` 分别负责滚动内容、导航与卡片布局。
- **主题**　`ThemeDefinition` 保存稳定定义，`Theme` 持有运行时图像和调色板。`ThemeManager.current()` 返回已确认的选择，
  `displayed()` 返回当前预览或已应用的主题，`target()` 返回目标调色板，`colors()` 返回过渡帧。预设清单与背景图由
  `LMDataGenerator theme` 从 `theme/` 一起生成。
- **开发工具**　`LMDataGenerator` 和 `CodeCounter` 位于 `src/test/java/net/doge/tools`。生成资源时使用测试类路径，播放器发行包仅包含运行时代码和打包资源。

## 推荐、分页与设置

- **推荐查询**　`RecommendationPage.Section` 关联分类编号、可用来源、标签初始化和结果类型。`SearchController`
  负责取消与结果归属，切回推荐页仅重新提交离开时未完成的请求。`PageControls` 统一组织收藏、搜索、推荐、评论和乐谱等 12
  组分页控件，并在点击时区分列表和详情页。
- **标签数据**　`sdk.service.tag.TagLoader` 从 `catalog/tags/*.json` 读取十份预设。平台方法写入各自的 `TagTable.Builder`，
  `RequestBatch` 按注册次序取回结果，`Tags` 发布分类快照。平台请求按 `TagModule`
  读取参数。新增提供方和默认值的约定见[标签扩展步骤](structure-roadmap.md#sdk-推荐标签的扩展方式)。
- **设置页面**　`SettingsSearch` 筛选现有行，`SettingsAnchors` 管理视口跟随和卡片强调。`ShortcutSettings` 编辑草稿，
  `ShortcutBindings` 负责匹配和配置往返。`OutputSettingsPage` 在窗口可见时跟踪音频设备。`CacheDetailsCard` 在进入视口后通过
  `CacheUsage` 统计目录，`LibraryBackupCard` 在后台读取和写入列表备份。
- **帮助入口**　`InformationDialog` 为 `GuideDialog` 与 `AboutDialog` 提供分段导航和卡片排版。文案取自中英文词包，版本、项目与许可证链接来自
  `SoftInfo`。首次启动沿用原有指南入口。

## 关键调用路径

- **资源检索**　`app.Bootstrap` 在启动时传入 `SearchQueries`、`ResourceDetails`、`Recommendations` 和 `SourceResolver`。实现位于
  `sdk.service`，平台特有的构造、选项和签名位于 `sdk.provider`。`MusicServerUtil` 保留旧的静态委托入口。
- **翻页与返回**　`MusicHallPage` 负责展示与滚动。`SearchQuery` 固定关键词、来源、页码、过滤条件和游标。`SearchController`
  在后台执行请求，在 EDT 校验页面和请求序号。返回会取消在途请求。关联资源分页在提交时捕获目标资源。
  `MusicHallPage` 按结果模型记录已展示的查询。切回相同搜索条件时直接保留当前页、游标和选中状态，手动提交仍可刷新。
- **批量调用**　`sdk.common.concurrent.RequestBatch` 统一超时、中断和错误记录。单平台保留游标，多平台按提交顺序交错去重。成功但为空与全部失败分别处理，
  `CommonResult.hasTotal()` 区分未知总数和零。
- **下一曲与输出**　`TrackPreloader` 准备下一项，接管前校验队列与会话身份。`PlaybackPolicy` 计算缓冲动作、重试次数和淡化进度。
  `OutputRecovery` 只管理设备丢失后的短期重试。`TimeSliderUI` 从 `PlaybackClock` 读取 `BufferedRange`，网络缓冲率不代表整曲下载进度。
- **歌词与排版**　`LyricParser` 解析单轨时间与偏移，`LyricAlignment` 校正整体错行并通过动态规划配对。视图层的
  `LyricRowMotion` 执行弹簧积分。`HtmlUtil` 提取或转义纯文本，`ui.typography.SwingText` 处理 Swing 的字体回退、截断和折行。
- **控件与资源**　`PopupHost` 和 `DialogHost` 只提供弹层需要的能力。`LMIconManager` 加载未着色素材，`ThemeIcon.load`
  负责主题图标。`infra.image` 提供图像算法和缩放工具。
- **设置与诊断**　`SettingsDraft` 在应用前收集目录、数值和媒体设置。`LogRedactor` 过滤签名链接、认证头和当前用户目录，
  `UiErrors` 负责本地化反馈。取消的查询不弹出错误提示。

## 主要包

按变化原因组织第一层包。只有一个类的功能可以直接放在上层，出现稳定分工后再增加子包。

```text
net.doge
├─ App                         保留可执行入口
├─ app                         创建、装配和释放服务
├─ config                      文件、版本迁移、配置与备份编解码
├─ catalog                     在线搜索、音源选择、资源详情
├─ sdk                         平台请求、响应解析和平台特有参数
├─ library                     本地曲库、收藏、歌单和播放历史
├─ playback
│  ├─ queue                    队列、模式和下一首决策
│  ├─ engine                   播放会话契约、媒体时钟和状态
│  │  └─ gstreamer             运行库、管线、插件、输出设备
│  └─ audio                    音效参数、音量策略、频谱计算
├─ lyrics                      解析、匹配、逐字时间轴和转写
├─ download                    下载队列、记录快照、传输及重试
├─ ui
│  ├─ shell                    主窗口、导航和快捷键绑定
│  ├─ catalog                  音乐馆、搜索、详情页和推荐
│  ├─ library                  本地、收藏、历史列表适配
│  ├─ download                 下载任务视图与渲染
│  ├─ playback                 歌曲信息、播放栏、进度和音效面板
│  │  └─ video                 视频窗口、会话控制、连续观看和字幕
│  ├─ lyrics                   普通、桌面和 Folia 歌词视图
│  ├─ settings                 设置页、分组和锚点
│  ├─ theme                    主题管理、编辑、颜色及主题资源
│  ├─ background               场景、转场和背景合成
│  └─ widget                   多个页面共用的控件、布局和无业务渲染器
├─ platform                    系统集成、路径选择、全局热键和定时器
├─ infra                       HTTP、磁盘、日志、缓存和资源归档
├─ util                        通用文本、集合、数值、时间与媒体时长
└─ i18n                        文案、语言切换和格式化
```

### 代码应该放在哪里

| 类或目录                                                                               | 归属与方向                                             | 拆分界限                                                                                                    |
|----------------------------------------------------------------------------------------|--------------------------------------------------------|-------------------------------------------------------------------------------------------------------------|
| `App`、`MainFrame.open`、`UIPreProcessor`                                              | `App`、`app.Bootstrap`、`ui.shell`                     | 启动器先读取语言和字体，再创建服务、装配窗口。退出顺序集中管理                                              |
| `MainFrame` 中的选项卡、返回栈、跳转和搜索                                             | `ui.shell.Navigator`、`ui.catalog.SearchController`    | 导航只保存目标与返回状态。搜索依据资源类型、关键词、来源、页码去重，恢复页面不重复发请求                    |
| `ResourcePage`、`ResourceDetails` 及具体资源列表渲染器                                 | `ui.catalog.detail`、`ui.catalog.renderer`             | 共用详情布局，歌单、专辑、歌手各自提供数据与操作。复用封面和文字排版组件                                    |
| `sdk.service.*`、`sdk.common`                                                          | 按资源保留服务分组                                     | 新平台遵守已有的资源和操作分组。平台字段映射留在 SDK，跨平台匹配和回退放在 `catalog`                        |
| `NetMusicInfo`、`NetAlbumInfo` 等                                                      | 逐步分离 `catalog.model` 与 `sdk` 响应对象             | 只在边界转换一次。资源身份使用来源、类型和 ID，封面缓存按资源与目标像素尺寸索引，避开把位图带进配置         |
| `AudioFile`、`LocalPlaylist`                                                           | `library.model`                                        | 独立保存本地路径和有序曲目列表。相同曲目可多次入队，队列项目前使用位置和对象身份，跨进程稳定标识仍待补充    |
| `MusicPlayer`、`PlaybackPreferences`                                                   | `playback`                                             | 统一接收播放意图、切换、预加载和失败恢复。界面只订阅一次状态                                                |
| `GstMediaSession`、`GstNativeRuntime`、`AudioFilter`、`AudioDevices`、`GstDiagnostics` | `playback.engine.gstreamer`                            | 会话管理管线生命周期，滤镜管理可组合音效，设备模块负责热插拔。Windows 专属实现限制在对应适配器内            |
| `AudioEffectSettings`、`AudioOutputSettings`、`MediaNetworkSettings`                   | 与引擎无关的部分归 `playback.audio`、`playback.engine` | 用户偏好和最终协商出的能力分开，插件名、原生属性及单位换算留在 GStreamer 实现                               |
| `LyricData`、`Statement`、罗马音、时间轴匹配                                           | `lyrics`                                               | 输入文本和时间，返回有序语句。算法测试不创建窗口、不加载 Folia                                              |
| `LyricList`、`HighlightLyric`、`LyricTextLayout`、`FoliaLyricPanel`                    | `ui.lyrics`、`ui.lyrics.folia`                         | 排版、动画与实际歌词解耦。Folia 专有时间轴转换、资源载入和渲染生命周期放在同一适配包                        |
| `Task`、下载列表、`DownloadConfig`                                                     | `download`、`ui.download`、`config`                    | 任务持有目标和进度，页面提供动作，持久化只负责记录。保存动作不承担暂停下载的责任                            |
| `UiAppearance`、`ThemeManager`、`BackgroundManager`                                    | 保留各自的界面职责                                     | 外观入口按顺序刷新字体、颜色、图标和布局。背景只接收场景和颜色快照                                          |
| `CustomScrollPane`、`RoundedCard`、`SegmentedControl`、`ListCellView`                  | `ui.widget`                                            | 只依赖主题、尺寸、通用交互。组件通过回调发出动作，避免持有主窗口                                            |
| 常量、异常和工具类                                                                     | 归所属模块或共享的 `util`                              | 播放模式与异常随播放模块，HTTP 和日志随基础设施，纯文本及数学函数可留在小型共享包。带状态的服务使用具体名称 |
| `LMDataGenerator`、`CodeCounter`                                                       | `src/test/java/net/doge/tools`                         | 开发环境使用测试类路径运行，生成物随主程序发布                                                              |

## 工具类放在哪里

优先按输入数据和依赖选择工具。通用算法只处理传入的数据，界面状态、线程切换和服务生命周期由调用方管理。

| 位置                                             | 职责和调用方式                                                                                                                                                             |
|--------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `util.core.text`                                 | `StringUtil` 处理判空、裁剪和截断，`CharUtil` 判断字符，`RegexUtil` 负责匹配和提取，`HtmlUtil` 提取和转义文本，`LangUtil` 处理语言与名称规范化。                           |
| `util.core.collection`                           | `ArrayUtil` 处理数组及字节转换，`ListUtil` 处理列表合并、去重和比较，`MapUtil.lruCache` 创建按条目数限制的缓存。共享缓存由调用方同步，按像素计费的缓存单独维护。           |
| `util.core.math`、`util.core.time`、`util.media` | 数值限幅使用 `MathUtil.clamp`，日期与毫秒时间戳使用 `TimeUtil`，歌曲秒数和歌词时间码使用 `DurationUtil`。                                                                  |
| `util.core` 及其余子包                           | `PageUtil` 统一分页边界，`VersionUtil` 比较版本，`RandomUtil` 提供随机值。异步队列、编码签名、JSON 和 URL 操作分别放在 `async`、`crypto`、`json` 和 `net`。                |
| `infra`、`platform`                              | 文件、流、HTTP、日志、资源归档、图像和字体加载由相应基础设施模块提供。系统终端、桌面操作和键位映射由平台层负责。                                                           |
| `ui.core`、`ui.typography`                       | 窗口工作区统一调用 `SwingUtil.usableBounds`。画布文字使用 `GraphicsUtil.text` 或 `setup`，HTML 和原生排版分别调用 `SwingText.renderFontFallback`、`SwingText.attributed`。 |
| 业务包                                           | `AreaUtil`、`LyricUtil`、`MediaUtil` 随目录查询、歌词、媒体元数据模块维护。平台响应解析和旧服务委托保留在 `sdk.util`。                                                     |

## 依赖、线程和状态

- **依赖方向**　应用启动层装配实现，界面调用用例，用例依赖小接口。GStreamer、SDK 和磁盘实现这些接口。领域对象不引用
  `MainFrame`、Swing、JNA 或 JSON。先给真正会替换、需要模拟的边界引入接口。
- **播放**　底栏、详情页、迷你窗口、托盘和快捷键复用一个播放控制器。每次切歌建立新会话标识。进度、缓冲、设备和错误事件携带标识，旧回调在进入界面前丢弃。区别用户暂停、缓冲暂停与实际引擎状态。
- **查询**　搜索、详情和封面请求分别维护请求序号。离开页面时解除订阅或取消任务。图片解码、网络和 JSON 转换在后台完成，只在 EDT
  提交最新列表、选择与滚动位置。
- **配置**　`ConfigStore` 负责读写、快照与损坏恢复，`ConfigValues` 管迁移和校验，`PlaybackConfig`、`LibraryConfig`、
  `DownloadConfig` 管各自数据。`WindowConfig` 保存窗口、封面动作和快捷键，`SearchHistoryConfig`
  按资源类别限制历史条数。曲库及下载编解码只接收普通集合。
- **生命周期**　服务由创建方关闭。页面显示时绑定，移除时注销计时器、订阅和窗口监听器。共享缓存按像素量或字节限制容量，换主题、缩放和替换源图时明确何时失效。
- **可见性**　对外暴露稳定的入口、值类型和回调，同一包内共享的实现用包可见。先检查反射、Lombok、资源路径、测试和工具入口，再调整已有公开
  API。

## 现有配置的扩展方法

配置文件仍是 zlib 压缩的 UTF-8 JSON。下表描述本次实现，可作为新增设置时的检查清单。

| 操作           | 具体做法                                                                                                                                                                                        |
|----------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 新增设置       | 在 `config.keys` 下按模块定义稳定的文件键。`ConfigConstants` 仅保留配置文件名。在所属配置类提供缺省值、读取和写入。界面与校验共用上下限。不要用当前界面语言或选项显示文字做键                   |
| 重命名或改单位 | 在 `ConfigValues.migrate` 增加顺序版本迁移。版本 1 迁移音视频速度，版本 2 将旧主题数组与索引迁移到 `customThemes` 和 `currentThemeIndex`。新旧键冲突时保留新键，选择时优先使用 `currentThemeId` |
| 启动阶段读取   | 字体和语言可通过 `ConfigStore.startupInt` 提前读取。主窗口通过 `snapshot()` 获得独立副本。修改副本不会直接改变存档                                                                              |
| 应用和保存     | 各模块向一个新的 JSON 对象写入数据。在退出流程调用 `ConfigStore.save`，保留未改动的顶层字段。各模块若整体重写嵌套对象，需要自行决定要保留的扩展字段                                             |
| 失败与恢复     | 同目录临时文件写完后，优先原子替换。文件系统不支持时回退为普通替换。主文件损坏时先尝试读取 `config.lmd.bak`，下次保存时将损坏原件单独留存。主文件被主动移走时按首次启动处理                     |
| 测试           | 运行 `src/test/java/net/doge/config/ConfigChecks.java` 的 main 方法。用临时目录检查缺省、无效值、旧键冲突、损坏恢复和新旧格式往返。故意截断的测试文件会产生预期的错误日志                       |

## 回归检查与剩余工作

使用 JDK 8 执行 `mvn package`。Maven 读取 `src/main/resources/META-INF/MANIFEST.MF` 的入口，生成的 JAR
仍需要运行时依赖。制作完整的桌面发行包请按 [README](../README.md) 中的 IDEA Artifact 步骤操作。检查类提供独立的 `main`
入口，需在测试类路径上直接运行。仅完成 Maven 打包不会执行这些入口。

| 检查类                                                                                   | 检查内容                                                                                                              |
|------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------|
| `net.doge.architecture.DependencyChecks`                                                 | 源码包路径、SDK 入口及界面依赖方向。从工程根目录执行，或用 `-Dlightmusic.root` 指定根目录                             |
| `net.doge.catalog.match.MusicSourceChecks`                                               | 同曲版本、影视出处、副标题、缺失时长与候选排序                                                                        |
| `net.doge.sdk.common.concurrent.RequestBatchChecks`                                      | 逆序返回、去重、分页、单线程嵌套、取消及超时。模拟故障会产生预期日志                                                  |
| `net.doge.infra.http.HttpBoundaryChecks`                                                 | 使用本地拦截器验证请求头、重复参数、排序和日志脱敏                                                                    |
| `net.doge.platform.TerminalChecks`                                                       | 子进程错误流持续输出时仍能读完标准输出                                                                                |
| `net.doge.playback.engine.gstreamer.PlaybackPolicyChecks`                                | 缓冲与主动暂停、淡化曲线、重试次数和设备丢失窗口                                                                      |
| `net.doge.playback.queue.TrackPreloaderChecks`                                           | 倍速和短曲对交叉淡化时机的影响                                                                                        |
| `net.doge.lyrics.LyricDataChecks`、`net.doge.ui.lyrics.LyricTransitionChecks`            | 偏移、缺行、错行、逐字时间轴、行运动与滑条读数                                                                        |
| `net.doge.playback.PlaybackChecks`                                                       | 同一会话换曲、时钟确认与超时、暂停和缓冲、随机预读、重复歌词时间戳                                                    |
| `net.doge.ui.playback.PlaybackLayoutChecks`                                              | 布局回差、混排和表情、拖动只提交一次、同曲多次入队、音乐馆返回和过期查询                                              |
| `net.doge.ui.catalog.SearchLifecycleChecks`                                              | 分类回切复用、条件改变、手动刷新和异步请求终止                                                                        |
| `net.doge.ui.lyrics.folia.BundledVisualizerChecks`                                       | 对照社区模组清单核验 ASAR 版本、样式 ID 和许可                                                                        |
| `net.doge.platform.BundledRuntimeChecks`                                                 | 原生资源定位，Windows x64 本地验证浏览器配置、重定向和压缩响应                                                        |
| `net.doge.playback.GstPlaybackChecks`                                                    | 独立进程中生成静音 WAV，检查 0.5×、1×、2× 下暂停定位、恢复、媒体时钟与原生运行库退出。需要 GStreamer 和可用的输出设备 |
| `net.doge.config.ConfigChecks`                                                           | 旧键、损坏恢复、窗口和搜索历史、曲库与下载任务往返                                                                    |
| `net.doge.download.DownloadChecks`                                                       | 同名保护、取消重启、错误正文与未知长度                                                                                |
| `net.doge.ui.catalog.detail.ResourceBrowserChecks`                                       | 过期响应、跨页与筛选、关联资源和历史恢复                                                                              |
| `net.doge.ui.playback.video.VideoChecks`                                                 | 队列、地址边界、缓存资格、字幕与多屏几何                                                                              |
| `net.doge.sdk.service.tag.TagLoaderChecks`                                               | 内置数据、同名标签合并、空格参数、语言热切换与中断恢复                                                                |
| `net.doge.ui.catalog.RecommendationPageChecks`、`net.doge.ui.catalog.PageControlsChecks` | 切换分类、筛选和请求重发，分页越界与未知总页数                                                                        |
| `net.doge.ui.shell.ShortcutBindingsChecks`                                               | 按键重复、松开、清空、视频专属绑定与保存恢复                                                                          |
| `net.doge.infra.io.CacheUsageChecks`                                                     | 图片与其他缓存的目录边界、错误路径                                                                                    |

主窗口仍承担部分列表菜单、实体详情、播放与重试协调。设置窗口仍在组织外观、播放等页面和应用设置。后续迁移需兼容现有导航编号、配置键和回调时序。
