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

<p align="center">基于 Java 8、Swing 和 JavaFX 的桌面音乐播放器</p>

## 下载与启动

1. 打开 [GitHub 官方发布页](https://github.com/AffectionParadise/LightMusic/releases/tag/application)，在 Assets 中下载
   `LightMusic.zip`。
2. 完整解压后，运行目录中的 `LightMusic.exe`。
3. 首次启动时，阅读应用内显示的软件指南。

主要支持 Windows 7 及以上版本。macOS 和 Linux
的适配仍在进行中，欢迎通过 [GitHub Issues](https://github.com/AffectionParadise/LightMusic/issues) 反馈问题。项目通过
GitHub 官方发布，其他渠道均为第三方转载，与本项目无关。

**请勿在社交媒体推广本软件。若因传播引起大范围关注，作者将停止相关服务。**

## 软件特性

- 本地音乐管理、播放队列和歌单收藏
- 在线音乐播放与搜索，支持查找歌单、专辑、歌手和电台
- 无需登录即可同步其他平台的用户歌单
- MV 播放，以及音乐与视频下载
- 逐字歌词、歌词翻译、罗马音和桌面歌词
- 自定义界面主题

## 软件截图

截图供参考，实际界面会随版本更新。

<img width="1713" height="1084" alt="轻音桌面音乐播放器界面" src="https://github.com/user-attachments/assets/1e26093d-de90-4f75-8ddf-ec2324f4f9bd" />

## 源码运行与打包

### 开发环境

使用 **包含 JavaFX 8 的 JDK 8**，并通过 Maven 导入依赖。不同 JDK 8 发行版和更新版的 JavaFX
组件随附情况不同，请查阅对应的发行说明。[Oracle JDK 8 发行说明](https://www.oracle.com/java/technologies/javase/8all-relnotes.html)

### 从源码运行

```sh
git clone https://github.com/AffectionParadise/LightMusic.git
cd LightMusic
```

在 IntelliJ IDEA 中打开项目根目录，导入 Maven 项目并选择上述 JDK。依赖导入完成后，运行主项目的 `net.doge.App`，工作目录设为项目根目录。

### 生成 Windows 发布包

1. 在 IntelliJ IDEA 中构建主项目的 `LightMusic:jar` 工件，生成 `LightMusic.jar`。单独打开 `LightMusic-Updater` 项目，构建
   `LightMusic-Updater:jar` 工件，生成 `LightMusic-Updater.jar`。
2. 使用 exe4j 或 Launch4j 等工具，将两个 JAR 分别封装成 `LightMusic.exe` 和 `Updater.exe`。
3. 按下列目录结构组装发布包。

```text
LightMusic/
├── LightMusic.exe
├── Updater.exe
├── jre/
├── plugin/
└── resource/
```

- `jre/` 是启动器使用的 Java 运行环境，具体位置取决于封装配置。
- `plugin/` 和 `resource/` 从项目根目录复制，分别提供 FFmpeg 等插件以及图标、字体和主题资源。
- `Updater.exe` 由主程序调用，用于安装更新。

构建或打包遇到问题，可在 [GitHub Issues](https://github.com/AffectionParadise/LightMusic/issues) 反馈。
**源码仅供个人学习使用，严禁用于商业用途。**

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

本项目基于 [Apache License 2.0](LICENSE) 许可证发行，以下协议是对于 Apache License 2.0 的补充，如有冲突，以以下协议为准。

词语约定：本协议中的“本项目”指轻音(LightMusic)项目；“使用者”指签署本协议的使用者；“官方音乐平台”指对本项目内置的所有音乐源的官方平台统称；“版权数据”指包括但不限于图像、音频、名字等在内的他人拥有所属版权的数据。

1. 本项目的数据来源原理是从各官方音乐平台的公开服务器中拉取数据，经过对数据简单地筛选与合并后进行展示，因此本项目不对数据的准确性负责。
2. 使用本项目的过程中可能会产生版权数据，对于这些版权数据，本项目不拥有它们的所有权，为了避免造成侵权，使用者务必在**24小时**内清除使用本项目的过程中所产生的版权数据。
3. 本项目内的官方音乐平台别名为本项目内对官方音乐平台的一个称呼，不包含恶意，如果官方音乐平台觉得不妥，可联系本项目更改或移除。
4. 本项目内使用的部分包括但不限于字体、图片等资源来源于互联网，如果出现侵权可联系本项目移除。
5. 由于使用本项目产生的包括由于本协议或由于使用或无法使用本项目而引起的任何性质的任何直接、间接、特殊、偶然或结果性损害（包括但不限于因商誉损失、停工、计算机故障或故障引起的损害赔偿，或任何及所有其他商业损害或损失）由使用者负责。
6. 本项目完全免费，且开源发布于 GitHub 面向全世界人用作对技术的学习交流，本项目不对项目内的技术可能存在违反当地法律法规的行为作保证，**禁止在违反当地法律法规的情况下使用本项目**，对于使用者在明知或不知当地法律法规不允许的情况下使用本项目所造成的任何违法违规行为由使用者承担，本项目不承担由此造成的任何直接、间接、特殊、偶然或结果性责任。

若你使用了本项目，将代表你接受以上协议。

音乐平台不易，请尊重版权，支持正版。<br>
