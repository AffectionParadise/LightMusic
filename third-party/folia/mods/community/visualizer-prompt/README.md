# 提示词（visualizer-prompt）

一句歌词一个小窗，逐词打字并划下划线，唱到的词带着残影飞出去；镜头跟着唱到的位置推近、横移。

## 用法

装好模组，在「设置 → 模组」里确认启用，然后歌词样式里选「提示词」。字号、行距、镜头推近幅度、残影强度这些都在样式设置面板里调。

渲染沿用 Folia 主程序那套 Pixi 运行时，单独装进一个页面（`stage/stage.js`），由宿主推歌词、主题与时间。

## 歌词字体

样式设置面板里的「歌词字体」可以选一份本机字体文件（`.ttf` / `.otf` / `.woff2`，上限 24 MB）。选中后模组把授权句柄和文件名存进自己的
`folium.storage`（键 `lyrics_font_file`），下次进播放页自动还原，并把字节以 `ArrayBuffer` 转进舞台，页面里 `new FontFace`
注册。不选就跟随主题字体；主题指向 Folia 自己那套「上传字体」时按未选择处理——模组不再去读宿主的私有歌词库。

## 更新记录

- 1.0.12：回到 1.0.8 的透明舞台与外部脚本装载，同时保留沙箱。三处：① 撤回 1.0.11 的「给画布刷不透明深色底」——背景恢复
  `backgroundAlpha: 0`，透出宿主背景；② 舞台脚本恢复用 `srcdoc` 里的 `<script src="./stage.js">` 外部加载（配合 `<base>`
  ），不再把 900 KB 拼进 `srcdoc`，切样式与重挂载都快；③ 沙箱从 `allow-scripts` 改为 `allow-scripts allow-same-origin`。安卓
  WebView 对不透明源（opaque origin）的 iframe 做透明合成时会失败，表现出来就是整屏白 + 帧率被压到 60；补上
  `allow-same-origin` 后合成走正常路径。模组自身仍不碰子文档 DOM、不读宿主存储，字体与歌词全走 `postMessage`。安卓真机复验：120
  fps 满帧、掉帧率 0.38%~0.58%、90 分位 8 ms，与 1.0.8 持平；桌面播放页同样为透明舞台。
- 1.0.11：修安卓端「提示词」整屏白 + 卡。两处：① 舞台画布是透明 WebGL 画布（`backgroundAlpha: 0`），安卓 WebView
  合成分层时把透明区域铺成不透明白，把整块舞台盖住了；现在画布自己刷一层不透明深色底，桌面与手机表现一致。②
  每次挂载/换字体/歌词重载都整份重推歌词，舞台每收到一份就重建一整套 Pixi 场景，手机上短时间堆出十来块全屏画布，GPU
  直接被拖死；现在按「歌、行数、首尾句、主题、字体」做内容指纹，内容没变就不重建，时间轴仍走单独的时间消息。真机复验：掉帧率
  44.8% → 5.0%，90 分位帧耗时 7 ms。
- 1.0.10：修切到「提示词」时卡顿和长时间空白。舞台脚本（约 900 KB）原来每次切样式都重新读一遍、再拼进 `srcdoc`
  ，手机上要好几秒；现在模组激活时空闲预热、只拼一次并复用，挂载时直接赋值。页面起来之前放一行占位字，不再是一片空屏。
- 1.0.9：按模组市场的审查意见整改，只碰公开 API。歌词字体改成「用户自己选文件」：删掉按 `lyrics_uploaded_font` 去
  `KineticPlayerDB` 扫库取字节的路径（打开宿主私有库、枚举同源 IndexedDB），改为 `folium.ui.pickFile` 选本机字体 +
  `folium.storage` 记授权；舞台 iframe 加 `sandbox="allow-scripts"`，不再写它的 document，字体字节用 `ArrayBuffer`
  postMessage 过去、页面里 `new FontFace` 注册，注册完回执再重推整份。样式设置面板新增「歌词字体」区（文件名状态、选择、清除）。

- 1.0.5：修「歌词字体选上传的自定义字体后画面不生效」。舞台是独立 iframe 文档，宿主的 `@font-face`
  （含上传字体）它看不到，只传族名必然回落到默认字。现在按 `lyrics_uploaded_font` 从 Folia 缓存库取字体字节（先试
  `KineticPlayerDB/api_cache`，读不到再扫全部库与表），转成 data URL 在舞台里补一张 `@font-face`，`document.fonts.load`
  完成后再推整份；主题字体变化时重新读一次库（原来只在挂载时读，先选字体后上传读不到）。Folia 0.8.x 实机验证：上传字体按原字形渲染。

- 1.0.4：把 Folia 主体用的衬线字体 `Folia Noto Serif SC` 挂进舞台（手机没有思源宋体/宋体，选「衬线」会回落成无衬线）；主题字体变更改成实时重推，不再等切歌或歌词重载。

## 已知限制

- `stage/stage.js` 是预构建产物（rolldown，含 Pixi v8），不是从这个仓库里的源码现场构建出来的。
- 舞台页通过 `iframe.srcdoc` 装载，`<script src="./stage.js">` 靠 `<base href>` 指到 `folia-mod://` 下的 `stage/`。这条路径要求
  iframe 带 `allow-same-origin`：纯 `allow-scripts` 的不透明源会把外部脚本与透明合成一起拦掉。
- 衬线兜底 `Folia Noto Serif SC` 需要联网时从 `cdn.jsdmirror.cn` 取（与 Folia 主程序同一来源）；自己选了字体文件就以选中的为准。

## 权限

`filesystem.data`：读写模组自己的 `folium.storage`，用来记住用户选的字体文件授权与文件名；模组本身不读播放状态。

## 第三方

PixiJS v8（MIT，<https://pixijs.com>），打进 `stage/stage.js`。来源与许可见 `THIRD_PARTY_NOTICES.md`。

许可证：MIT。
