# LightMusic license and source information

LightMusic, copyright © 2023 AffectionParadise, is distributed under the GNU Affero General Public License, version 3
only. The full text is in the accompanying `LICENSE`. The legacy Apache 2.0 text and copyright notice are retained in
`APACHE-2.0.txt` for the previously published code.

- [LightMusic source repository](https://github.com/AffectionParadise/LightMusic)
- [LightMusic releases and corresponding source](https://github.com/AffectionParadise/LightMusic/releases)
- [GNU AGPL version 3](https://www.gnu.org/licenses/agpl-3.0.html)

## Media playback

LightMusic uses the GStreamer runtime through the gst1-java-core and gst1-java-swing bindings. The Windows package keeps
the
native runtime and its plugins in a separate directory. Preserve their upstream notices and corresponding source
information
when distributing the runtime.

- [GStreamer licensing and source information](https://gstreamer.freedesktop.org/documentation/frequently-asked-questions/licensing.html)
- [gst1-java-core source](https://github.com/gstreamer-java/gst1-java-core)
- [gst1-java-swing source](https://github.com/gstreamer-java/gst1-java-swing)

## Bundled lyric styles

This build includes Folia v0.8.2 at `2ac1f6262d2f9f342217ea7a0b3df5bf63c9f72b` and the official 52Hz v1.0.1 visualizer
by Folia Mod Samples. Folia and the 52Hz mod are distributed under the upstream AGPL license in `folia/LICENSE`.
LightMusic modified the renderer for its embedded playback, font and audio interfaces, transparency, subtitle timing,
and 52Hz registration on 2026-12-08. The corresponding source contains the upstream snapshot and the build-time changes
in `third-party/folia/`.

- [Folia upstream source](https://github.com/chthollyphile/folia-major)
- [52Hz official mod listing](https://folium-compound.cielaniska.top/?c=visualizer)
- [52Hz upstream source](https://github.com/chthollyphile/folium-compound/tree/main/mods/official/visualizer52hz)
- [LightMusic lyric style catalog and build instructions](https://github.com/AffectionParadise/LightMusic/tree/master/third-party/folia)

52Hz includes PixiJS under the MIT license. Its notice is retained in `dist/licenses/pixi-52hz.txt` inside
`folia/app.asar`
and in the Folia source snapshot.

This build also includes **IronTime** v1.0.0 at `9e9fa6c57e9c`, copyright © 2026 voidkio, under the MIT license. The
upstream manifest, client, and license are retained in `third-party/folia/iron-time/`. The renderer bundles the MIT
license in
`dist/licenses/iron-time.txt` inside `folia/app.asar`.
[IronTime upstream source](https://github.com/voidkio/iron-time/tree/9e9fa6c57e9c)

This build includes 21 LIZI visualizers supplied from `lizi-mods`. The Folium bridge by furry-maimai-fork is distributed
under AGPL-3.0, and the original LIZI stage code is attributed to woshi32s under the authorization documented by the
mod authors. The manifests, clients, stages, and license files are in `third-party/folia/lizi-mods/`. The bridge license
is included as
`dist/licenses/lizi-mods.txt` in `folia/app.asar`.
[Folium mod source and authorization](https://github.com/furry-maimai-fork/lizi-mods#许可) · [LIZI upstream](https://github.com/woshi32s/liziair)

LIZI stages that include three.js r160 retain its MIT license in `dist/licenses/lizi-three.txt`.
[three.js r160 license](https://github.com/mrdoob/three.js/blob/r160/LICENSE)
