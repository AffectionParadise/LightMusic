<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img width="200" height="200" alt="LightMusic" src="https://github.com/user-attachments/assets/a309a0f1-9f28-463e-8521-d11011344c68" />
    </a>
</p>

<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img alt="GitHub release" src="https://img.shields.io/github/v/release/AffectionParadise/LightMusic?display_name=release&amp;style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application">
        <img alt="Total GitHub downloads" src="https://img.shields.io/github/downloads/AffectionParadise/LightMusic/total?style=flat-square&amp;label=Downloads" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic">
        <img alt="GitHub stars" src="https://img.shields.io/github/stars/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/forks">
        <img alt="GitHub forks" src="https://img.shields.io/github/forks/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="https://github.com/AffectionParadise/LightMusic/issues">
        <img alt="Open GitHub issues" src="https://img.shields.io/github/issues/AffectionParadise/LightMusic?style=flat-square" />
    </a>
    <a href="#license-and-corresponding-source">
        <img alt="AGPL-3.0 license" src="https://img.shields.io/badge/license-AGPL--3.0-blue?style=flat-square" />
    </a>
</p>

<h1 align="center">LightMusic</h1>

<p align="center"><a href="README.md">简体中文</a> · <strong>English</strong></p>

<p align="center">A desktop music player built with Java 8, Swing, and GStreamer, with a local music library, multi-source search, and word-by-word lyrics.</p>

<p align="center">
    <a href="https://github.com/AffectionParadise/LightMusic/releases/tag/application"><strong>Download for Windows</strong></a>
    · <a href="#user-guide">User guide</a>
    · <a href="#troubleshooting">Troubleshooting</a>
    · <a href="#building-from-source">Building from source</a>
    · <a href="https://github.com/AffectionParadise/LightMusic/issues">Report an issue</a>
</p>

## Download and launch

Windows 7 and later are the primary supported platforms. Support for macOS and Linux is still in
development. [Report a compatibility issue](https://github.com/AffectionParadise/LightMusic/issues)

1. Download `LightMusic.zip` under **Assets** on the official release
   page. [GitHub Releases](https://github.com/AffectionParadise/LightMusic/releases/tag/application)
2. Extract the entire archive to a writable folder. Keep the launchers and bundled runtime together.
3. Run `LightMusic.exe` from the extracted folder and read the first-run guide. You can reopen it from the main menu.

GitHub hosts the official builds. See [License and corresponding source](#license-and-corresponding-source) for source
and
redistribution terms.

## Screenshot

<img width="1700" height="1063" alt="The LightMusic desktop player" src="docs/images/lightmusic-playback.png" />

The theme, layout, and playback content shown here may differ from the version you use.

## Features

| Feature                    | What you can do                                                                                                                                                              |
|----------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Local library              | Add multiple tracks or import a folder, filter and sort tracks, and manage the queue and local playlists                                                                     |
| Online discovery           | Search for tracks across sources and browse recommendations, charts, playlists, albums, artists, radio, music videos, and users                                              |
| Favorites and playlists    | Save online tracks and playlists, find public playlists on supported sources, and back up or restore local music lists and favorites                                         |
| Playback and audio         | Play in order, repeat a track or playlist, shuffle, or pause when a track ends. Open Audio Effects from the player bar to adjust speed, pitch, EQ, stereo, and filters live. |
| Album cover animation      | The cover in the now-playing view scales with a jelly-like bounce when you pause or resume playback                                                                          |
| Lyrics                     | Follow the current line with spring animations and word-by-word highlights with a soft glow. View translations, romanization, or desktop lyrics, and adjust timing           |
| Lyric styles               | Normal lyrics and 56 Folia animations, including 52Hz, IronTime, 21 LIZI stages, and 16 additional community effects                                                         |
| Music videos and downloads | Play music videos, set separate quality preferences for playback and downloads, and manage track, lyric, and video downloads                                                 |
| Interface                  | Use mini mode, customize themes, fonts, background effects, and the spectrum display, or hide individual sidebar tabs                                                        |

Search results, playlist availability, lyrics, and audio or video quality depend on the source, the track, and the
service status.

## User guide

### Import local music

In **Local Music**, use **Add tracks** to select multiple files at once or **Add track folders** to import supported
files from a folder. Import subfolders separately.

Use `Ctrl` to select individual tracks, `Shift` to select a range, and `Ctrl+A` to select all tracks. Depending on the
list, the context menu lets you queue tracks, add them to favorites, or locate the files.

### Search and save online playlists

1. Search with the shared field in **Music Hall** and select a source for each category. Returning to a category
   with results for the same query keeps the page, selection, and scroll position. Submit again to refresh.
2. You can save public playlists from supported sources without signing in to those services. Search for the username
   under **Users**, right-click a result, choose **View playlists**, and save the playlist you want.
3. If you know the playlist ID, enable **Playlist ID** search under **Playlists** and enter the ID. Results depend on
   source support and the playlist's access settings.

### Playback, lyrics, and downloads

- In **Normal** mode, the cover, track details, and controls share the left column. Narrow layouts place lyrics between
  the header and controls. Folia keeps the compact bar over the full background.
- Scroll, drag, or use Page Up and Page Down to browse lyrics. Press Home to return, or wait about five seconds.
  Double-click a line, click its timestamp, or press Enter on the selected line. Playback seeks immediately while the
  line slides into position. Paused tracks remain paused.
- Turn on **Desktop lyrics** in the playback bar’s lyrics menu. The default is one line on a transparent background.
  Preview other layouts under **Settings → Lyrics → Desktop lyrics**. Bilingual shows the current line’s translation,
  romanization, or Traditional Chinese text. Sing along previews the next line.
- Hover over the lyrics to change the font size, backdrop, opacity, or timing. Drag the text to move it, hold Shift to
  move horizontally, or drag either side to resize. Use the tray or playback bar’s lyrics menu to unlock the window or
  bring it back to the current screen.
- Drag the progress bar to preview a position and release to seek. Click the time on the right to switch between total
  and remaining time.
- When you pause, the album cover shrinks toward its center and settles with a bounce. It springs back to full size
  when playback resumes. The width and height animate at different rates, giving the cover a jelly-like motion.
- **Normal** follows the current line with smooth scrolling and a slight bounce. The current line grows as the previous
  line returns to its regular size. Highlights follow the lyric timing, and longer segments gain a soft glow.
- Choose **Settings → Lyrics → Lyrics style** or use **Switch lyric style** at the bottom of the playback view
  to open the four-column menu. LightMusic remembers your selection.
  [Complete lyric style catalog](third-party/folia/README.md#歌词样式一览)
- Most Folia styles need a scrollable lyric timeline. If the track has no lyrics or the lyrics cannot scroll, the
  playback
  view shows the Normal layout and keeps your selected style. **52Hz** can animate without lyrics.
- **52Hz** sends rings out from the glyphs on each beat. On instrumental tracks, rings start from random points.
  **IronTime** times hammer strikes, sparks, shockwaves, and cooling fragments to the lyrics.
  [52Hz mod](https://folium-compound.cielaniska.top/?c=visualizer#mod-visualizer52hz) · [IronTime](https://github.com/voidkio/iron-time)
- Explore [16 more community styles](third-party/folia/README.md#community-visualizers), from spinning vinyl with album
  art to animated letterpress. Huajian uses local choreography and Kinetic offers playback only.
- The 21 bundled **LIZI** styles include Particle Lyrics, Sunset Highway, Voxel Arcade, and Paper Flash. LightMusic
  downloads Chromium the first time you use a Folia style. The bundled styles render offline once the runtime is
  installed.
  [LIZI mods](https://github.com/furry-maimai-fork/lizi-mods) · [Source and build](third-party/folia/README.md#lizi)
- Use the lyric controls to switch between translations, romanized lyrics, and Traditional Chinese. LightMusic can
  generate
  romanization for supported Japanese lyrics. Folia styles with a subtitle area show the selected secondary lyrics.
  If the lyrics run ahead of or behind the vocals, adjust the offset from the lyric context menu in **Normal** style.
  Folia styles use the same offset.
- For a local track, put a lyric file with the same base name in the same folder. For example, `track.mp3` can use
  `track.lml` or `track.lrc`. LightMusic checks LML first, then LRC, then lyrics embedded in the audio file.
- Under **Settings → Downloads**, you can download lyrics with tracks and prefer LML files with word-level
  timestamps when the source provides them.
- Set audio and video quality preferences separately under **Playback** and **Downloads**. Downloads
  use the versions available from the selected source.

### Themes and colors

Open the theme library from the title bar or **Settings → Themes & colors → Themes**. Click a card to preview it.
Double-click or choose **Apply theme** to keep it. Esc and the close button restore the previous theme. Favorites and
recent themes also appear in the title bar menu.

- Duplicate any of the 19 presets to edit its background, player tint and individual colors. The editor previews list
  selection, lyrics and playback progress, and shows the contrast between text and the base color.
- Choose a light or dark appearance, keep the theme default, sample image brightness with **Auto**, or use **System**.
  When the desktop appearance is unavailable, LightMusic uses the system window color.
- Choose theme colors, album artwork or a blend. Unusable artwork falls back to the theme. Folia, the spectrum and
  desktop lyrics have separate color controls. Background contrast adjustment and theme transitions can be disabled
  independently.
- Share themes as `.lmt` files. Importing creates an independent copy with a new ID. Archiving removes the theme from
  the library and moves its private folder to `resource/themes/archived-*`. Export a copy first for easy reimport.

### Background effects

Turn on **System background blur** in **Settings → Appearance → Background effects** to blur the desktop and windows
behind the main window. Blur is off by default. Rounded corners and shadows work independently and disappear when
maximized. The regular background returns when system blur is unavailable.

- **Windows** requires Windows 10 version 1803 or later with transparency effects on and high contrast off. Windows 11
  draws the corners and shadow.
- **macOS** uses AppKit shadows and visual effects. Reduce Transparency or Increase Contrast disables blur. If a modular
  JDK blocks Cocoa window access, add `--add-exports=java.desktop/sun.awt=ALL-UNNAMED`,
  `--add-exports=java.desktop/sun.lwawt=ALL-UNNAMED` and `--add-exports=java.desktop/sun.lwawt.macosx=ALL-UNNAMED` to
  the JVM options. Java 8 needs none of these options.
- **Linux** draws corners and shadows on composited desktops with per-pixel transparency. Blur requires an X11 or
  XWayland compositor advertising the KDE blur protocol, such as KWin with blur enabled. Native Wayland toolkits use the
  regular background.

**System blur pauses all other backgrounds and background animations.** Theme images, album art backgrounds, scene
presets and the background editor are disabled. The mini player and dialogs use a solid color. Turn system blur off
and apply to restore your saved settings for each scene.

Select **Background effects** in the playback toolbar or go to **Settings → Appearance → Background effects → Edit
background**. Right-click the toolbar button to apply a preset directly. The editor keeps a live preview next to four
tabs.

| Tab      | Controls                                                                                                                                                       |
|----------|----------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Style    | Use the theme, album artwork, a local image, or a color. Choose Original, Dominant, Linear, Radial, Soft light, Fluid, Clouds, Fractal, Aurora, Mesh, or Vinyl |
| Picture  | Adjust zoom, blur, vignette, grain, brightness, contrast, saturation, and warmth. Each slider has a reset button                                               |
| Motion   | Choose Still, Rotate, Breathe, Drift, Flow, Audio reactive, or Parallax. Adjust speed, intensity, and transition duration                                      |
| Advanced | Set adaptive contrast, dark overlay, and frame limit. Theme accessibility settings take priority                                                               |

- **Scenes** inherit global settings by default. Editing a scene creates an override. Turn on **Use global** to restore
  inheritance. The main window, Now playing, and Folia can move independently. Dialogs and the mini player use still
  frames.
- **Presets** include Original, Soft mist, Shimmer, Polar night, Daybreak, Rhythm, Nebula, and Pure. Built-in presets
  keep the selected source. Custom presets also store the source. Choose **Save** to keep all changes. Cancel, close, or
  press Esc to discard edits, including changes to custom presets.
- **Audio reactive** uses the playback spectrum even when the visualizer is hidden. Motion is gentler in the main window
  and Folia. Animation stops while hidden or minimized. Pausing playback eases motion to a stop, except for pointer
  parallax.
- **Local images** are referenced by path. Keep the image files when moving your settings. Missing artwork and
  unreadable images fall back to the theme. Existing background settings migrate automatically.

### Settings reference

To switch to English, open **设置 → 常规**, choose **English** under **界面语言**, then click **应用** (Apply) or
**保存** (Save). You can also change the font under **Settings → Appearance → UI font**. Both changes take effect
immediately.

| Settings tab         | Main options                                                                               |
|----------------------|--------------------------------------------------------------------------------------------|
| Appearance           | Font, window size, corners, shadow, glass tint, scroll distance, lists and navigation      |
| Lyrics               | Style, alignment, offset, follow delay, desktop layout, always on top and opacity          |
| Themes & colors      | Theme library, appearance, album colors, tint, playback colors and spectrum style          |
| Mini player          | Always on top, edge auto-hide and current lyrics                                           |
| Playback             | Quality, startup volume, video volume and controls, queue, transitions, effects and resume |
| Audio output         | Device, mode, sample rate, and bit depth                                                   |
| Local music          | Subfolders, minimum track length, sort field and order                                     |
| Downloads            | Quality, file names, name conflicts, concurrent tasks and lyric downloads                  |
| General              | Startup mode, window position, updates, language, close behavior and history               |
| Search and discovery | Suggestions, trending searches, source preferences and page sizes                          |
| Network & cache      | Network settings, cache size, cleanup on exit and download directories                     |
| Playback engine      | GStreamer runtime, buffering, plugins, and audio pipeline diagnostics                      |
| Keyboard shortcuts   | Playback, volume, mute, desktop lyrics, mini player, main window and full-screen video     |

Startup mode and window placement apply on the next launch. If the tray is unavailable, the main window opens.
If the previous display is disconnected, the window moves to an available display.
Download patterns support `{title}`, `{artist}` and `{id}`. Include `{title}`, as in `{artist} - {title} [{id}]`.
The extension is added automatically.

Search sources and page sizes apply on the next launch. Some providers limit the number of results.
Trending searches can still be refreshed manually. A minimum track length of 0 keeps all tracks.
Remembered sorting applies the last list sort when adding or reimporting music.
When a music or video file already exists, the app can rename the download, skip it or ask.
If the cache exceeds its limit, choose to clear it on exit, trim the oldest files or manage it manually.
Volume, lyric and window shortcuts start unbound and work while the app has keyboard focus.
Use the tray icon to restore a hidden main window.

### Default keyboard shortcuts

These shortcuts work within the app. You can change them in Settings.

| Action                   | Default shortcut             |
|--------------------------|------------------------------|
| Play or pause            | `Ctrl+F5`                    |
| Previous or next track   | `Ctrl+←` or `Ctrl+→`         |
| Seek backward or forward | `Ctrl+Alt+←` or `Ctrl+Alt+→` |
| Toggle video fullscreen  | `F11`                        |

## Data, backups, and updates

The main JAR bundles fonts, icons, default themes, Folia renderer assets, and Windows x64 native libraries. LightMusic
saves its
local configuration and data in the working directory. For the Windows release, this is usually the executable folder.

| File or folder                       | Purpose                                                                                                   |
|--------------------------------------|-----------------------------------------------------------------------------------------------------------|
| `config.lmd`                         | Interface and playback preferences, local music lists, favorites, history, and other app state            |
| `resource/themes/`                   | Theme definitions, private background images and archives                                                 |
| Legacy theme image paths             | Existing paths remain readable. Editing and saving a theme copies its image into the new theme directory. |
| `resource/folia/`                    | Chromium downloaded on first use of Folia, along with its browser cache                                   |
| `cache/`                             | Default location for cached data such as images. You can change it in Settings                            |
| `download/music/` and `download/mv/` | Default locations for track and music video downloads. You can change them independently                  |

- To back up local music lists and favorites, export them as JSON under **Settings → General**. Move your media files
  separately when migrating to another computer and make sure the paths stored in your library are accessible.
- Before moving your app data, exit LightMusic and back up `config.lmd` and any custom theme images. Copy downloads you
  want to keep.
- Choose **Check for updates** from the main menu to compare versions and read release notes. Startup checks only
  prompt when an update is available. Choose **Download update**, then **Restart and update** after verification.
  **Later** keeps the verified package for the next check.
- For a manual update, open **Release page**, exit LightMusic, back up your data, extract the new release over the
  app folder, and run `LightMusic.exe` again.

## Troubleshooting

### The app fails to start or interface assets are missing

Extract the full release archive, confirm the app's working directory is the extracted folder, and make sure that folder
is writable. When running from source, verify that your IDE uses the project's JDK version and marks
`src/main/resources`
as a resource directory. Check the IDE console for exceptions.

### The same track sounds different on another source

Sources can offer different recordings, lyrics, and metadata. When one source cannot supply a playable URL, LightMusic
looks for alternatives using the track title, artist, album, and duration. If it picks a different recording or a
similarly named track, switch sources manually and check the artist and album.

### GStreamer runtime and codecs

On Windows with an x64 Java 8 runtime, LightMusic includes [GStreamer](src/main/resources/gstreamer).
Both IDE and packaged builds extract libraries on demand to
`~/.lightmusic/runtime/gstreamer/<manifest hash>/` and use SHA-256 to detect and repair missing or corrupt files.
Close the app before removing caches of older versions. On other platforms install
[GStreamer 1.20+](https://gstreamer.freedesktop.org/download/) and playback plugins matching the JVM architecture.

On Windows, `-Dlightmusic.gstreamer.home=<directory>`, then `gstreamer/` beside the app or in the working directory,
take precedence over the embedded runtime. Keep `bin/`, `lib/`, and `libexec/` together. After changing bundled
binaries,
update their `runtime.sha256` files. Use a lowercase SHA-256 digest, two spaces and a relative path with forward
slashes.

If search returns a track URL but HTTPS playback stays at 0 seconds with `TLS support is not available`, check
whether an older external runtime overrides the bundled one. The Windows x64 build uses
`lib/gio/modules/gioopenssl.dll` for TLS in `souphttpsrc`. Keep this directory and the matching OpenSSL libraries
when packaging the app.
The bundle also includes AIFF, HLS and MPEG-TS parsers. Keep `gstlibav.dll` and its companion libraries in
`bin/` for HLS segments carrying ADTS-framed AAC. The Windows AAC decoder alone may reject these streams.

Regular API calls use OkHttp. `DesktopUtil.impersonateGet` loads
[libcurl-impersonate v2.4.2](https://github.com/lexiforest/curl-impersonate/releases/tag/v2.4.2) via JNA on demand,
using `chrome131` by default. Windows x64 includes the library. Other platforms require a compatible installation only
when calling this helper. The package needs no Python, curl or FFmpeg executables.

FLAC and other supported formats play directly through the installed decoders. Online playback also needs HTTP/TLS and
the applicable streaming plugins. If playback reports a missing decoder, check the installed plugin set.

### Audio effects and playback speed

**Audio Effects** in the player bar opens Speed & Pitch, Equalizer, Soundstage, Special Effects, and Advanced tabs.
The speed control shares its value with the player bar, and effects also apply to music videos. The master switch
bypasses optional effects and keeps the current playback speed. Custom EQ presets are saved with the app configuration.
Built-in presets cover common genres, vocals, dialogue, and frequency boosts and cuts. Upgrades preserve saved band
gains and custom presets. In the normal lyrics view, right-click the [spectrum](docs/spectrum-design.md) above the seek
bar or its button in the More menu to preview eight styles and adjust colors and responsiveness.

Drag the right edge of the [mini player](docs/mini-player-design.md) to resize it. Double-click the cover to open Now
Playing. The More menu lets you show the current lyric, keep the window on top, or hide it at the screen edge. Both
linked design guides are in Chinese.

Independent pitch control requires GStreamer's SoundTouch `pitch` element. Run `gst-inspect-1.0 pitch` to check the
current
runtime. The panel marks controls whose plugins are missing. Standard speed control preserves pitch with `scaletempo`,
while tape mode changes pitch along with speed.
For a custom Windows runtime, keep `gstsoundtouch.dll` in its plugin directory.
Use `-Dlightmusic.gstreamer.plugin.path=<directory>` to load plugins from a separate location.
[GStreamer SoundTouch documentation](https://gstreamer.freedesktop.org/documentation/soundtouch/pitch.html)

### Playback transitions and audio output

**Settings → Playback** offers normal switching, gapless playback, and crossfade, along with preloading, volume fades,
and startup resume controls. Compatible tracks use GStreamer's `about-to-finish` signal for gapless playback.
Crossfade plays two concurrent sessions through a shared device. Music playback uses shared output on Windows while
crossfade is selected.

**Settings → Audio Output** lets you follow the system default or pick a device and configure latency, sample rate,
bit depth, resampling quality, and effect bypass. The volume panel includes a quick device switcher. Windows retries
with shared mode if the exclusive endpoint fails to open. The endpoint negotiates the final sample rate and bit depth.
Bit-perfect playback also depends on processing, software volume, format conversion, and the driver.
[GStreamer WASAPI sink documentation](https://gstreamer.freedesktop.org/documentation/wasapi/wasapisink.html)

### Lyric animations fail to load

On first use, check that LightMusic can download Chromium and write to `resource/folia/` in its working directory. When
running from source or rebuilding, verify that the main JAR contains `folia/app.asar`. You can switch to **Normal** to
keep
viewing lyrics. If you report a rendering issue, include the style, whether the lyrics use line- or word-level timing,
the playback position, and whether you were playing, paused, or
seeking. [Folia assets and build](third-party/folia/README.md)

### System file dialogs

Import, export, and folder selection use Windows Explorer dialogs on Windows and AppKit panels on macOS. On Linux, make
KDialog or Zenity available on `PATH`. LightMusic prefers KDialog on KDE and Zenity on other desktops.

### How to manage cache usage

Check the cache location and size limit in **Settings → Network & cache**. To remove cached playback data, choose
**Clear cache** from the main menu. Downloads are stored in their own configured folders.

## Building from source

### Development environment

| Tool          | Requirements                                                                                                       |
|---------------|--------------------------------------------------------------------------------------------------------------------|
| JDK           | Use JDK 8. The player and updater POMs both target Java 8                                                          |
| Maven         | Use Maven to resolve dependencies. When running Maven under JDK 8, choose a compatible version such as Maven 3.9.x |
| IntelliJ IDEA | The repository includes JAR artifact configurations for the player and updater                                     |

Run `java -version` and `mvn -version` to confirm which Java versions the shell and Maven
use. [Apache Maven releases and Java requirements](https://maven.apache.org/docs/history.html)

### Run from source

```sh
git clone https://github.com/AffectionParadise/LightMusic.git
cd LightMusic
```

1. Open the repository root in IntelliJ IDEA and import the root [pom.xml](pom.xml).
2. Set the project SDK and run configuration JRE to JDK 8. Let Maven resolve the dependencies and keep the
   repository's `lib/` directory. Use a 64-bit JDK on Windows x64 for the bundled runtime.
3. Run the player entry point [net.doge.App](src/main/java/net/doge/App.java) with the repository root as the working
   directory for local settings and data. Maven and IDEA load the bundled assets from `src/main/resources`.
4. The updater is a separate Maven project with its own entry point also named `net.doge.App`. Select the entry point
   from the main project when running or debugging the player.

### Maintain bundled themes

Edit [theme/presets.json](theme/presets.json), then
run [LMDataGenerator](src/test/java/net/doge/tools/LMDataGenerator.java) from the repository root with the argument
`theme` to rebuild [themes.lmd](src/main/resources/lmdata/themes.lmd) before packaging. Keep IDs stable for saved
selections and favorites. Change names in the language files. The same command reads the originals
from [theme/images](theme/images) and builds [theme-images.lmd](src/main/resources/lmdata/theme-images.lmd). Commit the
sources and both archives together. Run `net.doge.ui.ThemeChecks` to check assets, contrast, migration and theme archive
round trips.

### Maintain the UI icons

Run LMDataGenerator with `favicon` at the repository root to export the [brand mark](icon/brand/mark.svg) as a
transparent [32×32 favicon.ico](favicon.ico).

The [icon/](icon) directory groups SVGs by function. Most icons use a 24 × 24 view box with round caps and joins.
The SVG width and height set the default logical size. Reuse one SVG for the same action across controls.
The two payment codes in `icon/payment/` retain their original PNG bytes for the startup integrity check.

1. Edit or add a self-contained SVG without external images or system fonts. For example, `icon/player/output.svg` maps
   to the key `player.output`.
2. Run the `main` method in [LMDataGenerator](src/test/java/net/doge/tools/LMDataGenerator.java) from the repository
   root. It checks for duplicate keys and invisible icons before
   updating [icon.lmd](src/main/resources/lmdata/icon.lmd).
3. Rebuild the main project and commit the updated bundle with the SVGs. Use `ThemeIcon.load("player.output", 20)` to
   request a logical size. The application reads the bundle from the JAR, so releases can omit the source icon
   directory.

### Create a Windows release

1. In IDEA, use **Build → Build Artifacts** to build `LightMusic:jar`. The output is
   `out/artifacts/LightMusic_jar/LightMusic.jar`.
2. Open the [LightMusic-Updater](LightMusic-Updater/pom.xml) project separately and build `LightMusic-Updater:jar`. The
   output is `LightMusic-Updater/out/artifacts/LightMusic_Updater_jar/LightMusic-Updater.jar`.
3. Use a launcher tool such as exe4j or Launch4j to wrap the JARs as `LightMusic.exe` and `Updater.exe`. Configure the
   player to use its executable folder as its working directory and an x64 Java 8 runtime. Keep `gstreamer/` and
   `curl-impersonate/` inside the main JAR. No additional runtime folders are required beside the executable.
4. Assemble the release using the layout below. The player JAR inside `LightMusic.exe` contains the bundled assets, and
   the app creates writable directories as needed. Place the JRE at the location configured in the launcher.

```text
LightMusic/
├── LightMusic.exe
├── Updater.exe
└── jre/
```

The player checks for and downloads updates. It launches `Updater.exe` to install them. To test the package, extract it
to a clean folder and verify that the app starts, loads themes, plays local MP3 and FLAC files and an MV, and opens the
lyrics and settings screens. On the same release page as the binaries, provide a complete source archive from the
exact build commit. Include the upstream snapshot, LIZI, IronTime and community mod sources, adaptations and build
scripts in `third-party/folia/`, plus
the launcher configuration used for that release. Retain the license and attribution notices. Verify **Normal**,
**52Hz**, **IronTime**, and a **LIZI** style in a clean release folder. The main JAR contains the style assets, and
Chromium is
downloaded on first use. [Renderer source and build](third-party/folia/README.md) ·
[License and corresponding source](#license-and-corresponding-source)

## Project layout

The [architecture review](docs/architecture-review.md) tracks package dependencies, completed changes and remaining work
(in Chinese).

The [structure roadmap](docs/structure-roadmap.md) and [video module review](docs/video-review.md) describe proposed
changes and acceptance checks (in Chinese).

The [resource detail page proposal](docs/resource-page-design.md) covers responsive layouts, back navigation, playback
selection, keyboard controls and recovery from failed requests (in Chinese).

See the [package guide](docs/package-architecture.md) and [playback design notes](docs/playback-design.md) for
implementation details and checks (in Chinese).

| Path                                                                                                     | Responsibility                                                                        |
|----------------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------|
| [`net.doge.app`](src/main/java/net/doge/app)                                                             | Startup checks, executors, and shutdown                                               |
| [`net.doge.ui.shell`](src/main/java/net/doge/ui/shell)                                                   | Main window and two-level navigation                                                  |
| [`net.doge.ui.playback`](src/main/java/net/doge/ui/playback)                                             | Playback layout, metadata, transport, seek bar, and effects                           |
| [`net.doge.ui.lyrics`](src/main/java/net/doge/ui/lyrics)                                                 | Normal, desktop, and Folia lyric views                                                |
| [`net.doge.ui.catalog`](src/main/java/net/doge/ui/catalog)                                               | Search requests, resource details, and list renderers                                 |
| [`net.doge.ui.settings`](src/main/java/net/doge/ui/settings)                                             | Settings pages, cards, and anchors                                                    |
| [`net.doge.ui.widget`](src/main/java/net/doge/ui/widget)                                                 | Shared Swing widgets and layouts                                                      |
| [`net.doge.playback`](src/main/java/net/doge/playback)                                                   | Playback commands, queue order, audio processing, and GStreamer sessions              |
| [`net.doge.lyrics`](src/main/java/net/doge/lyrics)                                                       | Lyric parsing, alignment, timing, and transliteration                                 |
| [`net.doge.library`](src/main/java/net/doge/library)                                                     | Local tracks and ordered playlists                                                    |
| [`net.doge.download`](src/main/java/net/doge/download)                                                   | Download jobs, state, and progress notifications                                      |
| [`net.doge.catalog`](src/main/java/net/doge/catalog)                                                     | Resource models and cross-provider track matching                                     |
| [`net.doge.sdk`](src/main/java/net/doge/sdk)                                                             | Provider adapters, request aggregation, and platform-specific parameters              |
| [`net.doge.config`](src/main/java/net/doge/config)                                                       | Configuration migration, validation, recovery, and codecs                             |
| [`net.doge.infra`](src/main/java/net/doge/infra)                                                         | HTTP, files, cache, logging, and bundled data                                         |
| [`net.doge.platform`](src/main/java/net/doge/platform)                                                   | Native file pickers, keyboard shortcuts, and timers                                   |
| [`net.doge.i18n`](src/main/java/net/doge/i18n)                                                           | Language switching and localized strings                                              |
| [`src/test/java/net/doge/tools/`](src/test/java/net/doge/tools)                                          | Resource generators and developer tools, excluded from the player JAR                 |
| [`src/main/resources/`](src/main/resources)                                                              | JAR manifest, default assets, Windows x64 native libraries, and the Folia renderer    |
| [`third-party/folia/`](third-party/folia)                                                                | Folia snapshot, mod sources, licenses, and renderer build scripts                     |
| [`lib/`](lib)                                                                                            | Local JARs referenced by Maven                                                        |
| [`gstreamer/`](src/main/resources/gstreamer), [`curl-impersonate/`](src/main/resources/curl-impersonate) | Windows x64 native libraries and checksum manifests                                   |
| [`font/`](font), [`icon/`](icon), [`theme/`](theme)                                                      | Source assets used to generate the bundled fonts, icons, and themes                   |
| [`LightMusic-Updater/`](LightMusic-Updater)                                                              | Standalone updater that verifies and extracts update packages and restarts the player |

### Code entry points

- [App](src/main/java/net/doge/App.java) delegates to [Bootstrap](src/main/java/net/doge/app/Bootstrap.java), which
  prepares Swing and opens [MainFrame](src/main/java/net/doge/ui/shell/MainFrame.java) on the event dispatch thread.
- [PlaybackController](src/main/java/net/doge/playback/PlaybackController.java) binds controls and lyrics to the active
  session. [QueueOrder](src/main/java/net/doge/playback/queue/QueueOrder.java) shares the same next-track decision
  across preloading and playback.
- [GstMediaSession](src/main/java/net/doge/playback/engine/gstreamer/GstMediaSession.java) handles decoding, seeking,
  audio processing, and spectrum analysis.
- When switching sources, the request layer matches candidate tracks and tries to obtain a playable URL in match
  order. [MusicUrlReq.java](src/main/java/net/doge/sdk/service/music/info/MusicUrlReq.java) · [MusicSourceMatcher.java](src/main/java/net/doge/catalog/match/MusicSourceMatcher.java)
- The lyric pipeline parses line-level and word-level timestamps and aligns secondary lyrics. The list follows the
  current line with spring animations, and the highlight renderer draws playback progress, text motion, and
  glow. [LyricData.java](src/main/java/net/doge/lyrics/LyricData.java) · [LyricList.java](src/main/java/net/doge/ui/lyrics/LyricList.java) · [HighlightLyric.java](src/main/java/net/doge/ui/lyrics/HighlightLyric.java)
- For Folia styles, LightMusic sends lyrics, subtitles, the playback clock, and spectrum data to the embedded renderer.
  It saves style selections using stable
  identifiers. [LyricListStyle.java](src/main/java/net/doge/ui/lyrics/LyricListStyle.java) · [FoliaTimeline.java](src/main/java/net/doge/ui/lyrics/folia/FoliaTimeline.java) · [FoliaLyricPanel.java](src/main/java/net/doge/ui/lyrics/folia/FoliaLyricPanel.java)
- The main window saves and restores app state using configuration keys grouped by
  feature. [SettingDialog.java](src/main/java/net/doge/ui/settings/SettingDialog.java) · [Configuration keys](src/main/java/net/doge/config/keys)

### Main dependencies

| Dependency                                 | Purpose                                                                                   |
|--------------------------------------------|-------------------------------------------------------------------------------------------|
| Swing, JNA                                 | Desktop UI, file and directory choosers, and native system calls                          |
| GStreamer, gst1-java                       | Audio and video playback, equalizer, and spectrum                                         |
| JCEF, Folia                                | Embedded Chromium and lyric animation rendering                                           |
| OkHttp, Fastjson2, Jsoup                   | HTTP requests, JSON processing, and HTML parsing                                          |
| jaudiotagger                               | Audio metadata reading and editing                                                        |
| JNA, libcurl-impersonate                   | Native bindings and browser profile requests                                              |
| JSVG                                       | Renders SVG icons at the display scale                                                    |
| Thumbnailator, JH Labs, ImageIO extensions | Image resizing, filters, and WebP and JPEG decoding                                       |
| Kuromoji, OpenCC4J, ICU4J                  | Japanese tokenization, Simplified and Traditional Chinese conversion, and text processing |
| Lombok                                     | Compile-time generation of methods and constructors                                       |

The Maven configuration specifies versions and dependencies. [Main project pom.xml](pom.xml)

## Reporting issues and contributing

Check the troubleshooting section and search existing issues before opening one. Include the LightMusic version, OS
version, steps to reproduce, expected behavior, and actual behavior. For online playback, include the source, track,
artist, and where the issue occurs. For lyric problems, include a small timestamped example. For UI problems, attach a
screenshot or recording. Include the relevant console output and stack trace if the app fails while running from source.
Remove account information, cookies, and personal file paths before
sharing. [Open a bug report or feature request](https://github.com/AffectionParadise/LightMusic/issues/new/choose)

In pull requests, explain why you made the change, its scope, and how you verified it. Include screenshots for UI
changes and reproducible examples for playback, lyric timing, or source matching
changes. [Pull requests](https://github.com/AffectionParadise/LightMusic/pulls)

## Acknowledgments

- The Folia maintainers and Folia Mod Samples provide the lyric renderer and 52Hz
  mod. [Folia](https://github.com/chthollyphile/folia-major) · [Folium Compound](https://github.com/chthollyphile/folium-compound)
- The [Folium Compound community](https://folium-compound.cielaniska.top/?c=visualizer) contributed additional
  animations. [Authors, sources and licenses](third-party/folia/README.md#community-visualizers)
- voidkio created the hammer-strike lyric effect. [IronTime](https://github.com/voidkio/iron-time)
- furry-maimai-fork ported the LIZI stages to Folium, and woshi32s created the original
  stages. [lizi-mods](https://github.com/furry-maimai-fork/lizi-mods) · [liziair](https://github.com/woshi32s/liziair)

These projects inspired parts of LightMusic. The author studied their source code and reimplemented some of the ideas in
LightMusic. The list is in no particular order.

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

## License and corresponding source

LightMusic and LightMusic Updater are distributed under the GNU Affero General Public License, version 3 only
(`AGPL-3.0-only`). The Apache 2.0 text and copyright notice from earlier releases are retained in the distribution.
[AGPL-3.0 license](LICENSE) · [Copyright and attribution notice](src/main/resources/META-INF/lightmusic/NOTICE.md)

The Folia renderer and official **52Hz** mod retain their upstream AGPL license. PixiJS in 52Hz and **IronTime** use the
MIT license. The **LIZI** Folium bridge uses AGPL-3.0. The mod authors document the source and authorization for the
original stages, and three.js in those stages uses the MIT license.
Other community visualizers use MIT or AGPL-3.0. See
the [individual licenses](third-party/folia/README.md#community-visualizers).
[Folia source and build](third-party/folia/README.md) · [LIZI authorization](https://github.com/furry-maimai-fork/lizi-mods#许可) · [Bundled notices](src/main/resources/META-INF/lightmusic/NOTICE.md)

For a published binary, use the source archive from its exact build commit. Network deployments covered by AGPL section
13
should provide users a way to obtain the Corresponding Source for the version they interact with.
[LightMusic source](https://github.com/AffectionParadise/LightMusic) · [Release page](https://github.com/AffectionParadise/LightMusic/releases) · [GNU AGPL text](https://www.gnu.org/licenses/agpl-3.0.html)

Music, lyrics, artwork, fonts, and independent third-party components remain subject to their respective rights and
terms.
Please respect copyright and support licensed music.
