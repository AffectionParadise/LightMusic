# LightMusic · JDK 25 迁移与发布

本文记录 2026-12-14 在 Windows 11 x64 的构建、运行和升级验证。应用版本沿用 `SoftInfo.VERSION` 的 3.1。开发和构建使用完整 JDK 25，Windows x64 便携包附带完整的 Temurin 25 JRE。默认打包只产出本地文件，另提供独立的发布入口。

## 一键生成 Windows 便携包

克隆源码后准备 Windows x64 正式版 JDK 25 和 Maven 3.9.x。建议使用 Eclipse Temurin。将 `JAVA_HOME` 指向包含 `bin/jpackage.exe` 的 JDK，将 Maven 的 bin 加入 PATH，或设置 `LIGHTMUSIC_MVN` 为 mvn.cmd 完整路径。首次获取 Maven 依赖、运行时需要联网。

```bat
release.cmd
```

- 也可以直接使用本地工具目录。未指定环境变量时脚本识别 `out/toolchains/jdk-25.0.5.1+2` 和 `out/toolchains/apache-maven-3.9.16`。二者由开发者准备，不纳入 Git。脚本只在本进程中调整环境。
- 默认复用或下载 `out/toolchains/OpenJDK25U-jre_x64_windows_hotspot_25.0.5.1_2.zip`，必须匹配脚本固定的 SHA-256。离线时先备齐缓存。也可以把 `LIGHTMUSIC_JRE` 指向自行验证过的 Windows x64 Temurin 25 JRE 根目录，不能指向开发 JDK。这个覆盖项检查运行时元数据，来源和完整性由提供者负责。
- 两个 POM 使用 `desktop-release` 配置，各自构建到 `target/desktop-release/`。独立于普通增量编译目录。先构建主程序和运行依赖，再构建更新器，运行离线、Swing、更新器检查。构建、检查或校验失败均返回非零退出码。请勿同时在同一工作区运行两次发布或在发布期间清空整个 target。
- [Release.java](../scripts/Release.java) 检查两个入口的字节码、依赖、运行时和版本，使用 JDK 的 jpackage app-image 启动器。无需额外安装 exe4j、Launch4j 或安装包制作工具。选用完整 JRE，无需自行 jlink 或配置服务绑定。保留依赖原 JAR 的服务声明、签名、词典和原生库。
- 本地默认保留最近 3 次构建，含刚完成的一次。PowerShell 中可先执行 `$env:LIGHTMUSIC_KEEP_RELEASES = "5"` 调整数量，设为 `"0"` 关闭清理。需要长期保留的版本，在时间目录内创建 `.keep` 文件，该版本不计入限额。
- 只有在镜像、ZIP 通过验证并更新 `latest.txt` 后，才会清理较早的本地时间目录。删除前复核 ZIP 摘要、包内清单和镜像全部文件，跳过运行中、带额外文件、内容变化、含链接或校验失败的目录。不清理 GitHub 发布页、工具链和手工归档。
- 每次使用新的 `out/release/yyyyMMdd-HHmmss-SSS/`，含可运行的 `LightMusic/`、`LightMusic-windows-x64-jdk25.zip` 和同名 `.zip.sha256`。镜像和压缩包分别交给包内运行时与更新器校验。用新的空目录解压，直接运行 LightMusic.exe。请把应用放在有写权限的目录。
- [CI](../.github/workflows/java25.yml) 在拉取请求或手动调度时检查三个系统。仅手动运行会保存 Windows 构件，不创建公开发行版。此次没有触发远程工作流。

```text
LightMusic/
├── LightMusic.exe
├── app/
│   ├── LightMusic.cfg
│   ├── LightMusic.jar
│   ├── lib/                 Maven 运行时依赖
│   └── LICENSE、README.md、README.en.md
├── runtime/                 含 bin/java.exe、lib/modules 及 legal
├── Updater.jar
└── files.sha256
```

主程序 JAR 内含 lmdata、GStreamer、curl-impersonate 和 Folia 等项目资源。Folia 浏览器二进制仍按原有机制单独准备，首次启用可能需要网络。离线启动主窗口不依赖下载 Chromium。打包不复制个人配置、浏览器数据、下载和缓存。分发时保留 [项目许可证](../LICENSE)、[第三方说明](../README.md)、各原生组件与模组的许可证、源码链接和运行时 legal 目录。

## 发布到 GitHub

`release.cmd` 仅打包。脚本将根目录的 `favicon.ico` 嵌入 Windows 启动器，在安装目录和 ZIP 都通过检查后才更新 `out/release/latest.txt`。同一工作区同时只运行一次构建。若版本相同，旧产物仍可能配有不同的依赖，重发前应重新构建并核对 SHA-256。

1. 维护者先更新 `SoftInfo.VERSION` 和对应的 `docs/releases/<版本>.md`，确认发布源码及第三方声明可获取。发布针对现有、公开、可编辑的 `application` 正式发行页，标题版本必须严格递增。脚本不会替你提交、推送、移动标签或创建发行页。
2. 本地只检查时先运行 `release.cmd`，再执行 `pwsh -NoProfile -File scripts/Publish.ps1` 和 `pwsh -NoProfile -File scripts/PublishChecks.ps1`。前者核对最近一次成功构建的摘要、文件名、版本和说明，后者用模拟接口检查正常发布、构建输入未提交、远端提交不匹配、错误摘要、改名回滚、响应丢失和降级保护。均不访问 GitHub。可传 `-Directory` 选择某次构建的输出目录。
3. 正式发布可在默认分支手动触发 [Publish Windows release](../.github/workflows/publish.yml)，建议为 `github-release` 环境配置审核人。或在 Windows 本地准备 PowerShell 7、JDK 25、Maven，通过环境变量 `GH_TOKEN` 或 `GITHUB_TOKEN` 提供仅目标仓库 Contents 读写权限，运行 `publish.cmd`。它会重新构建并运行离线发布检查，最后才使用令牌。不要把令牌写进脚本或仓库。
4. 上传前核对工作区构建输入、当前 HEAD 和远端提交，发布说明中加入该提交的源码入口和[源码 ZIP](https://docs.github.com/en/repositories/working-with-files/using-files/downloading-source-code-archives)。上传阶段以临时名上传 ZIP 和摘要，核对 GitHub 返回的状态、长度和 SHA-256。刷新远端版本和说明后，旧文件改名为带旧版本前缀的归档，新文件换成约定名称，最后更新发行标题和正文。自动更新只认正式的 ZIP 文件名。协议见 GitHub 的[发行资产](https://docs.github.com/en/rest/releases/assets)和[发行页](https://docs.github.com/en/rest/releases/releases)文档。
5. 远程改名和编辑分多次完成。操作中断可能留下 `incoming-…` 临时文件。改名失败时脚本尝试按逆序恢复，最后一次编辑超时时先回读发行页。断网或服务器状态不明时，先核对远端标题、摘要、资产 ID 和文件名，按提示恢复原名，确认客户端可更新后再处理临时文件。不要同时从本地和工作流发布。

## 开发和复验

实际使用 Windows 11 amd64、Eclipse Adoptium Temurin 25.0.5.1+2-LTS HotSpot 64 位、Apache Maven 3.9.16。JDK 与 JRE 使用正式构建，安装包分别按 Adoptium 摘要核验。Maven 按 Apache SHA-512 核验。保留系统原 Java 配置。

```text
JDK SHA-256  849d380ab0a64d9098e7d3a2de28beb73841c3b255c8284f019ccd8748c5eb5b
JRE SHA-256  3260a1b9899f30ac80d737daafc053042c525249f52d066101fbf81d78d73f25
```

使用普通开发目录时在仓库根目录执行以下命令。先确认 java、javac 及 Maven 显示的 Java 版本一致。

```sh
java -version
javac -version
mvn -version
mvn -B -ntp clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/runtime-lib
mvn -B -ntp -f LightMusic-Updater/pom.xml clean package
java scripts/Checks.java
java --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -cp "target/classes;target/runtime-lib/*" net.doge.App
```

macOS 和 Linux 使用下文的类路径。IDEA 分别导入两个 POM，项目 SDK 名称设为 `25`，语言级别 25，模块继承项目 SDK，Maven 导入器和运行器选项目 JDK。仓库提供共享运行配置和构件定义。两个入口均为 `net.doge.App`，必须分别运行，禁止合并到同一类路径。开发时使用独立工作目录或备份配置。

主程序可直接选择共享运行配置 `LightMusic`。如果从 `App.main` 启动后仍看到 Fastjson2 的 `Unsafe` 或 JNA 的原生访问警告，请检查 IDEA 工具栏当前选中的配置。临时的 `App` 配置可能没有继承共享配置中的参数。在“运行/调试配置”中选择主程序的 `App`，通过“修改选项 → 添加虚拟机选项”填入上方命令的两个 JVM 参数，保存为固定配置。下次启动时生效，独立更新器不需要这些参数。

### 检查入口

[Checks.java](../scripts/Checks.java) 从两个工程动态发现带 main 的 *Checks 源文件，逐个启动 JVM，启用断言，隔离工作目录、用户目录与临时文件。单项限时 75 秒，网络组 150 秒。日志在对应构建目录的 `checks/run-*/<完整类名>/output.log`。未选择的分组或缺少样本会明确计为 SKIP。完整验收应检查汇总中的 SKIP 为零。Maven 打包本身不会自动执行这些 main 入口。

| 分组 | 用途及前提 |
| --- | --- |
| offline、swing、updater | 默认运行。逻辑、离屏绘制、配置与更新事务 |
| window | 桌面会话。真实控件、菜单和 Combo 弹层交互 |
| native | Windows 内置 GStreamer、插件及原生依赖 |
| media | 可用音频设备。设置 LIGHTMUSIC_TEST_MEDIA 为专用样本目录 |
| chromium | 可显示窗口，准备匹配架构的 JCEF，已有 resource/folia/chromium 时复用二进制 |
| network | 设置 LIGHTMUSIC_TEST_VIDEO 为仍有效的公开 LZ 视频标识，需要网络 |

媒体样本目录只放测试文件。需要约 2 秒的 tone.wav、tone.mp3、tone.flac、tone.ogg、tone.aiff、tone.m4a，带音轨的 clip.mp4 以及含相对路径分片的 live.m3u8。本次视频约 5 秒，为 320×180、25 fps、H.264 和 AAC。测试会临时通过 127.0.0.1 提供该目录。样本与用户媒体均不进 Git。

```bat
java scripts/Checks.java offline swing updater native media window chromium network
release.cmd native media window chromium network
```

第一行复验开发构建，第二行从干净的发布构建开始并打包。检查程序不运行 LMDataGenerator。

## 迁移内容

| 范围 | 主要变动及原因 |
| --- | --- |
| 两个 pom.xml、IDEA、.run | 统一 UTF-8 和 `--release 25`，class 主版本 69、次版本 0。不启用预览，保留 classpath。固定 compiler 3.16.0、resources 3.5.0、jar 3.5.1、surefire 3.7.0、clean 3.5.0。主工程另固定 dependency 3.11.0。用 Maven 生成入口和依赖清单 |
| 注解处理和依赖 | Lombok 沿用 1.18.48，改为 provided，显式注册注解处理器，避免进入运行目录。保留已验证的 JNA 5.19.1、gst1-java-core 1.4.0、JCEF Maven 152.0.6、Fastjson2 2.0.66、OkHttp 5.5.1。运行依赖 39 个 JAR，排除多版本变体和模块描述符后扫描 12,225 个类，未发现重名 |
| SvgIcon、HTML 解析 | JSVG 2.2.0 使用新版 ViewBox 和 ResourcePolicy，保留禁止外部资源加载的策略。jsoup 升至 1.24.1。图标检查遍历 icon.lmd 并验证不同像素密度下的徽标 |
| FileUtil、TextEncoding、KwLyricReq | 移除本地 cpdetector、chardet、antlr 及 systemPath。统一从 FileUtil 调用探测器，最多读 64 KiB 加一个边界字节，优先 BOM、无 BOM UTF-16 特征和严格 UTF-8，旧编码使用 ICU4J 79.1 并校验解码。读取歌词时处理 BOM，协议标记明确用 ASCII。旧编码的短文本或高度重复文本仍有歧义，例如 GB18030 和 Big5 可能混淆，不回写原文件 |
| AudioFile、配置、Swing | 固定原 JDK 8 序列化标识，保留旧配置、播放记录、收藏和主题格式。处理 Future 新方法与更新状态方法重名、组件自动生成方法冲突。快捷键改用扩展修饰键掩码 |
| ScaleUtil、GraphicsUtil、ThemeIcon、ListCellView、X11Glass | 系统 DPI 交给 Java2D，应用缩放独立计算，按组件所在屏幕取变换。图标按实际像素重新栅格化，修正透明合成及文本边界。保留无边框窗口、系统特效及失败降级 |
| MainFrame、FoliaLyricPanel、AudioFilter | 抽出 TrackSorter、FoliaLyrics 和 AudioRoute。排序、歌词时间轴整理和音效路由分别维护。保留界面入口和原有线程归属，未把整个 MainFrame 一次重写 |
| GstNativeRuntime、BundledRuntime | Windows 优先使用校验过的随包资源，在用户目录隔离原生库与 GStreamer 注册表。使用绝对 DLL、插件及扫描器路径，过滤不可信搜索路径，不从工作目录自动选 DLL。不修改系统环境变量 |
| AudioRoute、GstMediaSession | 连续播放 Ogg、AIFF、HLS 时发现流结束通知偶发缺失。原生地址可复用，旧 Java 包装器类型会误判。改为从探针当前借用的 GstEvent 读取类型，转发结束事件前增加引用，退出时清理探针 |
| App、ReleaseInfo、UpdateService、UpdateLauncher、独立更新器 | 修正快捷方式的工作目录，隔离运行时和替换进程，校验完整包与文件清单，加入启动确认和可回滚安装。更新下载使用独立 TLS 客户端，保留原后端 API 与签名逻辑 |

### JVM 参数及诊断

- 可执行主 JAR 声明 `Enable-Native-Access: ALL-UNNAMED`。启动器和涉及原生库的检查使用 `--enable-native-access=ALL-UNNAMED`，允许 classpath 下的 JNA、GStreamer、JCEF、JOGL、GlueGen 和 WebP 加载原生代码。独立更新器无需此参数。未全局开放内部包。
- `-Dlightmusic.uiScale=1` 为可选的应用逻辑缩放，允许 0.75 到 3。默认不强制系统 DPI 或 Java2D 渲染管线。仅调试自备 Windows 运行库时设置 `-Dlightmusic.gstreamer.home=<可信的绝对路径>`。
- 测试另带 `-ea`、`-Dfile.encoding=UTF-8`、隔离的 user.home、java.io.tmpdir 和源码位置 lightmusic.root。未向最终用户添加固定堆容量、GC 或虚拟线程参数。
- 以 JDK 25 对两个产物运行 jdeps、jdeprscan 和 jnativescan。静态依赖包含 java.base、java.compiler、java.desktop、java.management、java.naming、java.net.http、java.sql、jdk.httpserver、jdk.unsupported。更新器仅需 java.base。反射、JNI、ImageIO 及服务发现仍依赖动态加载，未据此裁剪运行时。
- jdeprscan 的待移除 API 检查未发现两个工程直接命中。Fastjson2 使用 Unsafe，Lombok 编译期也会出现 Unsafe 警告。JCEF 的 macOS 内部 AWT 引用在 Windows 不可解析。ResourceViewChecks 已补全对话框泛型。每次升级后应去掉下述参数重新检查。

## 首轮迁移实测结果

原始 JDK 8 基线使用 Oracle 1.8.0_441-b07 x64。两个工程在隔离目录构建。原 65 个入口中 62 个首轮通过，两个依赖源码根目录的检查指定 lightmusic.root 后通过，剩余一个缺少在线 LZ 视频参数。保留本机 `out/jdk25-verification/jdk8/` 供回查，不随项目分发。

JDK 25 主程序编译 1,004 个生产源文件、69 个测试源文件，独立更新器编译 5 个生产源文件、1 个测试源文件。两者均通过 clean package 和依赖检查。清除 JAVA_HOME、LIGHTMUSIC_MVN、LIGHTMUSIC_JRE 并从 PATH 移除 Java 和 Maven 后，通过本地工具目录再次完成一键发布。最终镜像的清单包含 367 个文件，ZIP 为 185,418,529 字节。完整组发现主程序 67 个入口和更新器 1 个入口，**通过 68、失败 0、跳过 0、未执行 0**。此统计只包含可运行的 *Checks，另有下述实际启动、网络、升级和性能验证。复验时曾有普通构建目录被改写，产生 31 个找不到类的错误，已改用隔离发布目录复测。

- 界面及数据覆盖配置、依赖、国际化、主题、快捷控件、缓存、下载、队列、预加载、菜单、组合框、视频、桌面歌词、频谱和页面转换。离屏测试覆盖 100%、125%、150%、175%、200% 变换。Windows 真实主窗口完成显示、移动、调整尺寸、最大化、还原、页面切换及正常退出。用 JDK 8 测试配置副本启动 JDK 25，未接触正式安装目录。
- GStreamer 真实运行 WAV、MP3、Ogg/Vorbis、FLAC、M4A/AAC、AIFF、本地 MP4、回环 HTTP MP3 与 HLS，连续三轮共 27 次到达结束。最终隔离发布检查中 MP4 和 HLS 各读到 126 帧，首帧分别约 133 和 124 ms。0.5、1、2 倍速下实测时钟倍率为 0.49、1.02、2.00。覆盖静音、音量、暂停、恢复、定位、变速、频谱及变调与均衡器路径。媒体测试静音，不评价听感。
- JCEF 在 640×400 真实窗口运行 Folia。商籁、凝彩、隐藏并恢复后的商籁各获取至少 6 张不同的非空浏览器帧，最后释放浏览器。使用已有二进制，未验证从零下载、全部模组和所有 GPU。
- 联网查询 QQ 音乐、网易云音乐的“稻香”分别取得 5 条结果，另取得网易云专辑、详情、封面地址、歌词及播放地址。地址返回不能证明整曲可播放。LZ 列表取得 4 项，实际 1280×720 视频播放至约 5.02 秒读取 152 帧，定位至 30 秒后又读取 63 帧至约 32.04 秒。更新接口读取到 3.0，未上传本地版本。

## 首轮迁移性能对照

同一台 Windows 11 x64 机器、相同系统缩放、1080×720 测试窗口、44.1 kHz 静音 WAV，使用独立配置和用户目录。各阶段约 2.5 秒，按进程占用的整机 CPU 比例统计。堆为采样已用量，受 GC 时机影响，未测进程常驻集或长时间稳定值。首次窗口记录为 2,045 / 1,957 ms，后者带旧配置，两次均未清空 OS 文件缓存，不能视作严格的冷启动对照。

| 指标 | Oracle 8 | Temurin 25 |
| --- | ---: | ---: |
| 再次启动到主窗口显示 | 2,230 ms | 1,834 ms |
| 空闲堆 / 播放阶段末堆 / 观测峰值 | 567 / 1,004 / 1,004 MiB | 242 / 203 / 330 MiB |
| 空闲 / 播放 CPU | 0.24% / 2.19% | 0.26% / 2.78% |
| 空闲 / 播放时活动线程数 | 17 / 26 | 17 / 26 |
| 音频首次时钟推进 | 563 ms | 577 ms |
| 切页时 16 ms 定时器间隔 P95 / 最大 | 18 / 35 ms | 18 / 32 ms |
| 切页时 EDT 探测最大等待 | 19 ms | 5 ms |
| 包含退出的 GC 暂停次数 / 累计 / 最长 | 10 / 334.25 / 157.88 ms | 18 / 105.77 / 23.99 ms |
| 新用户目录的 GStreamer 初始化 | 9,048 ms | 7,264 ms |
| 初始化后首次 MP4 帧 / 随后三次中位数 | 656 / 27 ms | 774 / 31 ms |

视频对照为同一静音 MP4、同一帧通知方法，初始化时间单列，含首次原生库提取与扫描。与已预热的媒体套件测量条件不同。定时器间隔只反映调度，不能代替物理显示器帧率。

另在 960×580 ARGB_PRE 离屏缓冲上预热 60 次后测量 300 次。下表为单帧耗时 P50 / P95。

| 绘制任务 | Oracle 8 | Temurin 25 |
| --- | ---: | ---: |
| 桌面长歌词 | 1.574 / 1.811 ms | 1.443 / 1.693 ms |
| 67 根频谱柱 | 1.204 / 2.955 ms | 1.081 / 1.283 ms |
| 300 项合成列表滚动 | 0.963 / 1.525 ms | 1.203 / 1.971 ms |

本次切页最大等待和 GC 总暂停降低，但播放 CPU、首次解码耗时和列表 P95 上升。短测不能排除调度噪声、长时间内存增长、原生资源泄漏或设备音频中断。未据此修改全局垃圾回收器、线程模型或默认画质。

## JDK 25 优化前后复测

以下是同一 JDK 25 环境下的专项复测。手段和上面的全窗口基线不同，数据不能直接相减。每版各启动三个进程交替测试，使用已准备好的本机插件缓存。表中 CPU 取九个时间段的中位数，列表取每轮统计量的中位数，每种缩放九轮，视频取三个新进程各自首次播放的中位数。

| 项目 | 优化前 | 优化后 |
| --- | ---: | ---: |
| 静音播放 WAV，进程占整机 CPU | 2.31% | 0.17% |
| 100% 离屏滚动绘制，中位 / P95 | 0.363 / 0.731 ms | 0.262 / 0.462 ms |
| 150% 离屏滚动绘制，中位 / P95 | 0.599 / 0.946 ms | 0.566 / 0.720 ms |
| 首次视频会话构建 | 103 ms | 83 ms |
| 从构建到首次收到本地视频帧 | 156 ms | 134 ms |

- 播放测试用 44.1 kHz 立体声 WAV，预热 1.8 秒后取三段各 3.5 秒进程 CPU 时间，除以墙钟时间和 24 个逻辑处理器。无主窗口和歌词渲染。单独采集的 JFR 中，优化前有 947 个分配采样栈包含 `Structure.getValues`，优化后为 0。频谱读取改用 GStreamer 和 GObject 的类型化取值接口，避免逐频带构建 JNA 结构与浮点装箱。保留不同数据格式的兼容路径。回归使用 1 kHz 音调，在 0.5、1、2 倍速下检查实际频谱峰值。
- 列表用 300 条数据，在 960×580 逻辑像素视图预热 90 帧后滚动绘制 450 帧，步长 23。复用列布局、文本测量与封面数据，减少透明文字绘制的额外合成。150% 下两组均出现过整轮中位数接近或超过 2 ms 的抖动。离屏耗时不能代表显示器帧率。弹出菜单另在 100%、125%、150%、175%、200% 下逐像素比较直接绘制与离屏合成，检查过渡前后字形一致性。
- 本地 H.264/AAC MP4 为 320×180，计时从创建接收端和会话开始，到收到首帧为止，不含全局引擎初始化、网络请求和上屏。按需设置音效参数，在线视频地址解析期间提前准备引擎。三个进程的实测首帧分别为 195、150、156 ms 与 453、134、132 ms。优化后仍有一次慢启动，同次引擎初始化也耗时 589 ms。样本不足以断言冷启动尾部延迟已解决。

### 首次打开视频的耗时拆分

打开音乐馆的 MV 分类、推荐 MV、收藏 MV 或实体的 MV 列表时，播放器在后台准备一次视频接收端，并分批加载本机可用的解封装和解码插件。预热不打开音视频设备或媒体文件。直接打开视频时，引擎初始化与视频地址解析并行。会话仍按照实际媒体格式协商解码器。

本机使用同一个本地 MP4、同一份代码和已有插件缓存，交替启动两组各 6 个独立进程。每组在引擎初始化后均留出 650 ms 模拟浏览列表的时间。接收端创建耗时由 29～35 ms 降至 4～7 ms，视频会话开始构建到收到首帧的中位数从 138 ms 降至 103 ms。没有预热的组为 132～143 ms，预热组为 101～129 ms。预热把部分工作提前到浏览阶段，以上数字不含引擎初始化、等待、网络和首次上屏。首次生成缓存时还曾单独测到约 4 秒的引擎初始化，不能用热缓存结果推断首次安装的总耗时。

### 用发行包复测

[Performance.java](../scripts/Performance.java) 是独立诊断入口，只依赖发行目录和 JDK 25。先将 `LIGHTMUSIC_TEST_VIDEO_FILE` 设为一段可解码的本地视频绝对路径，以下 PowerShell 命令在仓库根目录执行。切换 `$id` 即可测试保留的其他 JDK 25 发行包。用相同的样本和处理器电源模式分别运行，避免同时构建。

```powershell
$id = (Get-Content out/release/latest.txt -Raw).Trim()
$app = (Resolve-Path "out/release/$id/LightMusic/app").Path
$work = (New-Item -ItemType Directory -Force out/benchmark).FullName
$libs = "$app/LightMusic.jar;$app/lib/*"
javac -encoding UTF-8 -cp $libs -d $work scripts/Performance.java
if ($LASTEXITCODE) { throw "Compile failed" }
$opts = @("--enable-native-access=ALL-UNNAMED", "-Duser.home=$work", "-Djava.io.tmpdir=$work",
          "-cp", "$work;$libs", "net.doge.ui.playback.video.Performance")
Push-Location $work
try {
    java @opts list
    if ($LASTEXITCODE) { throw "List benchmark failed" }
    java @opts media $env:LIGHTMUSIC_TEST_VIDEO_FILE
    if ($LASTEXITCODE) { throw "Media benchmark failed" }
    # 两个进程使用同一份本地样本，只比较各自的 video 0。旧版不含 warmVideo 接口，可跳过 video-warm。
    java @opts video $env:LIGHTMUSIC_TEST_VIDEO_FILE
    if ($LASTEXITCODE) { throw "Video benchmark failed" }
    java @opts video-warm $env:LIGHTMUSIC_TEST_VIDEO_FILE
    if ($LASTEXITCODE) { throw "Warm video benchmark failed" }
} finally { Pop-Location }
```

首次在空用户目录运行会解压并扫描插件。记录 `GStreamer init`，单独比较 `video 0` 和其余三次播放。若出现插件扫描器无法启动的提示，先检查测试进程能否运行 `gst-plugin-scanner.exe`，避免把受限环境的回退耗时计入正常启动。诊断入口不会联网获取媒体，也不会写入已安装播放器的配置。

### 最终便携包验证

2026-12-14 在 Windows x64 运行 `release.cmd native media window chromium network`，68 项通过，失败和跳过均为 0。使用独立的媒体样本、用户目录及浏览器缓存。此次本地 MP4 和 HLS 各收到 126 帧并正常结束，首帧分别为 126 和 134 ms。在线 LZ 视频初始 5.04 秒收到 153 帧，定位到 30 秒后又收到 61 帧。商籁、凝彩与恢复显示后的商籁各收到 6 张不同的画面。

- 在包含中文及空格的独立目录解压 ZIP，移除系统 Java 路径，只允许本机 DNS 解析。包内 Java 启动的 JAR 和 EXE 均出现可响应的主窗口。安装验证和归档验证通过，Windows 从 EXE 提取出的图标与 `favicon.ico` 对比 1,024 个像素均一致。
- 离线自动刷新一言保留已有文字，连接失败记入诊断，主动刷新仍提示错误。两种启动方式都没有原生访问警告。Fastjson2 2.0.66 的 `JDKUtils` 仍调用 `Unsafe.arrayBaseOffset`，Lombok 编译期调用 `Unsafe.objectFieldOffset`。日常启动的 EXE、IDEA 运行配置和本文启动命令使用 `--sun-misc-unsafe-memory-access=allow`，会关闭该桌面 JVM 中所有依赖的此类迁移提醒，其他异常和日志正常输出。诊断时可去掉该参数或改为 `warn`，构建和测试仍使用 JVM 默认提示。跟进 [Fastjson2 上游问题](https://github.com/alibaba/fastjson2/issues/3790)。
- 上传脚本的七种场景均通过本地模拟，未对公开发行页进行写入。首次从 Java 8 升级仍需按下文在新目录安装。

## 升级、验证与回滚

**首次从 JDK 8 升级使用并行安装。** 旧 JVM 无法加载主版本 69 的更新器。保留旧安装目录，退出播放器，备份 config.lmd、config.lmd.bak、主题、本地图片和需要的下载。将新 ZIP 完整解压到新的可写目录，复制配置及用户资源，保持曲库文件路径有效。不要覆盖新 app、runtime、EXE 或 DLL，也不要把新包改名成旧版 LightMusic.zip。核对播放列表、收藏、历史记录和设置后再切换快捷方式。若需回退，退出新程序并从保留的旧目录和原始配置重新启动。

**后续 JDK 25 更新** 仅面向已安装完整便携包的 Windows x64 版本。源码启动、其他系统和不支持的布局可访问发布页。沿用正式标签 `application`，发布标题应包含应用版本。只对更高版本和精确资产名启用下载。优先读取资产 SHA-256，未提供时要求在说明中把完整文件名与 SHA-256 写在同一行。MD5 不足以触发安装。摘要只能证明内容一致，不能替代签名。

1. 校验下载，复制更新器和运行时至安装目录的私有事务目录。等待原进程退出并取得更新锁。不要在升级过程中移动安装目录。
2. 对即将解压的私有副本再验 SHA-256。拒绝路径逃逸、重名和异常目录。限制为 20,000 项、实际解压总量 2 GiB，按 files.sha256 检查每个发行文件。
3. 仅更换 runtime、app、Updater.jar、LightMusic.exe 和 files.sha256。原文件先移至同卷备份。新窗口在约 60 秒内报告就绪才确认成功，随后清理临时副本。不要把用户文件放入 app 或 runtime。
4. 失败时逆序恢复，完整回滚后重启原程序。若磁盘断连、进程被强制结束或回滚不完整，保留 `.lm-update-*/update.log` 和 backup。退出相关进程，另行备份用户数据，再从上一个校验过的完整包恢复。没有模拟断电。

在解压后的目录使用 PowerShell 进行只读验证。第二条命令示例假定 ZIP 在安装目录的上一级，摘要须来自可信渠道。

```powershell
.\runtime\bin\java.exe -jar Updater.jar --verify $PWD.Path
.\runtime\bin\java.exe -jar Updater.jar --check-archive ..\LightMusic-windows-x64-jdk25.zip $sha256
```

实测在带中文及空格的隔离路径中解压，移除系统 Java 路径，网络域名解析仅留本机，使用 JDK 8 生成的测试配置。对 JDK 25 样本安装锁住 Updater.jar，触发部分替换后的实际回滚。原有标记文件保留并重新显示窗口。解除占用后重试，更新后窗口可见，旧标记消失，配置摘要不变，安装校验退出码为 0。这里用本地产物验证安装事务，未覆盖真实安装，也未通过公网推送升级。

## 跨平台与余留验收

Windows x64 是本次实测平台。macOS、Linux 目前只提供源码路径和构建任务，未用本机结果代替其他系统验收。在带桌面的目标机准备同架构 Temurin 25、Maven、GStreamer 1.20+ 及实际解码插件。先执行上文两条 Maven 构建命令，再运行以下命令。

```sh
java scripts/Checks.java offline swing updater window
java --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow -cp "target/classes:target/runtime-lib/*" net.doge.App
```

- macOS 检查 Intel 或 Apple Silicon 架构一致性、AppKit 材质、托盘、快捷键和系统文件选择器。仅在 Cocoa 访问受限时尝试 README 列出的三个定向 add-exports，验证未开启时的降级行为。
- Linux 分别测试 X11、Wayland/XWayland 下的窗口边缘、合成器支持、托盘及目录选择。配置 KDialog 或 Zenity。运行 `gst-inspect-1.0 playbin` 并用本地样本验证解码与输出。原生库需要匹配平台，不要复制 Windows DLL。
- 多显示器请采用不同 DPI，拖动主窗、弹层及桌面歌词跨屏，再测试最大化、还原、全屏及睡眠唤醒。硬件检查应切换默认设备、插拔耳机并检查暂停状态、倍速和播放位置。逐项验证设备独占回退、断流重连、交叉淡化和无缝衔接。
- 未完整人工遍历真实曲库和所有在线源、批量下载与取消、视频字幕及全屏、托盘和系统选择器、各系统窗口材质、全部语言和主题组合。建议在发布目标机补做长时间播放和原生内存监测。已有 SDK 的历史网络兼容策略未全面替换。当前包未经发布者代码签名，未实际公开发布。

## 推荐提交说明

```text
build!: 将 LightMusic 与更新器迁移至 JDK 25，支持 Windows 便携包和升级回滚

- 统一 Maven、IDEA、原生访问和 HiDPI 渲染配置
- 重构编码识别、排序、歌词数据与音频路由，修复流结束事件误判
- 集成隔离检查、内置 Temurin 运行时、文件校验和可回滚更新
- 补充运行验证、性能对照和旧版并行升级说明
```
