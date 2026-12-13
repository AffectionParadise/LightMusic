# LightMusic 从 Java 8 迁移到较高版本 JDK

评估日期为 2026-12-13。本文记录仓库现状、隔离验证和建议实施步骤。主项目与更新器仍以 Java 8 构建，下文的补丁和参数是迁移方案。

## 1. 版本选择

建议以 **JDK 25 LTS** 为首选目标，先完成 Windows x64 的可发布版本，再扩展到其他目标平台。保留 Swing、GStreamer、Folia 和
Maven，第一阶段继续用 classpath。若选定发行版与 JCEF 或原生库不兼容，优先评估 **JDK 21 LTS**。17、21、25
均列在 [Oracle 长期支持版本路线图](https://www.oracle.com/java/technologies/java-se-support-roadmap.html)
中。具体维护周期、发行许可和可再分发包以实际提供方为准。

| 候选方案 | 本项目的证据                                             | 取舍                                                                      |
|----------|----------------------------------------------------------|---------------------------------------------------------------------------|
| 保持 8   | 当前构建与 52 个检查入口通过                             | 留作对照和回滚版本。开发机升级 Maven 所用 JDK 时仍要处理注解处理器        |
| 17       | 显式配置 Lombok 后，原业务源码可以按 `--release 17` 编译 | 适合作为定位工具链问题的中间点，仍有模块封装、HiDPI、原生库等适配成本     |
| 21       | 修复更新对话框方法解析冲突后，以 `--release 21` 打包成功 | 若第三方运行时仅验证到 21，可作为保守落点。必须用真实 JDK 21 重跑运行测试 |
| 25       | 同一编译修复后可打包，另用 JBR 25 对迁移方案做运行验证   | 首选。锁定具体发行商、版本与架构，再做安装包验收                          |

**编译目标和实际运行时要分别记录。** `--release` 约束平台 API 和字节码，不能模拟另一版本的字体、DLL 加载、渲染和垃圾回收器。只把编译目标降到
21、运行时仍用 25，无法验证 21 的兼容性。

### 实测边界

- Windows 11 x64，2560 × 1600，系统缩放 125%。对照为 Oracle JDK 8u441，试验用 IntelliJ 自带的 JetBrains Runtime
  25.0.5.1，Maven 3.9.16 离线构建。主工程编译 964 个生产源文件、54 个测试源文件，独立更新器 4 个源文件。
- 使用隔离的源码、POM、编译目录、用户目录和插件注册表，单独执行 52 个 `*Checks` 的 `main`。`mvn package` 成功本身并不表示这
  52 项已经执行。
- 原 POM 直接交给新版编译器会丢失 Lombok 生成的方法。配置处理器后，21 和 25 暴露出同一个 `Future.state()` 名称冲突。更新器单独以
  25 为目标编译通过。
- 在仅修复编译的版本中，初跑 48 项通过。两项界面断言失败，另两项受沙箱临时目录写权限影响。改用可写环境复测后，内置运行库检查通过，GStreamer
  仍无法创建 `playbin`。后文分开说明各项根因。
- 在加入下文所列临时兼容改动的隔离副本后，JBR 25 下 **52/52 项通过**。其中 50 项为常规检查，另 2 项为
  `BundledRuntimeChecks` 和 `GstPlaybackChecks`。最终静音 WAV 测试在 0.5×、1×、2× 下分别测得 0.51×、1.02×、2.02×，频谱报告采样率
  32000 Hz。
- 尚未覆盖通用 OpenJDK 25 发行包、真实 JDK 17/21、完整 GUI 操作、Chromium 启动与 GPU 合成、真实耳机或独占输出、多屏跨
  DPI、macOS/Linux、旧版自动更新和安装包升级。暂不据此判断性能一定提升或正式版已具备发布条件。

## 2. 先解决可重复构建

### 主工程和更新器

分别修改 [主工程 POM](../pom.xml) 和 [更新器 POM](../LightMusic-Updater/pom.xml)。两个项目都有 `net.doge.App`
，需要独立入口、类路径和产物目录。建议把以下属性合并到现有配置，删除旧的 `maven.compiler.source` 和 `maven.compiler.target`
，同时检查插件内、IDE 和命令行有无覆盖。

```xml
<properties>
    <maven.compiler.release>25</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <project.reporting.outputEncoding>UTF-8</project.reporting.outputEncoding>
    <lombok.version>1.18.48</lombok.version>
</properties>
```

主工程保留一个 `org.projectlombok:lombok` 依赖，使用同一版本属性，作用域设为 `provided`。在 `build/plugins`
中合并以下插件。更新器只需固定编译插件版本与 release，省略 Lombok。JDK 23
起应显式声明处理器，详见 [Lombok 的 Maven 配置](https://projectlombok.org/setup/maven)
和 [Maven Compiler Plugin 参数](https://maven.apache.org/plugins/maven-compiler-plugin/compile-mojo.html)。

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId>
    <version>3.15.0</version>
    <configuration>
        <annotationProcessorPaths>
            <path>
                <groupId>org.projectlombok</groupId>
                <artifactId>lombok</artifactId>
                <version>${lombok.version}</version>
            </path>
        </annotationProcessorPaths>
        <showDeprecation>true</showDeprecation>
    </configuration>
</plugin>
```

- 本地和 CI 统一 `JAVA_HOME`、Maven 运行 JDK、Toolchains、IDEA 的项目与模块 SDK、语言级别、字节码目标、Maven 导入器和运行器。检查两份
  `.idea/misc.xml` 和注解处理选项。用 `mvn -v`、`java -version` 和 `javac -version` 核对实际进程。
- [.idea/artifacts/LightMusic_jar.xml](../.idea/artifacts/LightMusic_jar.xml) 仍有解包 Lombok 的配置。核对 Maven
  依赖树和最终产物，排除编译器依赖，并确认旧的 `gst1-java-swing-0.9.0` 没有被历史打包配置带回。建议以同一份 Maven
  依赖清单生成发布包。
- `lib` 下 `cpdetector_1.0.10.jar`、`chardet-1.0.jar`、`antlr-2.7.4.jar` 由系统路径提供。核对坐标、实际文件版本与校验值，尤其是
  chardet 的声明与文件名差异。首版明确复制到运行时类路径，随后再评估受控仓库或替代库。
- 双版本过渡期需要 8 兼容包时，单独保留 8 的构建和运行回归。避免把 25 的启动参数、依赖字节码或只在新版存在的 API 混入旧包。

### 源码修复

| 位置                                                                                              | 处理与验收                                                                                                                                                                                                                                                                                                    |
|---------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| [UpdateDialog.java](../src/main/java/net/doge/ui/shell/UpdateDialog.java) 的匿名 `SwingWorker`    | 将第 293 行调用改成 `UpdateDialog.this.state(message, "update.retry", retry)`，或整体重命名外层辅助方法。自 Java 19 起继承的 [Future.state()](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/concurrent/Future.html#state%28%29) 使原未限定调用解析失败。验证检查更新、失败重试和取消 |
| [CustomComboPopup.java](../src/main/java/net/doge/ui/widget/combobox/popup/CustomComboPopup.java) | 放弃 8 基线后用 [getMenuShortcutKeyMaskEx()](https://docs.oracle.com/en/java/javase/25/docs/api/java.desktop/java/awt/Toolkit.html#getMenuShortcutKeyMaskEx%28%29)、`META_DOWN_MASK`、`CTRL_DOWN_MASK` 和 `getModifiersEx()`，不要混用两套掩码。回归 Ctrl/Cmd 单击保持选中、键盘导航和菜单关闭                |
| [更新器 App.java](../LightMusic-Updater/src/main/java/net/doge/App.java)                          | 将单字符串 [Runtime.exec](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/lang/Runtime.html) 改为 `ProcessBuilder`，显式传入主程序绝对路径、每个参数和工作目录。覆盖中文目录、空格和失败返回                                                                                                |
| `AudioFile`、`CustomTextArea`、`LyricListRenderer`                                                | 编译警告涉及 `equals/hashCode` 和父类语义。按对象身份与业务键分别核对，特别检查文件去重和哈希集合，避免全局修改 Lombok 配置影响 Swing 对象                                                                                                                                                                    |

未发现需要恢复 JavaFX 或整体替换 GStreamer 的编译依赖。当前源码无需为升级而引入 `module-info.java`
或重写所有后端。保留后端废弃接口、签名辅助逻辑和注释示例，独立回归旧接口。

## 3. 运行时与本地库

### Windows 下先验证 GStreamer

[GstNativeRuntime.prepareWindows](../src/main/java/net/doge/playback/engine/gstreamer/GstNativeRuntime.java) 当前用
`SetEnvironmentVariableW` 修改进程 `PATH`，并以绝对路径加载核心库。在本机 JBR 25 使用新插件注册表做了三次对照。

| 处理方式                                                                                                                                                            | 结果                                               |
|---------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------|
| 使用现有初始化路径                                                                                                                                                  | 核心库加载后，插件依赖解析失败，无法创建 `playbin` |
| 父进程启动 Java 前把同一 `bin` 加入 `PATH`                                                                                                                          | 仍失败                                             |
| 加载前通过 JNA 调用 [AddDllDirectory](https://learn.microsoft.com/en-us/windows/win32/api/libloaderapi/nf-libloaderapi-adddlldirectory) 注册已验证的绝对 `bin` 目录 | 发现播放插件，静音播放测试通过                     |

这是该发行版在这台机器上的可复现差异。正式实现需要在选定的 JVM 上确认加载方式及 Windows 的 DLL 搜索策略。

1. [BundledRuntime](../src/main/java/net/doge/platform/BundledRuntime.java) 继续校验清单和 SHA-256，再从版本隔离的运行库目录定位
   DLL。校验 OS、CPU 架构、主库、依赖库、插件和扫描器。仅注册可信目录，禁止把工作目录或任意下载路径加入 DLL 搜索范围。
2. 在首次加载绑定及插件之前完成注册。检查返回值，失败时记录路径来源与系统错误码。保证多会话初始化幂等，保存注册句柄至全部媒体组件退出，失败时撤销本次注册。避免全局放宽
   DLL 搜索策略。
3. 扫描器是独立进程，保留子进程所需的 `PATH`
   与插件路径。核对 [GstMediaSession](../src/main/java/net/doge/playback/engine/gstreamer/GstMediaSession.java)、
   `lightmusic.gstreamer.home` 和 `lightmusic.gstreamer.plugin.path`
   。按架构、运行库版本隔离插件注册表，验证首次提取、旧黑名单、缓存复用及只读安装目录。禁止为修复一次失败清空用户全部缓存。
4. Windows 的内置 GStreamer 与 curl、JNA 临时目录都要在干净用户环境验证。Linux/macOS 另查对应架构的 GStreamer
   1.20+、插件目录及系统动态链接器，不套用 Windows 修复。
5. 分别检测 `playbin`、解码器、HTTP/HLS、`scaletempo`、`pitch`、均衡器、混音器、频谱、视频与设备输出插件。缺失可选插件时禁用对应功能并给出诊断，缺失核心组件时明确报告路径与插件名称。

### JVM 参数、JCEF 与平台交互

JDK 24 起对受限的原生操作提供警告。主程序继续在 classpath 上使用 JNA/JNI 时，在开发、测试和正式启动器分别配置
`--enable-native-access=ALL-UNNAMED`。模块化之后按模块缩小权限。该参数不能替代 DLL
注册或包开放。参见 [JDK 25 原生访问说明](https://docs.oracle.com/en/java/javase/25/core/restricted-methods.html)。

[FoliaLyricPanel](../src/main/java/net/doge/ui/lyrics/folia/FoliaLyricPanel.java) 使用 JCEF
离屏渲染。根据 [jcefmaven 的 JOGL 与 macOS 说明](https://github.com/jcefmaven/jcefmaven#limitations)，在实际 JCEF
构建上逐项验证以下参数，保留确实需要的项。JVM 参数应放在主类或 `-jar` 之前，不能交给 Chromium 的命令行参数。

```text
--add-exports=java.base/java.lang=ALL-UNNAMED
--add-exports=java.desktop/sun.awt=ALL-UNNAMED
--add-exports=java.desktop/sun.java2d=ALL-UNNAMED
```

macOS 另测深反射所需的开放范围。

```text
--add-opens=java.desktop/sun.awt=ALL-UNNAMED
--add-opens=java.desktop/sun.lwawt=ALL-UNNAMED
--add-opens=java.desktop/sun.lwawt.macosx=ALL-UNNAMED
```

- `java.lang` 本身已公开导出。区分直接访问的 `exports` 与深反射的 `opens`
  。不要把全部参数照搬到各系统或独立更新器。强封装相关变化见 [Oracle 的 JDK 8 迁移指南](https://docs.oracle.com/en/java/javase/25/migrate/migrating-jdk-8-later-jdk-releases.html)。
- [MacWindowClickThroughHelper](../src/main/java/net/doge/platform/window/MacWindowClickThroughHelper.java) 反射访问
  `AWTAccessor`、`LWWindowPeer`、`CFRetainedResource` 及其回调。检查目标版本类名、签名和主线程约束。遇到不支持的窗口实现应保留解锁入口，回退为可交互窗口。Linux
  区分 X11、XWayland 和 Wayland。Windows 验证穿透、置顶、全局快捷键、定时器、托盘和系统文件选择器。
- 核对 JCEF、JOGL、GlueGen 与 Chromium 二进制平台。实测首次安装、离线复用、旧 `resource/folia/chromium` 与 `profile`
  升级、透明合成、切歌、暂停恢复、拖动进度、连续换效果和退出后子进程释放。`BundledVisualizerChecks` 和帧缓冲检查无法替代真实浏览器启动。Windows
  ARM64 先核对上游 OSR 支持，缺失时回退普通歌词。
- `FoliaObsSource` 使用的 `com.sun.net.httpserver` 由 `jdk.httpserver` 提供。裁剪运行时需保留该模块，验证回环地址、端口占用和停止服务。

## 4. Swing、缩放与图形渲染

| 现象                                   | 原因和适配方式                                                                                                                                                                                                                                                                                                                                                                                 |
|----------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 125% 下可能重复放大                    | [ScaleUtil](../src/main/java/net/doge/infra/image/ScaleUtil.java) 用 `DPI / 96` 得到 1.25。实测 JDK 8 的默认图形变换为 1，JBR 25 为 1.25，后者报告 2048 × 1280 逻辑屏幕。两次乘 1.25 会变成 156.25%。布局使用逻辑单位，单独保留用户缩放。按所在屏幕的 `GraphicsConfiguration.getDefaultTransform()` 决定栅格密度，跨屏时失效缓存。临时验证采用 `SCALE = 1f`，正式方案需覆盖混合 DPI            |
| 图标、专辑封面、歌词模糊或点击位置偏移 | `LMIconManager`、`SvgIcon` 和封面缓存区分逻辑尺寸与物理像素，缓存键包含设备比例。离屏缓冲按实际像素生成，绘回原逻辑大小。检查圆角、阴影、桌面歌词、视频、Folia、频谱、毛玻璃采样、弹出菜单定位、托盘以及跨屏窗口恢复。旧坐标只在明确旧单位时迁移一次，移出可见区时重新约束                                                                                                                     |
| 切页文字边缘异常                       | [GraphicsUtil.srcOver](../src/main/java/net/doge/infra/image/GraphicsUtil.java) 在全不透明处使用 `Math.nextDown(1f)`。同一测试字节码下，1× HTML 样本在 8 上超出容差的像素为 0，JBR 25 为 1647。隔离版改为标准 `AlphaComposite.SrcOver.derive(opacity)` 后 `PageTransitionChecks` 通过。保留 8 时隔离旧兼容分支，复查 `ComponentChangeFadingAnimation` 的预乘透明快照与纯文本、HTML、多倍率渲染 |
| 三点按钮随歌名移动                     | 原始 JBR 25 在 900 × 620 布局用例下横坐标从 363 变到 367。单改缩放仍失败。[PlaybackSidebar](../src/main/java/net/doge/ui/playback/PlaybackSidebar.java) 测封面时为两行标题、一行艺人、间距和状态行预留稳定高度，实际内容按 `PlaybackMetadata.heightFor` 居中。隔离版通过 `PlaybackLayoutChecks`。再验证窄屏堆叠、频谱展开、暂停缩放和字体热切换                                                |

不要长期依赖禁用 HiDPI、关闭硬件加速或强制全局缩放的内部属性。测试中分别记录屏幕变换、字形边界、EDT
耗时和帧间隔，避免把字体度量差异误当成动画性能下降。

## 5. 依赖、文本、网络和数据兼容

先锁定当前依赖建立可回归版本，按实际故障逐组升级。下表中的版本对应本次评估的主工程。

| 依赖或子系统                                                                                        | 需要处理的内容                                                                                                                                                                                                                                                                                                               |
|-----------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Lombok 1.18.48、Fastjson2 2.0.66                                                                    | 已观察到编译期 `Permit::objectFieldOffset` 与运行期 `JDKUtils::arrayBaseOffset` 的 `Unsafe` 警告。跟踪支持目标 JDK 的版本，回归序列化、缓存与旧配置读取。当前警告没有阻断构建，勿全局隐藏。参见 [JDK 24 变更](https://docs.oracle.com/en/java/javase/25/migrate/significant-changes-jdk-24.html)                             |
| JNA 5.19.1、gst1-java-core 1.4.0、curl-impersonate                                                  | 统一 JVM 与原生库位数，检查受限方法、回调线程、异常释放、短路径和中文临时目录。回归异常断网、切歌、退出、并发启动和本地回环传输                                                                                                                                                                                              |
| JCEFMaven 152.0.6、JOGL/GlueGen 2.4.0                                                               | 固定经过联调的组合，检查原生包、离屏渲染、JVM 参数和子进程。避免只更新 Java 包或复用不匹配的旧 Chromium                                                                                                                                                                                                                      |
| OkHttp JVM 5.5.1、Kotlin 2.1.21、Hutool 5.8.48                                                      | 核对 TLS、根证书、代理、重定向、连接超时、压缩、响应关闭、签名输入字节与第三方服务限流。检查 [HttpClient](../src/main/java/net/doge/infra/http/HttpClient.java) 现有宽松的证书及主机名验证，单独安排恢复默认校验与错误证书负例。升级 JDK 不会自动纠正自定义信任策略                                                          |
| jaudiotagger 3.0.1、Thumbnailator 0.4.21、JSVG 1.7.1、WebP ImageIO 0.1.6、TwelveMonkeys JPEG 3.15.3 | 回归标签读写、损坏封面、渐进 JPEG、WebP 原生解码、SVG 着色、透明边缘、ImageIO 服务发现与多分辨率图像。使用发布包再测一次                                                                                                                                                                                                     |
| jsoup 1.23.2、opencc4j 1.14.0、Kuromoji 0.9.0、ICU4J 77.1                                           | 验证词典和字体资源在打包后仍可读取。覆盖简繁转换、假名、罗马音、组合字符、表情、RTL、逐字时间和截断边界                                                                                                                                                                                                                      |
| 配置、缓存、日志、国际化                                                                            | `ConfigStore`、`LMDataUtil`、`I18n` 已有显式 UTF-8 路径。审计无字符集的 `getBytes()`、`new String(byte[])`、Reader/Writer、日志与外部进程流。JDK 18 起默认字符集变为 UTF-8，旧 Windows 文件可能为 GBK。保留 `FileUtil` 的探测和回退，覆盖 UTF-8 BOM、GB18030、Shift_JIS、LRC、M3U 和中文路径。按格式读写，禁止启动时整库转码 |

旧版 `config.lmd`、备份、播放列表、收藏、主题、歌词偏移、窗口位置和音效参数都要做旧读新写与回滚测试。日期、数值和签名使用明确的时区、区域设置及字符集，避免默认
Locale 改变协议内容。跨版本若调整存储结构，先备份、写入临时文件、验证后原子替换。

## 6. 发布包和自动更新

1. **首版优先保留现有 EXE 入口。** 核对 exe4j 或 Launch4j 版本能识别目标 JVM。`LightMusic.exe` 和 `Updater.exe`
   分别指向正确的主类、类路径和运行时，限制最低版本与 x64。新版 JDK 根目录不再内置老式 `jre/` 子目录，可保留发行目录名 `jre`
   或改为 `runtime`，启动器应指向实际含 `bin` 的运行时根目录。使用可再分发的独立运行时，不复制开发者 IDE 的 JBR。
2. **明确工作目录和用户数据。** 便携版保持主程序目录为工作目录，验证 `config.lmd`
   、下载、缓存、资源和日志路径。若改用安装包，安装目录可能只读，应先设计用户目录迁移与旧数据回滚。验证无系统 Java、无系统
   GStreamer 的新机器。
3. **确保依赖完整。** 优先主 JAR 加 `lib/*`，显式包含系统路径依赖。使用合并 JAR 时保留 `META-INF/services`、多版本 JAR
   条目和正确清单，处理签名冲突，检查 ImageIO、词典、字体、`lmdata`、Folia、`gstreamer/`、`curl-impersonate/`
   。升级本身不要求重生成图标包或重写主题。
4. **先解决更新器自替换。** [更新器 App](../LightMusic-Updater/src/main/java/net/doge/App.java) 当前按 MD5 校验临时目录中的
   ZIP，再解压到相对路径。[FileUtil](../LightMusic-Updater/src/main/java/net/doge/util/os/FileUtil.java)
   的文件替换异常需向上传递。Windows 可能锁定正在运行的 JVM、更新器自身和原生
   DLL。建议采用独立引导进程或版本目录并行安装，等待旧主进程退出，校验包签名、SHA-256
   与解压路径，写入暂存目录，验证完整性后切换，启动失败时回滚。保留配置与缓存，失败时不要误删唯一恢复包。
5. **规划 8 → 25 首次升级。** 若旧更新器无法安全替换运行时，先发可在 8 上运行的过渡更新器，或引导下载完整包。仅推送高版本
   JAR 会让旧 JVM 在主类加载阶段失败。分别模拟更新中止、磁盘不足、旧 JVM 被占用、离线和重复更新。
6. **最后再瘦身。** 完整运行时通过验收后才考虑 `jlink` 或 `jpackage`。JDK 25 的 `jpackage` 默认不再由 `jlink` 自动绑定服务，按需添加
   `--bind-services`
   并保留原计划的其他链接选项。详见 [JDK 25 应用打包说明](https://docs.oracle.com/en/java/javase/25/jpackage/packaging-overview.html)
   。不同平台独立构建并检查签名、权限和原生库加载。

### 构建与审计命令

以下命令供迁移分支使用，假定已配置完整 JDK 25 和 Maven，且主工程运行时依赖已复制至 `target/runtime-lib`。`$app`
取自主工程当前默认产物名。检查扫描错误并补齐缺失类，不用忽略缺失依赖的选项掩盖打包问题。

```powershell
java -version
javac -version
mvn -v
mvn clean package
mvn -f LightMusic-Updater/pom.xml clean package
mvn dependency:tree
mvn dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target/runtime-lib"
# 显式列出第三方依赖，包含项目的三个 systemPath JAR
$app = "target/LightMusic-1.0-SNAPSHOT.jar"
$deps = (Get-ChildItem -Path "target/runtime-lib/*.jar","lib/*.jar" -File).FullName -join [IO.Path]::PathSeparator
jdeps --multi-release 25 --jdk-internals --class-path $deps $app
jdeps --multi-release 25 --print-module-deps --class-path $deps $app
jdeprscan --release 25 --for-removal --class-path $deps $app
jnativescan --class-path "$app;$deps"
```

本次 JBR
缺少部分发行工具，上述静态扫描、运行时裁剪和安装包构建尚未实跑。也要对更新器和最终发布依赖执行同类检查。按 [jdeps](https://docs.oracle.com/en/java/javase/25/docs/specs/man/jdeps.html)
和 [jnativescan](https://docs.oracle.com/en/java/javase/25/docs/specs/man/jnativescan.html)
的实际结果核对模块，另查反射、服务加载和动态库。候选模块包括 `java.desktop`、`java.logging`、`java.xml`、`java.management`、
`jdk.httpserver`、`jdk.unsupported`、`jdk.crypto.ec`、`jdk.charsets`、`jdk.localedata`。这份列表不能直接当作裁剪白名单。

## 7. 实施顺序与发布门槛

| 阶段          | 验收标准                                                                                                                                                                                                      |
|---------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1. 冻结基线   | 留存 8 的可回滚安装包、脱敏旧配置、相同音视频样本与界面截图。记录启动耗时、内存、EDT 帧间隔和音频中断次数                                                                                                     |
| 2. 双构建     | 主工程和更新器都能从干净目录构建。把 `src/test/java` 下的独立检查接入 CI，每项在独立 JVM 运行，失败返回非零，原生与 GUI 任务分组。记录发行商、JDK 补丁号与架构                                                |
| 3. 播放与设备 | 本地和网络、缓冲与重连、0.5×/1×/2×、Seek、暂停与恢复、淡入淡出、无缝与交叉淡化、EQ、变调、设备拔插和 WASAPI 回退通过。核对响度、音高、歌词与视频时间轴，静音测试不能代替听感与真实设备测试                    |
| 4. 桌面回归   | 100%、125%、150%、200% 和混合 DPI，深浅主题、长歌名、多语言、切页、列表滚动、迷你模式、桌面歌词、窗口穿透、快捷键、托盘、系统选择器、Folia 和全屏视频均可用。对比相同硬件与内容下的帧间隔和内存               |
| 5. 发布演练   | 用实际发行 JDK 在目标系统的干净用户环境离线启动，分别验证首次运行、缓存复用、从 8 升级、失败回滚与卸载。分平台公布已验证范围                                                                                  |
| 6. 文档切换   | 验收后统一 README 中英文版、构建与打包章节、[架构说明](package-architecture.md)、[结构路线图](structure-roadmap.md)、IDE 配置、CI、软件内指南和关于页面。发布说明列出最低 Java 版本、内置运行时和旧版升级路径 |

完成兼容迁移后再独立评估虚拟线程、记录类、模块化和新的并发 API。Swing 组件访问仍需遵守 EDT 约束，GStreamer 与 JCEF
回调仍需遵守各自线程和生命周期约束。
