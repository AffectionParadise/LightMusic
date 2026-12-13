// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/client.mjs
import {mountZichao} from './stage.mjs';

const label = (zh, en) => ({'zh-CN': zh, en});
const desc = (zh, en) => ({'zh-CN': zh, en});

const settings = [

    {
        key: 'layout',
        type: 'select',
        label: label('排版', 'Composition'),
        description: desc('丰富用全部 16 种构图；简单只用横排行。', 'Rich uses all sixteen compositions; simple keeps rows.'),
        options: [
            {value: 'rich', label: label('丰富', 'Rich')},
            {value: 'simple', label: label('简单', 'Simple')},
        ],
        defaultValue: 'rich',
    },
    {
        key: 'lyricsLead',
        type: 'number',
        label: label('歌词提前', 'Lyric lead'),
        description: desc('歌词比声音提前多少秒，Muci 默认 0.2。', 'How many seconds the lyrics run ahead of the audio; Muci uses 0.2.'),
        min: 0,
        max: 1,
        step: 0.05,
        defaultValue: 0.2,
    },
    {
        key: 'tempo',
        type: 'number',
        label: label('节奏', 'Tempo'),
        description: desc('入场快慢与镜头切换速度，越大越快。', 'Word entrances and camera steps; higher is faster.'),
        min: 0,
        max: 1,
        step: 0.05,
        defaultValue: 0.5,
    },
    {
        key: 'texture',
        type: 'number',
        label: label('质感', 'Texture'),
        description: desc('柔焦、色散、热浪和颗粒的总量，Muci 默认 0.5。', 'Soft focus, dispersion, heat haze and grain, as in Muci (default 0.5).'),
        min: 0,
        max: 1,
        step: 0.05,
        defaultValue: 0.5,
    },
    {
        key: 'emphasis',
        type: 'number',
        label: label('重音', 'Emphasis'),
        description: desc('hero 词的辉光与放大。', 'Glow and size of the hero word.'),
        min: 0,
        max: 1,
        step: 0.05,
        defaultValue: 0.75,
    },
    {
        key: 'camera',
        type: 'number',
        label: label('镜头摆动', 'Camera swing'),
        description: desc('镜头的漂移、俯仰和倾斜。', 'Camera drift, tilt and roll.'),
        min: 0,
        max: 3,
        step: 0.1,
        defaultValue: 1.6,
    },
    {
        key: 'bounce',
        type: 'number',
        label: label('弹性', 'Bounce'),
        description: desc('逐字入场的弹簧回弹。', 'Spring overshoot of the word entrances.'),
        min: 0,
        max: 0.6,
        step: 0.05,
        defaultValue: 0.35,
    },
    {
        key: 'perspective',
        type: 'number',
        label: label('透视', 'Perspective'),
        description: desc('镜头俯仰时的透视强度。', 'Perspective strength while the camera tilts.'),
        min: 0.1,
        max: 1.5,
        step: 0.05,
        defaultValue: 1,
    },
    {
        key: 'lut',
        type: 'select',
        label: label('色彩', 'Colour'),
        description: desc('Muci 自带的四个电影 LUT。', 'The four film LUTs from Muci.'),
        options: [
            {value: '', label: label('无', 'None')},
            {value: 'luts/F-8840-LOG.cube', label: label('中性', 'Neutral')},
            {value: 'luts/F-9300-LOG.cube', label: label('电影', 'Cinema')},
            {value: 'luts/DELUTS_CLOG3_Look_29.cube', label: label('复古', 'Retro')},
            {value: 'luts/C-8020-LOG.cube', label: label('绚烂', 'Vivid')},
        ],
        defaultValue: 'luts/F-8840-LOG.cube',
    },
    {
        key: 'lutAmount',
        type: 'number',
        label: label('色彩强度', 'Colour amount'),
        description: desc('LUT 的混合量。', 'How much of the LUT is mixed in.'),
        min: 0,
        max: 1,
        step: 0.05,
        defaultValue: 0.5,
    },
    {
        key: 'cinema',
        type: 'boolean',
        label: label('电影模式', 'Cinema mode'),
        description: desc('按画幅加黑边并抽帧。', 'Letterbox to the chosen aspect and step the frame rate.'),
        defaultValue: false,
    },
    {
        key: 'cinemaAspect',
        type: 'select',
        label: label('画幅', 'Aspect'),
        description: desc('电影模式的黑边比例。', 'The letterbox aspect used in cinema mode.'),
        options: [
            {value: 'none', label: label('无', 'None')},
            {value: 'academy', label: label('学院 1.37', 'Academy 1.37')},
            {value: 'imax', label: label('IMAX 1.43', 'IMAX 1.43')},
            {value: 'flat', label: label('标准 1.85', 'Flat 1.85')},
            {value: 'scope', label: label('宽银幕 2.39', 'Scope 2.39')},
        ],
        defaultValue: 'scope',
    },
    {
        key: 'cinemaStyle',
        type: 'select',
        label: label('电影风格', 'Cinema style'),
        description: desc('抽离 6fps / 滞留 15fps / 经典 24fps / 纯净。', 'Detached 6fps, linger 15fps, classic 24fps or pure.'),
        options: [
            {value: 'none', label: label('无', 'None')},
            {value: 'detached', label: label('抽离 6fps', 'Detached 6fps')},
            {value: 'linger', label: label('滞留 15fps', 'Linger 15fps')},
            {value: 'classic', label: label('经典 24fps', 'Classic 24fps')},
            {value: 'pure', label: label('纯净', 'Pure')},
        ],
        defaultValue: 'none',
    },
    {
        key: 'comets',
        type: 'boolean',
        label: label('彗星', 'Comets'),
        description: desc('hero 词周围的弧线轨迹。', 'The arc trails around the hero word.'),
        defaultValue: true,
    },
    {
        key: 'cometSize',
        type: 'number',
        label: label('彗星大小', 'Comet size'),
        min: 0.4,
        max: 3,
        step: 0.05,
        defaultValue: 1,
    },


    {
        key: 'grainRate',
        type: 'number',
        label: label('颗粒帧率', 'Grain rate'),
        description: desc('胶片颗粒每秒跳几次。', 'How many times per second the film grain changes.'),
        min: 1,
        max: 24,
        step: 1,
        defaultValue: 6,
    },
    {
        key: 'defocus',
        type: 'number',
        label: label('虚焦机会', 'Defocus chance'),
        description: desc('重音句里镜头失去焦点的概率。', 'Chance the lens hunts for focus on an accent line.'),
        min: 0,
        max: 1,
        step: 0.01,
        defaultValue: 0.05,
    },

    {
        key: 'drift',
        type: 'number',
        label: label('漂移', 'Drift'),
        min: 0,
        max: 3,
        step: 0.1,
        defaultValue: 1,
    },
    {
        key: 'glowSaturation',
        type: 'number',
        label: label('辉光饱和度', 'Glow saturation'),
        min: 0,
        max: 2,
        step: 0.05,
        defaultValue: 0.2,
    },
];

/** @param {import('../../mods/folium').FoliumClientApi} folium */
export default function activate(folium) {
    folium.registries.visualizers.register({
        id: 'zichao',
        label: {'zh-CN': '字潮', en: 'Word Tide'},
        order: 63,
        mount: (container, ctx) => mountZichao(container, ctx, folium),
        settings,
        // 背景始终用宿主（Folia）自己的封面背景，模组只画歌词层。
        hostLayers: {background: true, subtitles: false},
    });
}
